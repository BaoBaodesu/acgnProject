package com.acgn.vo.member;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;
import lombok.Data;

@Data
public class AdminPayOrderDetailVO {

    private String orderNo;
    private Long uid;
    private String userNickname;
    private String bizType;
    private Long bizId;
    private String planName;
    private Integer amountCent;
    private String currency;
    private String payChannel;
    private Integer payStatus;
    private String payStatusText;
    private String alipayTradeNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date notifyTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}

