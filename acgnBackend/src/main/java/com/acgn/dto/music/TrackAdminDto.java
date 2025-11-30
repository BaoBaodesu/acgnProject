package com.acgn.dto.music;

import lombok.Data;

@Data
public class TrackAdminDto {
    private Long contentId;
    private String title;
    private String coverUrl;
    private String albumTitle;
    private String artistNames;
    private Integer durationSeconds;
    private Integer status;
}
