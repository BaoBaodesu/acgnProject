package com.acgn.dto.game;

import lombok.Data;

@Data
public class GameAdminQuery {

    private String keyword;
    private Integer status;
    private String platformCode;
    private Long tagId;

    private Integer pageNo = 1;
    private Integer pageSize = 20;
}
