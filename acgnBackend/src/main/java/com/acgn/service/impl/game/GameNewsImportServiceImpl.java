package com.acgn.service.impl.game;

import com.acgn.dto.game.news.GameNewsImportResult;
import com.acgn.service.game.GameNewsImportService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GameNewsImportServiceImpl implements GameNewsImportService {

    @Override
    public GameNewsImportResult importFromFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        String ext = getExt(file.getOriginalFilename());
        if ("txt".equals(ext) || "".equals(ext)) {
            return parseTxt(file);
        }
        if ("docx".equals(ext)) {
            throw new IllegalArgumentException("当前环境暂未启用 Word(docx) 解析，请先将文件导出为 .txt 再导入");
        }
        throw new IllegalArgumentException("仅支持 .txt 文本文件导入");
    }

    private GameNewsImportResult parseTxt(MultipartFile file) {
        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取文本文件失败", e);
        }
        String normalized = text == null ? "" : text.replace("\r\n", "\n");
        String[] paragraphs = normalized.split("\\n\\s*\\n");
        String html = java.util.Arrays.stream(paragraphs)
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(p -> "<p>" + escapeHtml(p) + "</p>")
                .collect(Collectors.joining("\n"));
        GameNewsImportResult result = new GameNewsImportResult();
        result.setContentText(normalized.trim());
        result.setContentHtml(html);
        return result;
    }

    private String getExt(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        String result = text;
        result = result.replace("&", "&amp;");
        result = result.replace("<", "&lt;");
        result = result.replace(">", "&gt;");
        result = result.replace("\"", "&quot;");
        result = result.replace("'", "&#39;");
        return result;
    }
}

