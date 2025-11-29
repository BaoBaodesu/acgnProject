package com.acgn.controller.admin.music.request;

import lombok.Data;

@Data
public class AlbumAdminQuery {

    private String keyword;

    private Integer status;

    private Long artistId;

    private Long pageNo = 1L;

    private Long pageSize = 10L;
}
