package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("novel_chapter_content")
public class NovelChapterContent {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("chapter_id")
    private Long chapterId;

    @TableField("content_text")
    private String contentText;
}
