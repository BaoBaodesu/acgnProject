package com.acgn.modules.game.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("game_platform_map")
public class GamePlatformMap {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long gameId;
    private String platformCode;
    private Date releaseDate;
    private String edition;
    private String storeUrl;
}
