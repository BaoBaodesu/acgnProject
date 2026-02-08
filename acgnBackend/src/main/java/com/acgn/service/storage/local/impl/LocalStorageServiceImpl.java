package com.acgn.service.storage.local.impl;

import com.acgn.config.StorageProperties;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class LocalStorageServiceImpl implements LocalStorageService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final StorageProperties storageProperties;

    public LocalStorageServiceImpl(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    @Override
    public String save(MultipartFile file, String bizDir, String filename) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        String safeName = StorageFileUtils.sanitizeForFileName(filename, "file");
        String dateSegment = LocalDate.now().format(DATE_FORMATTER);
        String relativePath = buildRelativePath(bizDir, dateSegment, safeName);
        Path target = resolvePath(relativePath);
        Files.createDirectories(target.getParent());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return relativePath;
    }

    @Override
    public String saveWithoutDate(MultipartFile file, String bizDir, String filename) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        String safeName = StorageFileUtils.sanitizeForFileName(filename, "file");
        String relativePath = buildRelativePath(bizDir, null, safeName);
        Path target = resolvePath(relativePath);
        Files.createDirectories(target.getParent());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return relativePath;
    }

    @Override
    public InputStream open(String relativePath) throws IOException {
        Path target = resolvePath(relativePath);
        return Files.newInputStream(target);
    }

    @Override
    public void delete(String relativePath) throws IOException {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        Path target = resolvePath(relativePath);
        Files.deleteIfExists(target);
    }

    @Override
    public String replace(MultipartFile file, String oldRelativePath, String bizDir, String filename) throws IOException {
        String newPath = save(file, bizDir, filename);
        if (StringUtils.hasText(oldRelativePath)) {
            try {
                delete(oldRelativePath);
            } catch (IOException ignored) {
            }
        }
        return newPath;
    }

    private Path resolvePath(String relativePath) {
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        String rel = StringUtils.hasText(relativePath) ? relativePath.trim() : "";
        if (rel.startsWith("/")) {
            rel = rel.substring(1);
        }
        Path target = base.resolve(rel).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径");
        }
        return target;
    }

    private String buildRelativePath(String bizDir, String dateSegment, String filename) {
        String dir = StringUtils.hasText(bizDir) ? bizDir.trim() : "";
        if (dir.startsWith("/")) {
            dir = dir.substring(1);
        }
        if (dir.endsWith("/")) {
            dir = dir.substring(0, dir.length() - 1);
        }
        StringBuilder sb = new StringBuilder();
        sb.append('/').append(dir);
        if (StringUtils.hasText(dateSegment)) {
            sb.append('/').append(dateSegment);
        }
        sb.append('/').append(filename);
        return sb.toString().replaceAll("/{2,}", "/");
    }
}
