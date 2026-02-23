package com.acgn.service.notify.dto;

import lombok.Data;

import java.util.Date;

@Data
public class NotifyDTO {
    private Long inboxId;
    private Long notifyId;
    private Integer category;
    private String bizType;
    private Long actorUid;
    private Integer targetType;
    private Long targetId;
    private String title;
    private String content;
    private String payload;
    private Integer level;
    private Integer aggregateCount;
    private Boolean read;
    private Date createTime;
}
