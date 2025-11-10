package com.acgn.service.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComicArchiveResult {
    private UploadStatus status;
    private Long contentId;
    private Long chapterId;
    private int pageCount;
    private long totalSizeBytes;
    private String directory;
    private boolean overwritten;
    @Builder.Default
    private List<ComicPageInfo> pages = new ArrayList<>();
}