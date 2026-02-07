package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("music_artist")
public class MusicArtist {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long musicId;

    private Long artistId;

    private String role;

    private Integer sortOrder;

    private LocalDateTime createTime;
}
