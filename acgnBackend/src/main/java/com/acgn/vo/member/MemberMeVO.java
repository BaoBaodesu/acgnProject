package com.acgn.vo.member;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;
import lombok.Data;

@Data
public class MemberMeVO {
    private Integer vip;
    private Boolean vipActive;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date vipExpireTime;

    private Integer pointsBalance;
    private MemberPrivilegeConfigVO privilegeConfig;
    private PaymentChannelConfigVO paymentChannelConfig;
}

