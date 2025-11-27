package com.acgn.dto.history;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoryRecordDTO {

    private Long historyId;
    private Long contentId;
    private Integer contentType;

    private String title;
    private String coverUrl;
    private LocalDateTime lastViewedAt;

    private Long progressValue;

    private String media;

    private Long episodeId;
    private Integer episodeNo;
    private String episodeTitle;

    private Long chapterId;
    private Integer chapterIndex;
    private String chapterTitle;

    private Integer pageNo;
    private Integer totalPages;
}
