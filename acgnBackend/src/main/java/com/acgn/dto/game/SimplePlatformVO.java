package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class SimplePlatformVO {

    private String code;

    private String name;

    private String logoUrl;
}
