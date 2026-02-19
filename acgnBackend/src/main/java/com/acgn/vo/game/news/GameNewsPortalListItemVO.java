package com.acgn.vo.game.news;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class GameNewsPortalListItemVO {

    private Long id;
    private String title;
    private String coverUrl;
    private String summary;
    private LocalDateTime publishTime;
}
