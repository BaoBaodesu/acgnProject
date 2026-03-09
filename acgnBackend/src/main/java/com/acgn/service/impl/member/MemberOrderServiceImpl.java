package com.acgn.service.impl.member;

import com.acgn.dto.member.AdminPayOrderQueryDTO;
import com.acgn.dto.member.MemberMyOrderQueryDTO;
import com.acgn.dto.member.MemberOrderCreateDTO;
import com.acgn.entity.PayOrder;
import com.acgn.entity.User;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.member.AlipayGatewayService;
import com.acgn.service.member.MemberOrderService;
import com.acgn.service.member.MemberPayCallbackService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.AdminPayOrderDetailVO;
import com.acgn.vo.member.AdminPayOrderListItemVO;
import com.acgn.vo.member.MemberOrderCreateVO;
import com.acgn.vo.member.MemberOrderDetailVO;
import com.acgn.vo.member.MemberOrderListItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberOrderServiceImpl implements MemberOrderService {

    private static final String BIZ_TYPE_VIP = "VIP";
    private static final String PAY_CHANNEL_ALIPAY = "ALIPAY";
    private static final Integer PAY_STATUS_PENDING = 0;
    private static final Integer PAY_STATUS_PAID = 1;
    private static final Integer PAY_STATUS_CLOSED = 2;
    private static final Integer PAY_STATUS_FAILED = 3;
    private static final long ORDER_EXPIRE_MILLIS = 60L * 60L * 1000L;

    private final VipPlanMapper vipPlanMapper;
    private final PayOrderMapper payOrderMapper;
    private final UserMapper userMapper;
    private final AlipayGatewayService alipayGatewayService;
    private final MemberPayCallbackService memberPayCallbackService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberOrderCreateVO createOrder(Long userId, MemberOrderCreateDTO dto) {
        String channel = normalizeUpper(dto.getChannel());
        if (!PAY_CHANNEL_ALIPAY.equals(channel)) {
            throw new IllegalArgumentException("该支付方式暂未开放");
        }
        if (!alipayGatewayService.isAvailable()) {
            throw new IllegalArgumentException("支付宝支付暂未开放");
        }

        VipPlan plan = vipPlanMapper.selectOne(
                new LambdaQueryWrapper<VipPlan>()
                        .eq(VipPlan::getId, dto.getPlanId())
                        .eq(VipPlan::getStatus, 1)
                        .last("limit 1")
        );
        if (plan == null) {
            throw new NoSuchElementException("会员套餐不存在或已下架");
        }

        PayOrder order = buildOrder(userId, plan);
        insertWithRetry(order);
        log.info(
                "create vip pay order success, orderNo={}, uid={}, planId={}, amountCent={}",
                order.getOrderNo(), userId, plan.getId(), plan.getPriceCent()
        );

        String subject = "ACGN会员开通-" + plan.getName();
        String htmlForm = alipayGatewayService.createPageForm(order.getOrderNo(), order.getAmountCent(), subject);

        MemberOrderCreateVO vo = new MemberOrderCreateVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setHtmlForm(htmlForm);
        return vo;
    }

    @Override
    public MemberOrderDetailVO getOrder(Long userId, String orderNo) {
        String normalizedOrderNo = normalizeRequiredOrderNo(orderNo);
        PayOrder order = findUserOrder(userId, normalizedOrderNo);
        if (order == null) {
            throw new NoSuchElementException("订单不存在");
        }

        if (PAY_STATUS_PENDING.equals(order.getPayStatus())) {
            memberPayCallbackService.repairOrderIfPaid(normalizedOrderNo);
            order = findUserOrder(userId, normalizedOrderNo);
            if (order == null) {
                throw new NoSuchElementException("订单不存在");
            }
        }

        VipPlan plan = vipPlanMapper.selectById(order.getBizId());
        return toMemberDetail(order, plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long userId, String orderNo) {
        String normalizedOrderNo = normalizeRequiredOrderNo(orderNo);
        PayOrder order = findUserOrder(userId, normalizedOrderNo);
        if (order == null) {
            throw new NoSuchElementException("订单不存在");
        }

        Integer status = order.getPayStatus();
        if (PAY_STATUS_PAID.equals(status)) {
            throw new IllegalArgumentException("已支付订单不允许取消");
        }
        if (PAY_STATUS_FAILED.equals(status)) {
            throw new IllegalArgumentException("支付失败订单无需取消");
        }
        if (PAY_STATUS_CLOSED.equals(status)) {
            return;
        }

        int updated = payOrderMapper.update(
                null,
                new LambdaUpdateWrapper<PayOrder>()
                        .set(PayOrder::getPayStatus, PAY_STATUS_CLOSED)
                        .eq(PayOrder::getUid, userId)
                        .eq(PayOrder::getOrderNo, normalizedOrderNo)
                        .eq(PayOrder::getPayStatus, PAY_STATUS_PENDING)
        );
        if (updated > 0) {
            log.info("member order cancelled manually, uid={}, orderNo={}", userId, normalizedOrderNo);
            return;
        }

        PayOrder latest = findUserOrder(userId, normalizedOrderNo);
        if (latest != null && PAY_STATUS_CLOSED.equals(latest.getPayStatus())) {
            return;
        }
        if (latest != null && PAY_STATUS_PAID.equals(latest.getPayStatus())) {
            throw new IllegalArgumentException("订单已支付，无法取消");
        }
        throw new IllegalStateException("订单取消失败，请稍后重试");
    }

    @Override
    public void reportOpenTimeout(Long userId, String orderNo, String reason) {
        String normalizedOrderNo = normalizeRequiredOrderNo(orderNo);
        PayOrder order = findUserOrder(userId, normalizedOrderNo);
        if (order == null) {
            throw new NoSuchElementException("订单不存在");
        }
        log.warn(
                "member pay open timeout reported, uid={}, orderNo={}, payStatus={}, reason={}",
                userId, normalizedOrderNo, order.getPayStatus(), StringUtils.hasText(reason) ? reason.trim() : ""
        );
    }

    @Override
    public int autoCloseExpiredOrders() {
        return closeExpiredPendingOrders(null);
    }

    @Override
    public PageResponse<MemberOrderListItemVO> pageMyOrders(Long userId, MemberMyOrderQueryDTO queryDTO) {
        long pageNo = safePage(queryDTO == null ? null : queryDTO.getPage(), 1L);
        long pageSize = safeSize(queryDTO == null ? null : queryDTO.getSize(), 10L);
        Integer payStatus = queryDTO == null ? null : queryDTO.getPayStatus();

        LambdaQueryWrapper<PayOrder> wrapper = new LambdaQueryWrapper<PayOrder>()
                .eq(PayOrder::getBizType, BIZ_TYPE_VIP)
                .eq(PayOrder::getUid, userId)
                .orderByDesc(PayOrder::getCreateTime)
                .orderByDesc(PayOrder::getId);
        if (payStatus != null) {
            wrapper.eq(PayOrder::getPayStatus, payStatus);
        }

        Page<PayOrder> page = payOrderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<PayOrder> records = page.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResponse.of(Collections.<MemberOrderListItemVO>emptyList(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        Map<Long, VipPlan> planMap = loadPlanMap(records);
        List<MemberOrderListItemVO> list = records.stream()
                .map(order -> toMemberListItem(order, planMap.get(order.getBizId())))
                .collect(Collectors.toList());

        return PageResponse.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResponse<AdminPayOrderListItemVO> pageAdminOrders(AdminPayOrderQueryDTO queryDTO) {
        long pageNo = safePage(queryDTO == null ? null : queryDTO.getPage(), 1L);
        long pageSize = safeSize(queryDTO == null ? null : queryDTO.getSize(), 20L);

        LambdaQueryWrapper<PayOrder> wrapper = new LambdaQueryWrapper<PayOrder>()
                .orderByDesc(PayOrder::getCreateTime)
                .orderByDesc(PayOrder::getId);

        if (queryDTO != null) {
            if (StringUtils.hasText(queryDTO.getOrderNo())) {
                wrapper.like(PayOrder::getOrderNo, queryDTO.getOrderNo().trim());
            }
            if (queryDTO.getUid() != null) {
                wrapper.eq(PayOrder::getUid, queryDTO.getUid());
            }
            if (queryDTO.getPayStatus() != null) {
                wrapper.eq(PayOrder::getPayStatus, queryDTO.getPayStatus());
            }
            if (StringUtils.hasText(queryDTO.getPayChannel())) {
                wrapper.eq(PayOrder::getPayChannel, normalizeUpper(queryDTO.getPayChannel()));
            }
            if (StringUtils.hasText(queryDTO.getBizType())) {
                wrapper.eq(PayOrder::getBizType, normalizeUpper(queryDTO.getBizType()));
            }
        }

        Page<PayOrder> page = payOrderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<PayOrder> records = page.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResponse.of(Collections.<AdminPayOrderListItemVO>emptyList(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        Map<Long, VipPlan> planMap = loadPlanMap(records);
        Map<Long, User> userMap = loadUserMap(records);
        List<AdminPayOrderListItemVO> list = records.stream()
                .map(order -> toAdminListItem(order, userMap.get(order.getUid()), planMap.get(order.getBizId())))
                .collect(Collectors.toList());
        return PageResponse.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public AdminPayOrderDetailVO getAdminOrder(String orderNo) {
        String normalizedOrderNo = normalizeRequiredOrderNo(orderNo);
        PayOrder order = findByOrderNo(normalizedOrderNo);
        if (order == null) {
            throw new NoSuchElementException("订单不存在");
        }

        VipPlan plan = vipPlanMapper.selectById(order.getBizId());
        User user = order.getUid() == null ? null : userMapper.selectById(order.getUid());
        return toAdminDetail(order, user, plan);
    }

    private PayOrder buildOrder(Long userId, VipPlan plan) {
        PayOrder order = new PayOrder();
        order.setOrderNo(generateOrderNo());
        order.setUid(userId);
        order.setBizType(BIZ_TYPE_VIP);
        order.setBizId(plan.getId());
        order.setAmountCent(plan.getPriceCent());
        order.setCurrency("CNY");
        order.setPayChannel(PAY_CHANNEL_ALIPAY);
        order.setPayStatus(PAY_STATUS_PENDING);
        order.setCreateTime(new Date());
        return order;
    }

    private void insertWithRetry(PayOrder order) {
        int retry = 0;
        while (retry < 3) {
            try {
                payOrderMapper.insert(order);
                return;
            } catch (DuplicateKeyException ex) {
                retry++;
                order.setOrderNo(generateOrderNo());
            }
        }
        throw new IllegalStateException("订单创建失败，请稍后重试");
    }

    private String normalizeRequiredOrderNo(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            throw new IllegalArgumentException("订单号不能为空");
        }
        return orderNo.trim();
    }

    private PayOrder findUserOrder(Long userId, String orderNo) {
        return payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getBizType, BIZ_TYPE_VIP)
                        .eq(PayOrder::getUid, userId)
                        .eq(PayOrder::getOrderNo, orderNo)
                        .last("limit 1")
        );
    }

    private PayOrder findByOrderNo(String orderNo) {
        return payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getOrderNo, orderNo)
                        .last("limit 1")
        );
    }

    private Map<Long, VipPlan> loadPlanMap(List<PayOrder> records) {
        Set<Long> planIds = records.stream()
                .map(PayOrder::getBizId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (planIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<VipPlan> plans = vipPlanMapper.selectBatchIds(planIds);
        if (plans == null || plans.isEmpty()) {
            return Collections.emptyMap();
        }
        return plans.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(VipPlan::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private Map<Long, User> loadUserMap(List<PayOrder> records) {
        Set<Long> uids = records.stream()
                .map(PayOrder::getUid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (uids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().in(User::getUid, uids)
        );
        if (users == null || users.isEmpty()) {
            return Collections.emptyMap();
        }
        return users.stream()
                .filter(user -> user != null && user.getUid() != null)
                .collect(Collectors.toMap(user -> Long.valueOf(user.getUid()), Function.identity(), (a, b) -> a));
    }

    private MemberOrderDetailVO toMemberDetail(PayOrder order, VipPlan plan) {
        MemberOrderDetailVO vo = new MemberOrderDetailVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setPayStatus(order.getPayStatus());
        vo.setPayStatusText(resolvePayStatusText(order.getPayStatus()));
        vo.setAmountCent(order.getAmountCent());
        vo.setPlanName(plan == null ? "" : plan.getName());
        vo.setPayChannel(order.getPayChannel());
        vo.setBizType(order.getBizType());
        vo.setAlipayTradeNo(order.getAlipayTradeNo());
        vo.setCreateTime(order.getCreateTime());
        vo.setPaidTime(order.getNotifyTime());
        return vo;
    }

    private MemberOrderListItemVO toMemberListItem(PayOrder order, VipPlan plan) {
        MemberOrderListItemVO vo = new MemberOrderListItemVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setPayStatus(order.getPayStatus());
        vo.setPayStatusText(resolvePayStatusText(order.getPayStatus()));
        vo.setAmountCent(order.getAmountCent());
        vo.setPlanName(plan == null ? "" : plan.getName());
        vo.setPayChannel(order.getPayChannel());
        vo.setCreateTime(order.getCreateTime());
        vo.setNotifyTime(order.getNotifyTime());
        return vo;
    }

    private AdminPayOrderListItemVO toAdminListItem(PayOrder order, User user, VipPlan plan) {
        AdminPayOrderListItemVO vo = new AdminPayOrderListItemVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setUid(order.getUid());
        vo.setUserNickname(user == null ? "" : user.getNickname());
        vo.setBizType(order.getBizType());
        vo.setPlanName(plan == null ? "" : plan.getName());
        vo.setAmountCent(order.getAmountCent());
        vo.setPayChannel(order.getPayChannel());
        vo.setPayStatus(order.getPayStatus());
        vo.setPayStatusText(resolvePayStatusText(order.getPayStatus()));
        vo.setAlipayTradeNo(order.getAlipayTradeNo());
        vo.setCreateTime(order.getCreateTime());
        vo.setNotifyTime(order.getNotifyTime());
        return vo;
    }

    private AdminPayOrderDetailVO toAdminDetail(PayOrder order, User user, VipPlan plan) {
        AdminPayOrderDetailVO vo = new AdminPayOrderDetailVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setUid(order.getUid());
        vo.setUserNickname(user == null ? "" : user.getNickname());
        vo.setBizType(order.getBizType());
        vo.setBizId(order.getBizId());
        vo.setPlanName(plan == null ? "" : plan.getName());
        vo.setAmountCent(order.getAmountCent());
        vo.setCurrency(order.getCurrency());
        vo.setPayChannel(order.getPayChannel());
        vo.setPayStatus(order.getPayStatus());
        vo.setPayStatusText(resolvePayStatusText(order.getPayStatus()));
        vo.setAlipayTradeNo(order.getAlipayTradeNo());
        vo.setCreateTime(order.getCreateTime());
        vo.setNotifyTime(order.getNotifyTime());
        vo.setUpdateTime(order.getUpdateTime());
        return vo;
    }

    private String resolvePayStatusText(Integer payStatus) {
        if (PAY_STATUS_PAID.equals(payStatus)) {
            return "已支付";
        }
        if (PAY_STATUS_CLOSED.equals(payStatus)) {
            return "已关闭";
        }
        if (PAY_STATUS_FAILED.equals(payStatus)) {
            return "支付失败";
        }
        if (PAY_STATUS_PENDING.equals(payStatus)) {
            return "待支付";
        }
        return "未知状态";
    }

    private String normalizeUpper(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase();
    }

    private String generateOrderNo() {
        return "VIP" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
    }

    private long safePage(Long value, long fallback) {
        if (value == null || value < 1L) {
            return fallback;
        }
        return value;
    }

    private long safeSize(Long value, long fallback) {
        if (value == null || value < 1L) {
            return fallback;
        }
        return value;
    }

    private int closeExpiredPendingOrders(Long userId) {
        Date cutoffTime = new Date(System.currentTimeMillis() - ORDER_EXPIRE_MILLIS);
        LambdaUpdateWrapper<PayOrder> updateWrapper = new LambdaUpdateWrapper<PayOrder>()
                .set(PayOrder::getPayStatus, PAY_STATUS_CLOSED)
                .eq(PayOrder::getBizType, BIZ_TYPE_VIP)
                .eq(PayOrder::getPayStatus, PAY_STATUS_PENDING)
                .le(PayOrder::getCreateTime, cutoffTime);
        if (userId != null) {
            updateWrapper.eq(PayOrder::getUid, userId);
        }
        int updated = payOrderMapper.update(null, updateWrapper);
        if (updated > 0) {
            log.info("auto close expired member orders, updated={}, uid={}", updated, userId);
        }
        return updated;
    }
}
