package com.acgn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${file.upload.avatar-path}")
    private String avatarPath;

    @Value("${file.upload.access-path}")
    private String accessPath;

    @Value("${file.upload.cover-path}")
    private String coverPath;

    @Value("${file.upload.cover-access-path}")
    private String coverAccessPath;

    @Value("${file.upload.video-path}")
    private String videoPath;

    @Value("${file.upload.video-access-path}")
    private String videoAccessPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registerStaticResource(registry, accessPath, avatarPath);
        registerStaticResource(registry, coverAccessPath, coverPath);
        registerStaticResource(registry, videoAccessPath, videoPath);
    }

    private void registerStaticResource(ResourceHandlerRegistry registry, String accessPattern, String relativePath) {
        if (accessPattern == null || relativePath == null) {
            return;
        }
        String trimmedPattern = accessPattern.trim();
        String trimmedPath = relativePath.trim();
        if (trimmedPattern.isEmpty() || trimmedPath.isEmpty()) {
            return;
        }
        String absolutePath = Paths.get(System.getProperty("user.dir"), trimmedPath).toAbsolutePath().toString();
        registry.addResourceHandler(trimmedPattern)
                .addResourceLocations("file:" + absolutePath + "/");
    }
}
