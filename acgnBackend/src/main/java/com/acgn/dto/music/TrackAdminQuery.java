package com.acgn.dto.music;

import lombok.Data;

@Data
public class TrackAdminQuery {
    private String keyword;
    private Integer status;
    private Long albumId;
    private Integer pageNo;
    private Integer pageSize;
}
