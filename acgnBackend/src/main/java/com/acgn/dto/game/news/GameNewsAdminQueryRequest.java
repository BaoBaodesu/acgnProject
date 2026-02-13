package com.acgn.dto.game.news;

import lombok.Data;

@Data
public class GameNewsAdminQueryRequest {

    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private Integer status;
    private Long gameId;
    private String orderBy = "publish_time";
    private String orderDir = "desc";
}
