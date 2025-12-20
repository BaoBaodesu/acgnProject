package com.acgn.service.pay;

import java.util.Map;

public interface PayService {

    /**
     * 创建会员订单并返回支付宝 form HTML
     */
    String createVipOrder(Long uid, Long vipPlanId);

    /**
     * 创建点数充值订单
     */
    String createPointsOrder(Long uid, int buyPoints);

    /**
     * 点数解锁内容订单（可选）
     */
    String createContentUnlockOrder(Long uid, Long contentId);

    /**
     * 支付宝异步通知回调处理
     */
    void handleAlipayNotify(Map<String, String> params);
}
