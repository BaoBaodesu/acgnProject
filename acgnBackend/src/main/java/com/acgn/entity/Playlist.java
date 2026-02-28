package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("playlist")
public class Playlist {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String title;

    @TableField("cover_url")
    private String coverUrl;

    private String description;

    @TableField("owner_id")
    private Long ownerId;

    private Integer type;

    @TableField("is_public")
    private Integer isPublic;

    @TableField("tag_text")
    private String tagText;

    private Integer status;

    @TableField("play_count")
    private Long playCount;

    @TableField("favorite_count")
    private Long favoriteCount;

    @TableField(value = "create_time")
    private LocalDateTime createTime;

    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField("is_deleted")
    private Integer isDeleted;

    @TableField(exist = false)
    private String ownerName;

    @TableField("short_name")
    private String shortName;

    @TableField("is_featured")
    private Integer isFeatured;
}
