package com.acgn.dto.music;

import lombok.Data;

@Data
public class AlbumAdminDto {
    private Long id;
    private String title;
    private String coverUrl;
    private String artistName;
    private String description;
    private Integer trackCount;
    private Integer status;
}
