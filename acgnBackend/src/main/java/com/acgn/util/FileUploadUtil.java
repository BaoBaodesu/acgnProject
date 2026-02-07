package com.acgn.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class FileUploadUtil {

    @Value("${file.upload.base-path:/FileData}")
    private String basePath;

    @Value("${file.upload.url-prefix:/media}")
    private String urlPrefix;

    public String uploadImage(MultipartFile file, String category) throws IOException {
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String relativePath = "images" + File.separator + category + File.separator + dateDir;
        Path uploadDir = Paths.get(basePath, relativePath);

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

        return urlPrefix + "/" + relativePath.replace(File.separator, "/") + "/" + filename;
    }

    public boolean deleteFile(String url) {
        try {
            String filePath = url.replace(urlPrefix, basePath).replace("/", File.separator);
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }
}
