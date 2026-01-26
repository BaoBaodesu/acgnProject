package com.acgn.dto.anime;

import java.util.Date;
import lombok.Data;

@Data
public class MyFavoriteAnimeDTO {
    private long contentId;
    private String title;
    private String coverUrl;
    private Long episodeId;
    private Integer episodeNo;
    private String episodeTitle;
    private Date favoriteTime;
}
