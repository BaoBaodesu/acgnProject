package com.acgn.controller.admin.music.request;

import lombok.Data;

import java.util.List;

@Data
public class TrackAdminSaveRequest {

    private String title;

    private List<Long> artistIds;

    private Long albumId;

    private String coverUrl;

    private Integer durationSeconds;

    private List<Long> tagIds;

    private Integer status;
}
