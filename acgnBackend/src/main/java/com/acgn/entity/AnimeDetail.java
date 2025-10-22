package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

@Data
@TableName("anime_detail")
public class AnimeDetail {

    @TableId(value = "anime_id", type = IdType.INPUT)
    private Long animeId;

    private String summary;

    private String director;

    private String producer;

    private String studio;

    @TableField("main_characters")
    private String mainCharacters;

    @TableField("main_cv")
    private String mainCv;

    private String tags;

    @Version
    private Integer version;
}
