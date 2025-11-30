package com.acgn.dto.music;

import lombok.Data;

@Data
public class PlaylistAdminQuery {
    private String keyword;
    private Integer status;
    private Integer pageNo;
    private Integer pageSize;
}
