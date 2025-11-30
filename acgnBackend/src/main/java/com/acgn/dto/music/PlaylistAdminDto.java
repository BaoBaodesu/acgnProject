package com.acgn.dto.music;

import lombok.Data;

@Data
public class PlaylistAdminDto {
    private Long id;
    private String title;
    private String coverUrl;
    private String description;
    private Integer trackCount;
    private Integer status;
    private Boolean isPublic;
}
