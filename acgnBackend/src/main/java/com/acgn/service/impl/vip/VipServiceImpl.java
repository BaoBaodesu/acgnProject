package com.acgn.service.impl.vip;

import com.acgn.entity.User;
import com.acgn.entity.VipPlan;
import com.acgn.entity.enums.PointsChangeType;
import com.acgn.entity.enums.VipLevel;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

@Service
@RequiredArgsConstructor
public class VipServiceImpl implements VipService {

    private final VipPlanMapper vipPlanMapper;
    private final UserMapper userMapper;
    private final PointsService pointsService;

    @Override
    @Transactional
    public void openVip(Long uid, Long vipPlanId, String orderNo) {
        Assert.notNull(uid, "用户ID不能为空");
        Assert.notNull(vipPlanId, "会员套餐ID不能为空");

        VipPlan plan = vipPlanMapper.selectById(vipPlanId);
        if (plan == null || !Objects.equals(plan.getStatus(), 1)) {
            throw new IllegalArgumentException("会员套餐不可用");
        }

        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        Date now = new Date();
        Date oldExpire = user.getVipExpireTime();
        Date base = (oldExpire != null && oldExpire.after(now)) ? oldExpire : now;

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(base);
        calendar.add(Calendar.DAY_OF_YEAR, plan.getDurationDays());
        Date newExpire = calendar.getTime();

        user.setVip(VipLevel.VIP.getCode());
        user.setVipExpireTime(newExpire);
        userMapper.updateById(user);

        int bonus = plan.getBonusPoints() == null ? 0 : plan.getBonusPoints();
        if (bonus > 0) {
            pointsService.addPoints(uid, bonus, PointsChangeType.BONUS.getCode(), orderNo, null, "开通会员赠送点数");
        }
    }

    @Override
    public boolean isVip(Long uid) {
        User user = userMapper.selectById(uid);
        if (user == null) {
            return false;
        }
        Date expire = user.getVipExpireTime();
        return Objects.equals(user.getVip(), VipLevel.VIP.getCode()) && expire != null && expire.after(new Date());
    }

    @Override
    public Date getVipExpireTime(Long uid) {
        User user = userMapper.selectById(uid);
        return user != null ? user.getVipExpireTime() : null;
    }
}
