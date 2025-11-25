package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("novel")
public class Novel {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String title;

    private String author;

    /** 状态：0连载中 1完结 2下架 等，可按业务扩展 */
    private Integer status;

    @TableField("word_count")
    private Long wordCount;

    @TableField("total_chapters")
    private Integer totalChapters;

    @TableField("latest_chapter_id")
    private Long latestChapterId;

    @TableField("latest_chapter_title")
    private String latestChapterTitle;

    @TableField("latest_update_time")
    private LocalDateTime latestUpdateTime;

    @TableField("reading_direction")
    private Integer readingDirection;

    private String category;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField(value = "is_deleted", insertStrategy = FieldStrategy.NOT_NULL)
    private Integer isDeleted;
}
