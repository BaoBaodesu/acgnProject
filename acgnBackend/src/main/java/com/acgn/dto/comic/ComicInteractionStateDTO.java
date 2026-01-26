package com.acgn.dto.comic;

import java.util.List;
import lombok.Data;

@Data
public class ComicInteractionStateDTO {
    private boolean liked;
    private boolean disliked;
    private boolean favorited;
    private boolean followed;
    private Integer lastReadChapterIndex;
    private List<Long> favoriteChapterIds;
}
