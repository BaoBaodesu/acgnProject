package com.acgn.dto;

import com.acgn.dto.game.GameBriefVO;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class MonthlyHighlightVO {

    private GameBriefVO highlightGame;

    private String summary;
}
