package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameTagVO {

    private Long id;

    private String name;

    private String slug;

    private String type;

    private String description;
}
