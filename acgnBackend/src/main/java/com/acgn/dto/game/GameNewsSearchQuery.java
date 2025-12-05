package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameNewsSearchQuery {

    private String keyword;

    private String category;

    private Integer page = 1;

    private Integer pageSize = 10;
}
