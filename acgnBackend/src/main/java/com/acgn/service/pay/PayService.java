package com.acgn.service.pay;

import java.util.Map;

public interface PayService {

    String createVipOrder(Long uid, Long vipPlanId);

    String createPointsOrder(Long uid, int buyPoints);

    void handleAlipayNotify(Map<String, String> params);

    Map<String, Object> getOrderDetail(String orderNo);
}
