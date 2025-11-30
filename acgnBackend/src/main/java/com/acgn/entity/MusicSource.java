package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("music_source")
public class MusicSource {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long musicId;

    private Integer qualityLevel;

    private String codec;

    private Integer bitrateKbps;

    private Integer sampleRate;

    private Integer bitDepth;

    private Integer channels;

    private Integer durationSeconds;

    private Long fileSizeBytes;

    private String url;

    private Integer status;

    private Date createTime;

    private Date updateTime;
}
