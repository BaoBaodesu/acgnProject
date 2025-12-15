package com.acgn.dto.novel;

import lombok.Data;

import java.util.Date;

@Data
public class MyFollowNovelDTO {
    private long contentId;
    private long novelId;
    private String title;
    private String coverUrl;
    private int latestChapterIndex;
    private int lastReadChapterIndex;
    private boolean hasUpdate;
    private Date lastUpdateTime;
}
