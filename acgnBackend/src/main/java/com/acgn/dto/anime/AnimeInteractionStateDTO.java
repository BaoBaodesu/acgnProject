package com.acgn.dto.anime;

import java.util.List;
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
    private List<Long> favoriteEpisodeIds;

    /** 最后观看的集数（根据进度上报 epNo 推断） */
    private int watchedEpNo;
    private Long watchedEpisodeId;
    private Long progressSeconds;
}
