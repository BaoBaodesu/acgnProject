package com.acgn.vo.game.news;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class GameNewsPortalDetailVO {

    private Long id;
    private String title;
    private String coverUrl;
    private String summary;
    private String contentText;
    private String contentHtml;
    private String sourceName;
    private String sourceUrl;
    private String author;
    private LocalDateTime publishTime;
}
