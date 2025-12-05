package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GamePatchModQuery {

    private Long gameId;

    private String type;

    private String platformCode;

    private Integer page = 1;

    private Integer pageSize = 10;
}
