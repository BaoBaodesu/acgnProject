package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("video_media")
public class VideoMedia {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("content_id")
    private Long contentId;

    @TableField("episode_id")
    private Long episodeId;

    private String quality;

    private String codec;

    @TableField("bitrate_kbps")
    private Integer bitrateKbps;

    private String url;

    @TableField("size_bytes")
    private Long sizeBytes;

    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
