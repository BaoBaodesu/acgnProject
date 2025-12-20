package com.acgn.dto.content;

import lombok.Data;

import java.util.Date;

@Data
public class ContentAccessDTO {
    private Long contentId;
    private Integer contentType;
    private boolean vipOnly;
    private Integer pricePoints;
    private boolean unlocked;
    private boolean vip;
    private Date vipExpireTime;
    private Integer pointsBalance;
    private boolean accessible;
}
