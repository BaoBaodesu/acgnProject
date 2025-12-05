package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class MyGameQuery {

    private String status;

    private String keyword;

    private String platform;

    private Integer page = 1;

    private Integer pageSize = 10;
}
