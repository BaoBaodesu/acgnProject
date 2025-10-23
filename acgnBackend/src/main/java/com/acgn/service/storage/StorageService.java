package com.acgn.service.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@Service
public class StorageService {

    @Value("${file.upload.cover-path}")
    private String coverPath;

    @Value("${file.upload.cover-access-path}")
    private String coverAccessPath;

    @Value("${file.upload.video-path}")
    private String videoPath;

    @Value("${file.upload.video-access-path}")
    private String videoAccessPath;

    private static final SimpleDateFormat TS_FORMAT = new SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA);

    public String saveCover(MultipartFile file, String category, Long contentId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IOException("文件为空");
        }
        List<String> segments = new ArrayList<>();
        if (StringUtils.hasText(category)) {
            segments.add(category.trim());
        }
        if (contentId != null) {
            segments.add(String.valueOf(contentId));
        }
        Path dir = resolveAndCreate(coverPath, segments);
        String fileName = buildTimestampedName(file, fileNameHint);
        Path target = resolveUnique(dir, fileName);
        file.transferTo(target.toFile());
        String relative = buildRelativePath(segments, target.getFileName().toString());
        return buildAccessUrl(coverAccessPath, relative);
    }

    public String saveVideo(MultipartFile file, Long animeId, String animeTitle, Integer episodeNo, String quality) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IOException("文件为空");
        }
        if (animeId == null || episodeNo == null) {
            throw new IllegalArgumentException("缺少番剧或集数信息");
        }
        List<String> segments = new ArrayList<>();
        segments.add(String.valueOf(animeId));
        Path dir = resolveAndCreate(videoPath, segments);

        String sanitizedTitle = sanitizeFileName(animeTitle);
        if (!StringUtils.hasText(sanitizedTitle)) {
            sanitizedTitle = "anime-" + animeId;
        }
        StringBuilder baseName = new StringBuilder()
                .append(sanitizedTitle)
                .append("-第")
                .append(episodeNo)
                .append("集");
        if (StringUtils.hasText(quality)) {
            baseName.append("-").append(sanitizeFileName(quality));
        }

        String extension = getExtension(file.getOriginalFilename());
        if (!StringUtils.hasText(extension)) {
            extension = ".mp4";
        }

        String fileName = baseName + extension;
        Path target = dir.resolve(fileName).normalize();
        if (Files.exists(target)) {
            fileName = baseName + "-" + System.currentTimeMillis() + extension;
            target = dir.resolve(fileName).normalize();
        }
        file.transferTo(target.toFile());
        String relative = buildRelativePath(segments, target.getFileName().toString());
        return buildAccessUrl(videoAccessPath, relative);
    }

    private Path resolveAndCreate(String basePath, List<String> segments) throws IOException {
        Path path = resolveBase(basePath);
        for (String segment : segments) {
            path = path.resolve(segment);
        }
        Files.createDirectories(path);
        return path;
    }

    private Path resolveBase(String basePath) {
        return Paths.get(System.getProperty("user.dir")).resolve(basePath).normalize();
    }

    private Path resolveUnique(Path dir, String fileName) {
        Path target = dir.resolve(fileName).normalize();
        if (Files.exists(target)) {
            String name = fileName;
            String extension = "";
            int dot = fileName.lastIndexOf('.');
            if (dot > 0) {
                name = fileName.substring(0, dot);
                extension = fileName.substring(dot);
            }
            String newName = name + "-" + System.currentTimeMillis() + extension;
            target = dir.resolve(newName).normalize();
        }
        return target;
    }

    private String buildTimestampedName(MultipartFile file, String fileNameHint) {
        String extension = getExtension(file.getOriginalFilename());
        if (!StringUtils.hasText(extension)) {
            extension = ".png";
        }
        String base = sanitizeFileName(fileNameHint);
        if (!StringUtils.hasText(base)) {
            base = sanitizeFileName(removeExtension(file.getOriginalFilename()));
        }
        if (!StringUtils.hasText(base)) {
            base = "cover";
        }
        return base + "-" + TS_FORMAT.format(new Date()) + extension;
    }

    private String buildRelativePath(List<String> segments, String fileName) {
        StringBuilder sb = new StringBuilder();
        if (segments != null) {
            for (String seg : segments) {
                if (!StringUtils.hasText(seg)) continue;
                sb.append(seg).append('/');
            }
        }
        sb.append(fileName);
        return sb.toString();
    }

    private String buildAccessUrl(String pattern, String relativePath) {
        String normalizedPattern = pattern == null ? "" : pattern.replace("**", "");
        if (!normalizedPattern.endsWith("/")) {
            normalizedPattern += "/";
        }
        String normalizedRelative = relativePath.replace("\\", "/");
        if (normalizedRelative.startsWith("/")) {
            normalizedRelative = normalizedRelative.substring(1);
        }
        return normalizedPattern + normalizedRelative;
    }

    private String sanitizeFileName(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String normalized = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        String cleaned = normalized.replaceAll("[\\\\/:*?\"<>|]", "");
        cleaned = cleaned.replaceAll("\\s+", "");
        return cleaned;
    }

    private String getExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private String removeExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return filename;
        }
        return filename.substring(0, dot);
    }
}
