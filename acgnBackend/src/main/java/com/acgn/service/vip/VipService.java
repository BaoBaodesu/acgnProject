package com.acgn.service.vip;

import java.util.Date;

public interface VipService {

    /**
     * 判断用户是否为有效会员。
     */
    boolean isVip(Long uid);

    /**
     * 获取用户的会员到期时间。
     */
    Date getVipExpireTime(Long uid);
}
