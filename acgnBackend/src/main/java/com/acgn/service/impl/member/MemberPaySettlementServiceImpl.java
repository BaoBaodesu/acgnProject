package com.acgn.service.impl.member;

import com.acgn.entity.PayOrder;
import com.acgn.entity.PointsLog;
import com.acgn.entity.User;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.mapper.PointsLogMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.member.MemberPaySettlementService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.util.Calendar;
import java.util.Date;
import java.util.NoSuchElementException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberPaySettlementServiceImpl implements MemberPaySettlementService {

    private static final Integer PAY_STATUS_PENDING = 0;
    private static final Integer PAY_STATUS_PAID = 1;
    private static final String CHANGE_TYPE_BONUS = "BONUS";

    private final PayOrderMapper payOrderMapper;
    private final VipPlanMapper vipPlanMapper;
    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean settlePaidOrder(String orderNo, String alipayTradeNo, Date notifyTime) {
        PayOrder current = findByOrderNo(orderNo);
        if (current == null) {
            throw new NoSuchElementException("订单不存在");
        }

        if (PAY_STATUS_PAID.equals(current.getPayStatus())) {
            log.info("alipay callback idempotent hit, orderNo={}", orderNo);
            return true;
        }
        if (!PAY_STATUS_PENDING.equals(current.getPayStatus())) {
            log.warn("order status not payable, orderNo={}, status={}", orderNo, current.getPayStatus());
            return false;
        }

        Date paidAt = notifyTime == null ? new Date() : notifyTime;
        int updated = payOrderMapper.update(
                null,
                new LambdaUpdateWrapper<PayOrder>()
                        .set(PayOrder::getPayStatus, PAY_STATUS_PAID)
                        .set(PayOrder::getAlipayTradeNo, alipayTradeNo)
                        .set(PayOrder::getNotifyTime, paidAt)
                        .eq(PayOrder::getOrderNo, orderNo)
                        .eq(PayOrder::getPayStatus, PAY_STATUS_PENDING)
        );

        if (updated == 0) {
            PayOrder latest = findByOrderNo(orderNo);
            if (latest != null && PAY_STATUS_PAID.equals(latest.getPayStatus())) {
                log.info("alipay callback idempotent hit after update race, orderNo={}", orderNo);
                return true;
            }
            log.warn("mark order paid failed, orderNo={}", orderNo);
            return false;
        }

        PayOrder paidOrder = findByOrderNo(orderNo);
        if (paidOrder == null) {
            throw new NoSuchElementException("订单不存在");
        }

        VipPlan plan = vipPlanMapper.selectById(paidOrder.getBizId());
        if (plan == null) {
            throw new NoSuchElementException("会员套餐不存在");
        }

        User user = userMapper.selectById(paidOrder.getUid());
        if (user == null) {
            throw new NoSuchElementException("用户不存在");
        }

        Date now = new Date();
        Date base = now;
        if (Optional.ofNullable(user.getVip()).orElse(0) == 1
                && user.getVipExpireTime() != null
                && user.getVipExpireTime().after(now)) {
            base = user.getVipExpireTime();
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(base);
        calendar.add(Calendar.DAY_OF_YEAR, Optional.ofNullable(plan.getDurationDays()).orElse(0));
        Date newExpireTime = calendar.getTime();

        int currentBalance = Optional.ofNullable(user.getPointsBalance()).orElse(0);
        int bonusPoints = Optional.ofNullable(plan.getBonusPoints()).orElse(0);
        int newBalance = currentBalance + bonusPoints;

        User updateUser = new User();
        updateUser.setUid(user.getUid());
        updateUser.setVip(1);
        updateUser.setVipExpireTime(newExpireTime);
        if (bonusPoints > 0) {
            updateUser.setPointsBalance(newBalance);
        }
        userMapper.updateById(updateUser);

        if (bonusPoints > 0) {
            PointsLog pointsLog = new PointsLog();
            pointsLog.setUid(paidOrder.getUid());
            pointsLog.setChangeType(CHANGE_TYPE_BONUS);
            pointsLog.setChangePoints(bonusPoints);
            pointsLog.setBalanceAfter(newBalance);
            pointsLog.setRefOrderNo(orderNo);
            pointsLog.setRemark("VIP套餐赠送点数");
            pointsLogMapper.insert(pointsLog);
        }

        log.info(
                "member activated successfully, orderNo={}, uid={}, planId={}, expireTime={}, bonusPoints={}",
                orderNo, paidOrder.getUid(), paidOrder.getBizId(), newExpireTime, bonusPoints
        );
        return true;
    }

    private PayOrder findByOrderNo(String orderNo) {
        return payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getOrderNo, orderNo)
                        .last("limit 1")
        );
    }
}

