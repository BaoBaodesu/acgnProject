package com.acgn.service.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComicPageInfo {
    private int pageNumber;
    private String fileName;
    private String url;
    private long sizeBytes;
    private Integer width;
    private Integer height;
}