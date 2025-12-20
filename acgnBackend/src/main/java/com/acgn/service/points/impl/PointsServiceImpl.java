package com.acgn.service.points.impl;

import com.acgn.entity.PointsLog;
import com.acgn.entity.User;
import com.acgn.mapper.PointsLogMapper;
import com.acgn.mapper.UserMapper;
import com.acgn.service.points.PointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;

    @Transactional
    @Override
    public void addPoints(Long uid, int points, String changeType, String refOrderNo, Long refContentId, String remark) {
        User user = userMapper.selectByIdForUpdate(uid);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        int current = Optional.ofNullable(user.getPointsBalance()).orElse(0);
        int newBalance = current + points;
        user.setPointsBalance(newBalance);
        userMapper.updateById(user);

        PointsLog log = new PointsLog();
        log.setUid(uid);
        log.setChangeType(changeType);
        log.setChangePoints(points);
        log.setBalanceAfter(newBalance);
        log.setRefOrderNo(refOrderNo);
        log.setRefContentId(refContentId);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        pointsLogMapper.insert(log);
    }

    @Transactional
    @Override
    public void spendPoints(Long uid, int points, String changeType, Long refContentId, String remark) {
        User user = userMapper.selectByIdForUpdate(uid);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        int current = Optional.ofNullable(user.getPointsBalance()).orElse(0);
        if (current < points) {
            throw new IllegalArgumentException("点数不足");
        }
        int newBalance = current - points;
        user.setPointsBalance(newBalance);
        userMapper.updateById(user);

        PointsLog log = new PointsLog();
        log.setUid(uid);
        log.setChangeType(changeType);
        log.setChangePoints(-points);
        log.setBalanceAfter(newBalance);
        log.setRefContentId(refContentId);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        pointsLogMapper.insert(log);
    }

    @Override
    public int getBalance(Long uid) {
        User user = userMapper.selectById(uid);
        return user != null && user.getPointsBalance() != null ? user.getPointsBalance() : 0;
    }
}
