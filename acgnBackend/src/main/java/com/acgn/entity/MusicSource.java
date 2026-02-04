package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("music_source")
public class MusicSource {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("content_id")
    private Long contentId;

    @TableField("format")
    private String format;

    @TableField("bitrate_kbps")
    private Integer bitrateKbps;

    @TableField("url")
    private String url;

    @TableField("size_bytes")
    private Long sizeBytes;

    @TableField("duration_seconds")
    private Integer durationSeconds;

    @TableField("quality_level")
    private Integer qualityLevel;

    @TableField("status")
    private Integer status;

    @TableField("create_time")
    private LocalDateTime createTime;
}
