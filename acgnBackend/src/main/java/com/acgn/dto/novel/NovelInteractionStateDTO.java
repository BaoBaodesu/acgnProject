package com.acgn.dto.novel;

import java.util.List;
import lombok.Data;

@Data
public class NovelInteractionStateDTO {
    private boolean liked;
    private boolean disliked;
    private boolean favorited;
    private boolean subscribed;
    private Integer lastReadChapterIndex;
    private Integer lastReadPercent;
    private List<Long> favoriteChapterIds;
}
