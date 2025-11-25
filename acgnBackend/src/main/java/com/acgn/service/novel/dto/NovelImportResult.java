package com.acgn.service.novel.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NovelImportResult {
    private Long novelId;
    private int totalParsed;
    private int inserted;
    private int replaced;
    private int cleared;
    private String rawPath;
}
