package com.acgn.service.member;

import java.util.Date;

public interface MemberPaySettlementService {

    /**
     * @return true 表示本次完成入账或命中幂等（已支付）；false 表示订单状态异常不可入账
     */
    boolean settlePaidOrder(String orderNo, String alipayTradeNo, Date notifyTime);
}

