package com.acgn.modules.game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("game")
public class Game {

    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    private String developer;

    private String publisher;

    @TableField("release_date")
    private Date releaseDate;

    @TableField("cover_banner_url")
    private String coverBannerUrl;

    @TableField("descr_brief")
    private String descrBrief;

    @TableField("download_count")
    private Long downloadCount;

    private Integer status;

    @TableField("upload_time")
    private Date uploadTime;

    @TableField("update_time")
    private Date updateTime;

    @TableField("is_deleted")
    private Boolean isDeleted;
}
