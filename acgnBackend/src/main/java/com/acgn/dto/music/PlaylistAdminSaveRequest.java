package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class PlaylistAdminSaveRequest {
    private String title;
    private String coverUrl;
    private String description;
    private List<String> tags;
    private Integer status;
    private Integer type;
    private Boolean isPublic;
    private Boolean isFeatured;
}
