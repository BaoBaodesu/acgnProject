package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_watch_state")
public class UserWatchState {
    private Long uid;

    private Long contentId;
    private Integer contentType;

    private Integer unitType;
    private Long unitId;

    private LocalDateTime lastViewAt;
    private Integer lastProgress;

    private Integer totalPlayed;
    private Integer watchCount;
    private LocalDateTime updatedAt;
}
