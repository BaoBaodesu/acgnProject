package com.acgn.entity.notify;

import lombok.Data;

import java.util.Date;

@Data
public class UserNotifyInbox {
    private Long id;
    private Long notifyId;
    private Long uid;
    private Integer category;
    private Boolean isRead;
    private Boolean isArchived;
    private Boolean isDeleted;
    private Date createTime;
    private Date readTime;
    private Date updateTime;
}
