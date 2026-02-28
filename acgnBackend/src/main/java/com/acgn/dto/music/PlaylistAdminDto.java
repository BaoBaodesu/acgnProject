package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class PlaylistAdminDto {
    private Long id;
    private String title;
    private String coverUrl;
    private String description;
    private Long ownerId;
    private String ownerName;
    private Integer type;
    private Integer trackCount;
    private List<Long> trackIds;
    private List<String> tags;
    private String tagText;
    private Integer status;
    private Boolean isPublic;
    private Boolean isFeatured;
}
