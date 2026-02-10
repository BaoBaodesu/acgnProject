package com.acgn.service.novel.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NovelImportResult {
    private Long novelId;
    private int insertedCount;
    private int replacedCount;
    private int clearedCount;
    private int errorCount;
    private String message;
}
