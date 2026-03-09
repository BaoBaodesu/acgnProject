package com.acgn.vo.member;

import lombok.Data;

@Data
public class PaymentChannelConfigVO {
    private PaymentChannelOptionVO alipay;
    private PaymentChannelOptionVO wechat;
}

