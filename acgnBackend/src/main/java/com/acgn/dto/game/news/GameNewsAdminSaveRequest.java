package com.acgn.dto.game.news;

import lombok.Data;

@Data
public class GameNewsAdminSaveRequest {

    private Long id;
    private Long gameId;
    private String title;
    private String coverUrl;
    private Integer status;
    private String summary;
    private String contentText;
    private String contentHtml;
    private String sourceName;
    private String sourceUrl;
    private String author;
}
