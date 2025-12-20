package com.acgn.service.impl.points;

import com.acgn.entity.PointsLog;
import com.acgn.entity.User;
import com.acgn.mapper.PointsLogMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.service.points.PointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;

    @Override
    @Transactional
    public void addPoints(Long uid, int points, String changeType, String refOrderNo, Long refContentId, String remark) {
        internalChange(uid, points, changeType, refOrderNo, refContentId, remark);
    }

    @Override
    @Transactional
    public void spendPoints(Long uid, int points, String changeType, Long refContentId, String remark) {
        internalChange(uid, -Math.abs(points), changeType, null, refContentId, remark);
    }

    @Override
    public int getBalance(Long uid) {
        User user = userMapper.selectById(uid);
        return user != null && user.getPointsBalance() != null ? user.getPointsBalance() : 0;
    }

    private void internalChange(Long uid, int delta, String changeType, String refOrderNo, Long refContentId, String remark) {
        Assert.notNull(uid, "用户ID不能为空");
        int affected = userMapper.changePoints(uid, delta);
        if (affected <= 0) {
            throw new IllegalStateException("点数余额不足或更新失败");
        }
        int balance = getBalance(uid);
        PointsLog log = new PointsLog();
        log.setUid(uid);
        log.setChangeType(changeType);
        log.setChangePoints(delta);
        log.setBalanceAfter(balance);
        log.setRefOrderNo(refOrderNo);
        log.setRefContentId(refContentId);
        log.setRemark(remark);
        pointsLogMapper.insert(log);
    }
}
