package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_watch_event")
public class UserWatchEvent {
    private Long id;
    private Long uid;

    private Long contentId;
    private Integer contentType;

    private Integer unitType;
    private Long unitId;

    private LocalDateTime viewAt;
    private Integer progress;
    private Integer played;

    private Integer source;
    private String extra;
    private Integer isDeleted;
    private LocalDateTime createdAt;
}
