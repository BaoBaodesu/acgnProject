package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class AlbumAdminDto {
    private Long id;
    private Long contentId;
    private Long albumId;
    private String title;
    private String name;
    private String coverUrl;
    private String artistName;
    private Long primaryArtistId;
    private List<Long> artistIds;
    private String description;
    private Integer trackCount;
    private List<Long> trackIds;
    private List<String> tags;
    private Integer status;
    private Boolean isFeatured;
}
