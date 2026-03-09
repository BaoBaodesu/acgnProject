package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("album")
public class Album {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("content_id")
    private Long contentId;

    private String title;

    @TableField("cover_url")
    private String coverUrl;

    private String description;

    @TableField("primary_artist_id")
    private Long primaryArtistId;

    @TableField("artist_name")
    private String artistName;

    @TableField("release_date")
    private LocalDate releaseDate;

    @TableField("total_tracks")
    private Integer totalTracks;

    @TableField("total_duration")
    private Integer totalDuration;

    private String region;

    private String label;

    private Integer status;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField("is_deleted")
    private Integer isDeleted;

    @TableField("is_featured")
    private Integer isFeatured;

    @TableField("featured_at")
    private LocalDateTime featuredAt;
}
