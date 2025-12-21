package com.acgn.dto.user;

import lombok.Data;

import java.util.Date;

@Data
public class VipStatusVO {

    private boolean vip;
    private Date vipExpireTime;
    private int pointsBalance;
}
