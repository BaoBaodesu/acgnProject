package com.acgn.vo.member;

import lombok.Data;

@Data
public class PaymentChannelOptionVO {
    private String label;
    private Boolean enabled;
    private Boolean available;
    private String tip;
}

