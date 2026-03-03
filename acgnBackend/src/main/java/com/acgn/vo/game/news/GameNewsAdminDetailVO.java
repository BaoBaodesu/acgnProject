package com.acgn.vo.game.news;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class GameNewsAdminDetailVO {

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
    private LocalDateTime publishTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
