package com.acgn.dto.game;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class GameAdminVO {

    private Long id;
    private String title;
    private String coverUrl;
    private Integer status;

    private String developer;
    private String publisher;
    private String releaseDate;

    private List<String> platformNames;
    private List<String> tagNames;

    private Long viewCount;
    private Long collectCount;
    private Long commentCount;

    private LocalDateTime uploadTime;
    private LocalDateTime updateTime;
}
