package com.acgn.service.vip;

import java.util.Date;

public interface VipService {

    /**
     * 支付成功后开通/续费会员
     */
    void openVip(Long uid, Long vipPlanId, String orderNo);

    /**
     * 判断当前是否会员
     */
    boolean isVip(Long uid);

    /**
     * 获取会员到期时间
     */
    Date getVipExpireTime(Long uid);
}
