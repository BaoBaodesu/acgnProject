package com.acgn.vo.game.news;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class GameNewsAdminListItemVO {

    private Long id;
    private String title;
    private String coverUrl;
    private Integer status;
    private Long gameId;
    private String gameTitle;
    private String summary;
    private LocalDateTime publishTime;
    private LocalDateTime updateTime;
}
