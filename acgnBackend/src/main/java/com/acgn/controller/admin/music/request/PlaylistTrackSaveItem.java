package com.acgn.controller.admin.music.request;

import lombok.Data;

@Data
public class PlaylistTrackSaveItem {

    private Long contentId;

    private Integer sortOrder;
}
