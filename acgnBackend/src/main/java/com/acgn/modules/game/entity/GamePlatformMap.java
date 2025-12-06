package com.acgn.modules.game.entity;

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
@TableName("game_platform_map")
public class GamePlatformMap {

    private Long gameId;

    private Long platformId;

    private String note;
}
