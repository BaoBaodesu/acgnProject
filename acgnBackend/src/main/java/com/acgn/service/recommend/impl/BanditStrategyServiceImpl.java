package com.acgn.service.recommend.impl;

import com.acgn.service.recommend.BanditStrategyService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * 基于 UCB1 的简单多臂老虎机实现，使用内存统计各策略的平均回报与尝试次数。
 *
 * <p>说明：
 * - 当前实现以内存为主，适合作为在线实验与论文 Demo，后续可替换为持久化版本。
 * - 通过 {@link #recordReward(String, String, double)} 接收埋点聚合后的回报信号。
 */
@Service
@Slf4j
public class BanditStrategyServiceImpl implements BanditStrategyService {

    /**
     * UCB 探索系数，值越大越偏向探索。
     */
    private static final double EXPLORATION_COEFF = 1.2;

    /**
     * 统计 Map，维度为 scene:armId -> 统计值。
     */
    private final Map<String, ArmStat> stats = new ConcurrentHashMap<>();

    private final AtomicLong globalCounter = new AtomicLong(0L);

    @Override
    public String chooseArm(String scene, List<String> armIds) {
        if (scene == null || CollectionUtils.isEmpty(armIds)) {
            return null;
        }
        if (armIds.size() == 1) {
            return armIds.get(0);
        }
        long total = Math.max(globalCounter.get(), 1L);

        String bestArm = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (String armId : armIds) {
            String key = key(scene, armId);
            ArmStat stat = stats.computeIfAbsent(key, k -> new ArmStat());
            // 任何未尝试过的臂优先被选中一次，保证基础探索
            if (stat.getTrials() == 0) {
                return armId;
            }
            double mean = stat.getTrials() == 0 ? 0.0 : stat.getRewardSum() / stat.getTrials();
            double ucb = mean + EXPLORATION_COEFF * Math.sqrt(2.0 * Math.log(total) / stat.getTrials());
            if (ucb > bestScore) {
                bestScore = ucb;
                bestArm = armId;
            }
        }
        return bestArm != null ? bestArm : armIds.get(0);
    }

    @Override
    public void recordReward(String scene, String armId, double reward) {
        if (scene == null || armId == null) {
            return;
        }
        if (reward < 0) {
            reward = 0;
        }
        if (reward > 1) {
            reward = 1;
        }
        String key = key(scene, armId);
        ArmStat stat = stats.computeIfAbsent(key, k -> new ArmStat());
        stat.addTrial(reward);
        globalCounter.incrementAndGet();
    }

    private String key(String scene, String armId) {
        return scene + ":" + armId;
    }

    @Data
    private static class ArmStat {
        private long trials;
        private double rewardSum;

        void addTrial(double reward) {
            this.trials++;
            this.rewardSum += reward;
        }
    }
}

