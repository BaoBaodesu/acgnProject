package com.acgn.controller.admin.music.request;

import lombok.Data;

import java.util.List;

@Data
public class PlaylistAdminSaveRequest {

    private String title;

    private String coverUrl;

    private String description;

    private Integer status;

    private Boolean isPublic;

    private List<Long> tagIds;
}
