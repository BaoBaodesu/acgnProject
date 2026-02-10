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

    @TableField("render_type")
    private String renderType;

    @TableField("resource_path")
    private String resourcePath;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public void setChapterId(Long chapterId) {
        this.chapterId = chapterId;
    }

    public String getContentText() {
        return contentText;
    }

    public void setContentText(String contentText) {
        this.contentText = contentText;
    }
}
