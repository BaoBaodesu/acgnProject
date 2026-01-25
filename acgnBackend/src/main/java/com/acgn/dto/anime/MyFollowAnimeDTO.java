package com.acgn.dto.anime;

import lombok.Data;

import java.util.Date;

@Data
public class MyFollowAnimeDTO {
    private long contentId;
    private long animeId;
    private String title;
    private String coverUrl;
    private int latestEpNo;
    private int watchedEpNo;
    private Long watchedEpisodeId;
    private boolean hasUpdate;
    private Date lastUpdateTime;
}
