package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment_stats")
public class CommentStats {

    @TableId(value = "comment_id")
    private Long commentId;

    @TableField("like_count")
    private Long likeCount;

    @TableField("unlike_count")
    private Long unlikeCount;

    @TableField("last_flush_time")
    private LocalDateTime lastFlushTime;
}
