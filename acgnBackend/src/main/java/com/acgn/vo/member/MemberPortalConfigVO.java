package com.acgn.vo.member;

import lombok.Data;

@Data
public class MemberPortalConfigVO {

    private MemberPrivilegeConfigVO memberPrivilegeConfig;
    private PaymentChannelConfigVO paymentChannelConfig;
}
