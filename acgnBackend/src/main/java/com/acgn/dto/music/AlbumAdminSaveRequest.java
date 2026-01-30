package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class AlbumAdminSaveRequest {
    private String title;
    private String coverUrl;
    private String artistName;
    private String description;
    private String releaseDate;
    private String region;
    private String label;
    private Integer status;
    private List<Long> trackIds;
}
