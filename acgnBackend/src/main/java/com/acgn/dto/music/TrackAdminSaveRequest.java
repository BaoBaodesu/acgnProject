package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class TrackAdminSaveRequest {
    private Long contentId;
    private String title;
    private String coverUrl;
    private Long albumId;
    private String albumName;
    private List<Long> artistIds;
    private String artistName;
    private Integer durationSeconds;
    private Integer status;
    private List<Long> tagIds;
}
