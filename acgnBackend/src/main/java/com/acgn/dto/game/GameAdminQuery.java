package com.acgn.dto.game;

import lombok.Data;

@Data
public class GameAdminQuery {

    private String keyword;
    private Integer status;
    /** 平台筛选，传平台 code（如 steam、pc） */
    private String platformCode;
    private Long tagId;

    private Integer pageNo = 1;
    private Integer pageSize = 20;
}
