package com.acgn.dto.music;

import lombok.Data;

@Data
public class MusicSearchQuery {
    private String keyword;
    private Integer pageNo;
    private Integer pageSize;
}
