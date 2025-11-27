package com.acgn.dto.history;

import lombok.Data;

import java.util.Map;

@Data
public class HistoryRecordTestRequest {
    private Long contentId;
    private Integer contentType;
    private Long progressValue;
    private Map<String, Object> extra;
}
