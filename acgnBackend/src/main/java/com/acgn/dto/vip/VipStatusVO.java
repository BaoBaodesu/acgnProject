package com.acgn.dto.vip;

import java.util.Date;
import lombok.Data;

@Data
public class VipStatusVO {
    private boolean vip;
    private Date vipExpireTime;
    private Integer pointsBalance;
}
