package com.acgn.service.novel;

import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import org.springframework.web.multipart.MultipartFile;

public interface NovelImportService {

    NovelImportResult importFromFile(MultipartFile file, NovelImportOptions options);

    NovelImportResult importEpubVolume(Long novelId, Long volumeId, MultipartFile epubFile);
}
