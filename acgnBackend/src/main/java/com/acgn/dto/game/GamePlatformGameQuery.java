package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GamePlatformGameQuery {

    private String mode;

    private Integer page = 1;

    private Integer pageSize = 10;

    private String sort;
}
