package com.acgn.dto.anime;

import lombok.Data;

@Data
public class AnimeInteractionStateDTO {

    private boolean liked;
    private boolean disliked;
    private boolean favorited;
    private boolean followed;
    private long likeCount;
    private long dislikeCount;
    private long favoriteCount;
    private long commentCount;

    /** 最后观看的集数（根据进度上报 epNo 推断） */
    private int watchedEpNo;
    private Long watchedEpisodeId;
    private Long progressSeconds;
}
