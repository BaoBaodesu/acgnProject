package com.acgn.service.recommend;

import java.util.List;

/**
 * 多臂老虎机策略选择服务，基于 UCB（Upper Confidence Bound）进行臂选择。
 */
public interface BanditStrategyService {

    /**
     * 在给定候选策略臂中选择一个当前最优的臂。
     *
     * @param scene   场景标识，例如 home_explore。
     * @param armIds  候选臂 ID 列表，如 explore_random、explore_hot。
     * @return 选择的臂 ID，如果入参为空则返回 null。
     */
    String chooseArm(String scene, List<String> armIds);

    /**
     * 上报一次策略反馈，用于更新指定臂的统计信息。
     *
     * @param scene   场景标识。
     * @param armId   臂 ID。
     * @param reward  本次回报，通常为 [0,1] 之间的数值。
     */
    void recordReward(String scene, String armId, double reward);
}

