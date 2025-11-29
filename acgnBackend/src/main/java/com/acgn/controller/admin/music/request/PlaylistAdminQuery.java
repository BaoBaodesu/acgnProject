package com.acgn.controller.admin.music.request;

import lombok.Data;

@Data
public class PlaylistAdminQuery {

    private String keyword;

    private Integer status;

    private Long pageNo = 1L;

    private Long pageSize = 10L;
}
