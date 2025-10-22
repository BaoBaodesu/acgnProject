package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("anime")
public class Anime {

    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    @TableField("title_cn")
    private String titleCn;

    @TableField("title_jp")
    private String titleJp;

    @TableField("title_en")
    private String titleEn;

    @TableField("release_date")
    private LocalDate releaseDate;

    private String region;

    @TableField("total_episodes")
    private Integer totalEpisodes;

    private String type;

    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
