package com.acgn.dto.history;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoryRecordRaw {
    private Long id;
    private Long contentId;
    private Integer contentType;
    private Long progressValue;
    private String extra;
    private LocalDateTime createdAt;

    private String title;
    private String coverUrl;
}
