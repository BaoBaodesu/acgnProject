package com.acgn.dto.comic;

import lombok.Data;

import java.util.Date;

@Data
public class MyFollowComicDTO {
    private long contentId;
    private long comicId;
    private String title;
    private String coverUrl;
    private int latestChapterIndex;
    private int lastReadChapterIndex;
    private boolean hasUpdate;
    private Date lastUpdateTime;
}
