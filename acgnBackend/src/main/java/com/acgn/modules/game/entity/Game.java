package com.acgn.modules.game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String originalTitle;

    private String alias;

    private String coverImageUrl;

    private String coverBannerUrl;

    private String descrBrief;

    private String description;

    private Date releaseDate;

    private String region;

    private String developer;

    private String publisher;

    private String genres;

    private String languageSupport;

    private Integer playerMin;

    private Integer playerMax;

    private Boolean coOpSupport;

    private Integer status;

    private Date createTime;

    private Date updateTime;

    private Boolean isDeleted;
}
