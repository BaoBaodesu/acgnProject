package com.acgn.modules.game.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("game")
public class Game {

    @TableId(type = IdType.INPUT)
    private Long id;

    private String developer;

    private String publisher;

    private Date releaseDate;

    private String coverBannerUrl;

    private String descrBrief;

    private Long downloadCount;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private Date uploadTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Boolean isDeleted;

    @TableField(exist = false)
    private String title;

    @TableField(exist = false)
    private String originalTitle;

    @TableField(exist = false)
    private String alias;

    @TableField(exist = false)
    private String coverImageUrl;

    @TableField(exist = false)
    private String description;

    @TableField(exist = false)
    private String region;

    @TableField(exist = false)
    private String genres;

    @TableField(exist = false)
    private String languageSupport;

    @TableField(exist = false)
    private Integer playerMin;

    @TableField(exist = false)
    private Integer playerMax;

    @TableField(exist = false)
    private Boolean coOpSupport;
}
