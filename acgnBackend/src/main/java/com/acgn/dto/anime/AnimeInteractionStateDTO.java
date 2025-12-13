package com.acgn.dto.anime;

import lombok.Data;

@Data
public class AnimeInteractionStateDTO {
    private boolean liked;
    private boolean disliked;
    private boolean favorited;
    private boolean followed;
    private int watchedEpNo;
    private Long progressPosition;
}
