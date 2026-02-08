package com.acgn.dto.music;

import lombok.Data;

@Data
public class PlaylistAdminQuery {
    private String keyword;
    private String scope;
    private Long ownerId;
    private String ownerKeyword;
    private Integer type;
    private Integer status;
    private Integer pageNo;
    private Integer pageSize;
}
