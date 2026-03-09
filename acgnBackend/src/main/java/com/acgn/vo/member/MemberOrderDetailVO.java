package com.acgn.vo.member;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;
import lombok.Data;

@Data
public class MemberOrderDetailVO {
    private String orderNo;
    private Integer payStatus;
    private String payStatusText;
    private Integer amountCent;
    private String planName;
    private String payChannel;
    private String bizType;
    private String alipayTradeNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date paidTime;
}
