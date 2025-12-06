package com.acgn.modules.game.admin.dto;

import lombok.Data;

import java.util.Date;

@Data
public class GameAdminQueryDTO {
    private String keyword;
    private String platformCode;
    private Integer status;
    private Date releaseStart;
    private Date releaseEnd;
    private Long tagId;
    private Integer pageNo = 1;
    private Integer pageSize = 20;
}
