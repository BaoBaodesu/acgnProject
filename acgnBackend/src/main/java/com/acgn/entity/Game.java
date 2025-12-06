package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("game")
public class Game {

    @TableId(type = IdType.INPUT)
    private Long id;

    private String developer;
    private String publisher;

    @TableField("release_date")
    private LocalDate releaseDate;

    @TableField("cover_banner_url")
    private String coverBannerUrl;

    @TableField("descr_brief")
    private String descrBrief;

    @TableField("download_count")
    private Long downloadCount;

    private Integer status;

    @TableField(value = "upload_time", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER, fill = FieldFill.INSERT)
    private LocalDateTime uploadTime;

    @TableField(value = "update_time", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER, fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField("is_deleted")
    private Integer isDeleted;
}
