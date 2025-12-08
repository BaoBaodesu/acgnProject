package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameStatsVO {

    private Long viewCount;

    private Long favoriteCount;

    private Long playCount;
}
