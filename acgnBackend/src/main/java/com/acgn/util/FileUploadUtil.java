package com.acgn.util;

import com.acgn.config.StorageProperties;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class FileUploadUtil {

    @Value("${file.upload.base-path:/FileData}")
    private String basePath;

    @Value("${file.upload.url-prefix:/media}")
    private String urlPrefix;

    private final StorageProperties storageProperties;

    public String uploadImage(MultipartFile file, String category) throws IOException {
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String relativePath = "images" + File.separator + category + File.separator + dateDir;
        Path uploadDir = Paths.get(resolveBasePath(), relativePath);

        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
        String filename = UUID.randomUUID().toString().replace("-", "") + extension;

        Path filePath = uploadDir.resolve(filename);
        file.transferTo(filePath.toFile());

        String prefix = normalizePrefix(resolveUrlPrefix());
        return prefix + "/" + relativePath.replace(File.separator, "/") + "/" + filename;
    }

    public boolean deleteFile(String url) {
        if (!StringUtils.hasText(url)) {
            return false;
        }
        String prefix = resolveUrlPrefix();
        String path = extractUrlPath(url);
        if (!StringUtils.hasText(prefix) || !StringUtils.hasText(path) || !path.startsWith(prefix)) {
            return false;
        }
        try {
            String relativePath = path.substring(prefix.length());
            if (relativePath.startsWith("/")) {
                relativePath = relativePath.substring(1);
            }
            Path filePath = Paths.get(resolveBasePath(), relativePath);
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean isManagedUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return false;
        }
        String prefix = resolveUrlPrefix();
        if (!StringUtils.hasText(prefix)) {
            return false;
        }
        String path = extractUrlPath(url);
        return StringUtils.hasText(path) && path.startsWith(prefix);
    }

    private String resolveBasePath() {
        String localRoot = storageProperties == null ? null : storageProperties.getLocalRoot();
        return StringUtils.hasText(localRoot) ? localRoot : basePath;
    }

    private String resolveUrlPrefix() {
        String publicPrefix = storageProperties == null ? null : storageProperties.getPublicPrefix();
        return StringUtils.hasText(publicPrefix) ? publicPrefix : urlPrefix;
    }

    private String normalizePrefix(String prefix) {
        if (!StringUtils.hasText(prefix)) {
            return "";
        }
        return prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
    }

    private String extractUrlPath(String url) {
        if (!StringUtils.hasText(url)) {
            return "";
        }
        String trimmed = url.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            try {
                URI uri = URI.create(trimmed);
                return uri.getPath();
            } catch (IllegalArgumentException ex) {
                return "";
            }
        }
        return trimmed;
    }
}
