package com.acgn.service.vip.impl;

import com.acgn.entity.User;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class VipServiceImpl implements VipService {

    private final VipPlanMapper vipPlanMapper;
    private final UserMapper userMapper;
    private final PointsService pointsService;

    @Transactional
    @Override
    public void openVip(Long uid, Long vipPlanId, String orderNo) {
        VipPlan plan = vipPlanMapper.selectById(vipPlanId);
        if (plan == null || plan.getStatus() != null && plan.getStatus() != 1) {
            throw new IllegalArgumentException("会员套餐不存在或不可用");
        }
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        Date now = new Date();
        Date base = user.getVipExpireTime() != null && user.getVipExpireTime().after(now)
                ? user.getVipExpireTime()
                : now;

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(base);
        calendar.add(Calendar.DAY_OF_YEAR, plan.getDurationDays() == null ? 0 : plan.getDurationDays());
        Date newExpire = calendar.getTime();

        user.setVip(1);
        user.setVipExpireTime(newExpire);
        userMapper.updateById(user);

        if (plan.getBonusPoints() != null && plan.getBonusPoints() > 0) {
            pointsService.addPoints(uid, plan.getBonusPoints(), "BONUS", orderNo, null, "会员赠送点数");
        }
    }

    @Override
    public boolean isVip(Long uid) {
        if (uid == null) {
            return false;
        }
        User user = userMapper.selectById(uid);
        if (user == null) {
            return false;
        }
        if (user.getVip() == null || user.getVip() == 0) {
            return false;
        }
        Date expire = user.getVipExpireTime();
        return expire != null && expire.after(new Date());
    }

    @Override
    public Date getVipExpireTime(Long uid) {
        if (uid == null) {
            return null;
        }
        User user = userMapper.selectById(uid);
        return user != null ? user.getVipExpireTime() : null;
    }
}
