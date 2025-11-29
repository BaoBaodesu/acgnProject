package com.acgn.service.storage.comic;

import com.acgn.service.storage.dto.ComicPageInfo;

import java.util.List;

public class ArchiveExtractionResult {
    private final List<ComicPageInfo> pages;
    private final long totalBytes;

    public ArchiveExtractionResult(List<ComicPageInfo> pages, long totalBytes) {
        this.pages = pages;
        this.totalBytes = totalBytes;
    }

    public List<ComicPageInfo> pages() {
        return pages;
    }

    public long totalBytes() {
        return totalBytes;
    }
}
