package com.acgn.service.game;

import com.acgn.dto.game.news.GameNewsImportResult;
import org.springframework.web.multipart.MultipartFile;

public interface GameNewsImportService {

    /**
     * 解析上传的新闻正文文件（txt/docx），返回标准化文本与 HTML。
     */
    GameNewsImportResult importFromFile(MultipartFile file);
}

