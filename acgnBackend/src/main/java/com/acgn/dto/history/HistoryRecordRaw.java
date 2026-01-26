package com.acgn.dto.history;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoryRecordRaw {
    private Long contentId;
    private Integer contentType;

    private Integer unitType;
    private Long unitId;

    private LocalDateTime viewAt;
    private Integer progress;

    private String extra;

    private String title;
    private String coverUrl;
}
