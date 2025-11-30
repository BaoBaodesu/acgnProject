package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class TrackAdminSaveRequest {
    private Long contentId;
    private String title;
    private String coverUrl;
    private Long albumId;
    private List<Long> artistIds;
    private Integer durationSeconds;
    private Integer status;
}
