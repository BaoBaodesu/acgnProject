package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("content_tag")
public class ContentTag {

    @TableField("content_id")
    private Long contentId;

    @TableField("tag_id")
    private Long tagId;

    @TableField("content_type")
    private Integer contentType;
}
