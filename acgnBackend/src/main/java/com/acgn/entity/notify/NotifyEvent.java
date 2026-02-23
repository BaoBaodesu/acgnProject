package com.acgn.entity.notify;

import lombok.Data;

import java.util.Date;

@Data
public class NotifyEvent {
    private Long id;
    private String bizType;
    private Long actorUid;
    private Integer targetType;
    private Long targetId;
    private String title;
    private String content;
    private String payload;
    private Integer level;
    private String dedupKey;
    private Integer aggregateCount;
    private Date createTime;
    private Date updateTime;
}
