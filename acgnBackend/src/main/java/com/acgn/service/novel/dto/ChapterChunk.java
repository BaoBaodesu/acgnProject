package com.acgn.service.novel.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChapterChunk {
    private Integer index;
    private String title;
    private String text;
    private long wordCount;
}
