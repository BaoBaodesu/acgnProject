package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class MonthlyHighlightVO {

    private GameBriefVO highlightGame;

    private String summary;
}
