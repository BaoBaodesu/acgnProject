package com.acgn.dto.music;

import lombok.Data;

@Data
public class ArtistAdminQuery {
    private String keyword;
    private String type;
    private Integer pageNo;
    private Integer pageSize;
}
