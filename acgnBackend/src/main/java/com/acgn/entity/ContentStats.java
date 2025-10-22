package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_stats")
public class ContentStats {

    @TableId(value = "content_id")
    private Long contentId;

    @TableField("content_type")
    private Integer contentType;

    @TableField("view_count")
    private Long viewCount;

    @TableField("like_count")
    private Long likeCount;

    @TableField("collect_count")
    private Long collectCount;

    @TableField("share_count")
    private Long shareCount;

    @TableField("comment_count")
    private Long commentCount;

    @TableField("last_flush_time")
    private LocalDateTime lastFlushTime;
}
