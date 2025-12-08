package com.acgn.dto;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class SimplePlatformVO {

    private String code;

    private String name;

    private String logoUrl;
}
