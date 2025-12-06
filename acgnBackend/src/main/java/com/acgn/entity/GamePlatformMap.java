package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("game_platform_map")
public class GamePlatformMap {

    @TableField("game_id")
    private Long gameId;

    @TableField("platform_id")
    private Long platformId;

    private String note;
}
