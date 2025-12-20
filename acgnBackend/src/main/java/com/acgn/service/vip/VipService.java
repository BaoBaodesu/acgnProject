package com.acgn.service.vip;

import java.util.Date;

public interface VipService {

    void openVip(Long uid, Long vipPlanId, String orderNo);

    boolean isVip(Long uid);

    Date getVipExpireTime(Long uid);
}
