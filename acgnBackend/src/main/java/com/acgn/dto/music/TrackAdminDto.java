package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class TrackAdminDto {
    private Long id;
    private Long contentId;
    private String title;
    private String coverUrl;
    private Long albumId;
    private String albumTitle;
    private String albumName;
    private String artistNames;
    private String artistName;
    private Integer durationSeconds;
    private Integer status;
    private List<Long> tagIds;
    private List<String> tagNames;
}
