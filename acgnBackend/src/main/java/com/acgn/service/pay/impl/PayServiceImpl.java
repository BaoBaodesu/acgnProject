package com.acgn.service.pay.impl;

import com.acgn.config.AlipaySandboxProperties;
import com.acgn.entity.Content;
import com.acgn.entity.PayOrder;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.UserActionType;
import com.acgn.service.pay.PayService;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayServiceImpl implements PayService {

    private static final String CHARSET = "UTF-8";
    private static final String SIGN_TYPE = "RSA2";
    private static final int PAY_STATUS_PENDING = 0;
    private static final int PAY_STATUS_SUCCESS = 1;

    private final PayOrderMapper payOrderMapper;
    private final VipPlanMapper vipPlanMapper;
    private final ContentMapper contentMapper;
    private final UserActionMapper userActionMapper;
    private final VipService vipService;
    private final PointsService pointsService;
    private final AlipaySandboxProperties alipayProps;

    @Override
    public String createVipOrder(Long uid, Long vipPlanId) {
        if (uid == null || vipPlanId == null) {
            throw new IllegalArgumentException("缺少用户或套餐信息");
        }
        VipPlan plan = vipPlanMapper.selectById(vipPlanId);
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new IllegalArgumentException("会员套餐不存在或不可用");
        }
        String orderNo = generateOrderNo("VIP");
        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setUid(uid);
        order.setBizType("VIP");
        order.setBizId(vipPlanId);
        order.setAmountCent(plan.getPriceCent());
        order.setPayStatus(PAY_STATUS_PENDING);
        order.setPayChannel("ALIPAY");
        order.setSubject("会员订阅 - " + plan.getName());
        order.setBody("开通会员套餐: " + plan.getName());
        order.setCreateTime(LocalDateTime.now());
        payOrderMapper.insert(order);
        return buildAlipayForm(order);
    }

    @Override
    public String createPointsOrder(Long uid, int buyPoints) {
        if (uid == null || buyPoints <= 0) {
            throw new IllegalArgumentException("购买点数数量必须大于0");
        }
        // 约定：1 点数 = 1 分（人民币分）
        int amountCent = buyPoints;
        String orderNo = generateOrderNo("PTS");
        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setUid(uid);
        order.setBizType("POINTS");
        order.setBizId((long) buyPoints);
        order.setAmountCent(amountCent);
        order.setPayStatus(PAY_STATUS_PENDING);
        order.setPayChannel("ALIPAY");
        order.setSubject("点数充值");
        order.setBody("购买点数：" + buyPoints);
        order.setCreateTime(LocalDateTime.now());
        payOrderMapper.insert(order);
        return buildAlipayForm(order);
    }

    @Override
    public String createContentUnlockOrder(Long uid, Long contentId) {
        if (uid == null || contentId == null) {
            throw new IllegalArgumentException("缺少用户或内容信息");
        }
        Content content = contentMapper.selectById(contentId);
        if (content == null || content.getPricePoints() == null || content.getPricePoints() <= 0) {
            throw new IllegalArgumentException("内容无需单独解锁");
        }
        String orderNo = generateOrderNo("CNT");
        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setUid(uid);
        order.setBizType("CONTENT_UNLOCK");
        order.setBizId(contentId);
        order.setAmountCent(content.getPricePoints());
        order.setPayStatus(PAY_STATUS_PENDING);
        order.setPayChannel("ALIPAY");
        order.setSubject("解锁内容 - " + content.getTitle());
        order.setBody("解锁内容ID: " + contentId);
        order.setCreateTime(LocalDateTime.now());
        payOrderMapper.insert(order);
        return buildAlipayForm(order);
    }

    @Transactional
    @Override
    public void handleAlipayNotify(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            throw new IllegalArgumentException("通知参数为空");
        }
        try {
            boolean valid = AlipaySignature.rsaCheckV1(
                    params,
                    alipayProps.getAlipayPublicKey(),
                    CHARSET,
                    SIGN_TYPE
            );
            if (!valid) {
                throw new IllegalArgumentException("支付宝验签失败");
            }
        } catch (AlipayApiException e) {
            throw new IllegalStateException("支付宝验签失败", e);
        }

        String orderNo = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        String tradeNo = params.get("trade_no");
        String totalAmountStr = params.get("total_amount");
        String appId = params.get("app_id");
        String sellerId = params.get("seller_id");

        if (!isTradeSuccess(tradeStatus)) {
            log.warn("支付未成功，状态：{}，订单：{}", tradeStatus, orderNo);
            return;
        }

        PayOrder order = payOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            log.warn("支付订单不存在: {}", orderNo);
            return;
        }
        if (Objects.equals(order.getPayStatus(), PAY_STATUS_SUCCESS)) {
            return;
        }

        if (StringUtils.hasText(alipayProps.getAppId()) && !Objects.equals(alipayProps.getAppId(), appId)) {
            log.warn("支付宝回调 appId 不匹配，订单：{}，回调appId: {}", orderNo, appId);
            return;
        }
        if (StringUtils.hasText(alipayProps.getSellerId()) && !Objects.equals(alipayProps.getSellerId(), sellerId)) {
            log.warn("支付宝回调 sellerId 不匹配，订单：{}，回调sellerId: {}", orderNo, sellerId);
            return;
        }
        BigDecimal expectedAmount = BigDecimal.valueOf(order.getAmountCent() == null ? 0 : order.getAmountCent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal notifiedAmount;
        try {
            notifiedAmount = new BigDecimal(totalAmountStr).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.warn("支付宝回调金额解析失败，订单：{}，回调金额：{}", orderNo, totalAmountStr);
            return;
        }
        if (expectedAmount.compareTo(notifiedAmount) != 0) {
            log.warn("支付宝回调金额不匹配，订单：{}，应付：{}，实付：{}", orderNo, expectedAmount, notifiedAmount);
            return;
        }

        order.setPayStatus(PAY_STATUS_SUCCESS);
        order.setAlipayTradeNo(tradeNo);
        order.setPayTime(LocalDateTime.now());
        payOrderMapper.updateById(order);

        String bizType = order.getBizType();
        if ("VIP".equalsIgnoreCase(bizType)) {
            vipService.openVip(order.getUid(), order.getBizId(), order.getOrderNo());
        } else if ("POINTS".equalsIgnoreCase(bizType)) {
            int points = order.getBizId() == null ? 0 : order.getBizId().intValue();
            pointsService.addPoints(order.getUid(), points, "RECHARGE", order.getOrderNo(), null, "支付宝充值");
        } else if ("CONTENT_UNLOCK".equalsIgnoreCase(bizType)) {
            Content content = contentMapper.selectById(order.getBizId());
            if (content != null) {
                int contentType = content.getContentType() == null ? 0 : content.getContentType();
                UserAction existing = userActionMapper.selectOneByUidAndContent(
                        order.getUid(), content.getId(), contentType, UserActionType.UNLOCK_CONTENT.getCode());
                if (existing == null) {
                    UserAction record = new UserAction();
                    record.setUid(order.getUid());
                    record.setContentId(content.getId());
                    record.setContentType(contentType);
                    record.setAction(UserActionType.UNLOCK_CONTENT.getCode());
                    record.setCreatedAt(LocalDateTime.now());
                    userActionMapper.insert(record);
                }
            }
        }
    }

    private String buildAlipayForm(PayOrder order) {
        try {
            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            request.setNotifyUrl(alipayProps.getNotifyUrl());
            request.setReturnUrl(alipayProps.getReturnUrl());
            BigDecimal totalAmount = BigDecimal.valueOf(order.getAmountCent() == null ? 0 : order.getAmountCent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            String bizContent = String.format(
                    "{\"out_trade_no\":\"%s\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\",\"total_amount\":%s,\"subject\":\"%s\",\"body\":\"%s\"}",
                    order.getOrderNo(),
                    totalAmount.toPlainString(),
                    escapeJson(order.getSubject()),
                    escapeJson(order.getBody())
            );
            request.setBizContent(bizContent);
            AlipayClient client = buildClient();
            AlipayTradePagePayResponse response = client.pageExecute(request);
            if (response.isSuccess()) {
                return response.getBody();
            }
            throw new IllegalStateException("调用支付宝下单失败");
        } catch (AlipayApiException e) {
            throw new IllegalStateException("调用支付宝失败", e);
        }
    }

    private String generateOrderNo(String prefix) {
        String safePrefix = StringUtils.hasText(prefix) ? prefix : "ORD";
        return safePrefix + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    private boolean isTradeSuccess(String tradeStatus) {
        return "TRADE_SUCCESS".equalsIgnoreCase(tradeStatus) || "TRADE_FINISHED".equalsIgnoreCase(tradeStatus);
    }

    private AlipayClient buildClient() {
        String gateway = StringUtils.hasText(alipayProps.getGatewayUrl())
                ? alipayProps.getGatewayUrl()
                : "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
        return new DefaultAlipayClient(
                gateway,
                alipayProps.getAppId(),
                alipayProps.getPrivateKey(),
                "json",
                CHARSET,
                alipayProps.getAlipayPublicKey(),
                SIGN_TYPE
        );
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\"", "\\\"");
    }
}
