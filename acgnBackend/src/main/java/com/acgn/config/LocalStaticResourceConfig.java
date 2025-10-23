// config/LocalStaticResourceConfig.java
package com.acgn.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
@RequiredArgsConstructor
public class LocalStaticResourceConfig implements WebMvcConfigurer {

    @Value("${file.upload.video-path}")
    private String videoPath;
    @Value("${file.upload.cover-path}")
    private String coverPath;
    @Value("${file.upload.avatar-path}")
    private String avatarPath;

    @Value("${file.upload.video-access-path:/videos/**}")
    private String videoAccess;
    @Value("${file.upload.cover-access-path:/covers/**}")
    private String coverAccess;
    @Value("${file.upload.access-path:/avatars/**}")
    private String avatarAccess;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 将相对路径转为绝对 file: 协议路径
        String v = "file:" + Paths.get(videoPath).toAbsolutePath().normalize() + "/";
        String c = "file:" + Paths.get(coverPath).toAbsolutePath().normalize() + "/";
        String a = "file:" + Paths.get(avatarPath).toAbsolutePath().normalize() + "/";

        if (StringUtils.hasText(videoAccess)) {
            registry.addResourceHandler(videoAccess).addResourceLocations(v);
        }
        if (StringUtils.hasText(coverAccess)) {
            registry.addResourceHandler(coverAccess).addResourceLocations(c);
        }
        if (StringUtils.hasText(avatarAccess)) {
            registry.addResourceHandler(avatarAccess).addResourceLocations(a);
        }
    }
}
