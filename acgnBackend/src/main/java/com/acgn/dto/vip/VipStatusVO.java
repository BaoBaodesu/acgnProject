package com.acgn.dto.vip;

import lombok.Data;

import java.util.Date;

@Data
public class VipStatusVO {
    private boolean vip;
    private Date vipExpireTime;
    private Integer pointsBalance;
}
