package com.acgn.dto.comic;

import lombok.Data;

@Data
public class ComicInteractionStateDTO {
    private boolean liked;
    private boolean disliked;
    private boolean favorited;
    private boolean followed;
    private Integer lastReadChapterIndex;
}
