package com.acgn.modules.game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("game_platform_map")
public class GamePlatformMap {

    @TableId(value = "game_id", type = IdType.INPUT)
    private Long gameId;

    @TableField("platform_id")
    private Long platformId;

    private String note;
}
