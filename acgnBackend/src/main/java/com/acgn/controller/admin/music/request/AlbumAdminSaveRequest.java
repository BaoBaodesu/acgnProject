package com.acgn.controller.admin.music.request;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class AlbumAdminSaveRequest {

    private String title;

    private Long primaryArtistId;

    private String coverUrl;

    private String description;

    private LocalDate releaseDate;

    private String region;

    private String label;

    private Integer status;

    private List<Long> tagIds;
}
