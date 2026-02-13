// src/main/java/com/acgn/config/WebMvcConfig.java
package com.acgn.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.PostConstruct;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${file.upload.avatar-path}")
    private String avatarPath;           // e.g. FileData/images/assets/
    @Value("${file.upload.access-path}")
    private String accessPath;           // e.g. /avatars/**

    @Value("${file.upload.cover-path}")
    private String coverPath;            // e.g. FileData/images/cover/
    @Value("${file.upload.cover-access-path}")
    private String coverAccessPath;      // e.g. /cover/**

    @Value("${file.upload.video-path}")
    private String videoPath;            // e.g. FileData/video/
    @Value("${file.upload.video-access-path}")
    private String videoAccessPath;      // e.g. /video/**

    @Value("${file.upload.anime-path:FileData/anime/}")
    private String animePath;            // e.g. FileData/anime/
    @Value("${file.upload.anime-access-path:/anime/**}")
    private String animeAccessPath;      // e.g. /anime/**

    @Value("${file.upload.comic-path}")
    private String comicPath;            // e.g. FileData/comic/
    @Value("${file.upload.comic-access-path}")
    private String comicAccessPath;      // e.g. /comic/**

    @Value("${file.upload.audio-path}")
    private String audioPath;            // e.g. FileData/music/
    @Value("${file.upload.audio-access-path}")
    private String audioAccessPath;      // e.g. /music/**


    private final ObjectMapper objectMapper;
    private final StorageProperties storageProperties;

    public WebMvcConfig(ObjectMapper objectMapper, StorageProperties storageProperties) {
        this.objectMapper = objectMapper;
        this.storageProperties = storageProperties;
    }

    @PostConstruct
    public void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        // ESCAPE_NON_ASCII=false: output CJK chars directly, no unicode escaping
        objectMapper.configure(JsonGenerator.Feature.ESCAPE_NON_ASCII, false);
        System.out.println("JavaTimeModule 已注册，可解析 LocalDate / LocalDateTime");
        System.out.println("Jackson UTF-8 编码配置已启用");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用配置值进行注册（不再硬编码）
        // 标准目录（复数）
        registerStaticResource(registry, animeAccessPath, animePath);
        registerStaticResource(registry, videoAccessPath, videoPath, storageProperties.getLocalRoot() + "/video");
        registerStaticResource(registry, comicAccessPath, comicPath, storageProperties.getLocalRoot() + "/comic");

        // 封面：标准 cover + 兼容旧 covers + 兼容旧 images/covers + 兼容可能的拼写 cocers
        registerStaticResource(registry, coverAccessPath,
                coverPath,
                "FileData/images/covers/",
                storageProperties.getLocalRoot() + "/cocers");

        // 头像不改
        registerStaticResource(registry, accessPath, avatarPath);

        // 音乐：标准 /music/**
        registerStaticResource(registry, audioAccessPath, audioPath);

        // 旧URL别名（兼容历史复数路径）
        registerStaticResource(registry, "/animes/**", animePath);
        registerStaticResource(registry, "/videos/**", storageProperties.getLocalRoot() + "/video", videoPath);
        registerStaticResource(registry, "/comics/**", storageProperties.getLocalRoot() + "/comic", comicPath);
        registerStaticResource(registry, "/musics/**", audioPath);

        // 单数标准别名
        registerStaticResource(registry, "/video/**", storageProperties.getLocalRoot() + "/video", videoPath);
        registerStaticResource(registry, "/comic/**", storageProperties.getLocalRoot() + "/comic", comicPath);
        registerStaticResource(registry, "/music/**", audioPath);
        registerStaticResource(registry, "/covers/**", coverPath, "FileData/images/covers/");

        String publicPrefix = storageProperties.getPublicPrefix();
        if (publicPrefix != null && !publicPrefix.trim().isEmpty()) {
            String pattern = publicPrefix.endsWith("/**") ? publicPrefix : publicPrefix + "/**";
            registerStaticResource(registry, pattern, storageProperties.getLocalRoot());
        }
    }

    /**
     * 将形如 "/video/**" 的访问模式映射到本地目录（相对/绝对都可）
     * @param registry      Spring MVC 资源注册器
     * @param accessPattern 访问模式（支持以 /** 结尾）
     * @param basePath      本地基础目录（相对或绝对路径均可）
     */
    private void registerStaticResource(ResourceHandlerRegistry registry,
                                        String accessPattern,
                                        String... basePaths) {
        System.out.println("开始配置静态资源: " + accessPattern);

        if (accessPattern == null || basePaths == null || basePaths.length == 0) return;
        String pattern = accessPattern.trim();
        if (pattern.isEmpty()) return;

        ResourceHandlerRegistration registration = registry.addResourceHandler(pattern);

        // 添加详细的路径调试信息
        System.out.println("当前工作目录: " + Paths.get("").toAbsolutePath());

        for (String basePath : basePaths) {
            if (basePath == null) continue;
            String pathStr = basePath.trim();
            if (pathStr.isEmpty()) continue;

            Path abs = Paths.get(pathStr).toAbsolutePath().normalize();

            if (!Files.exists(abs)) {
                Path projectRoot = Paths.get("").toAbsolutePath().getParent();
                if (projectRoot != null) {
                    Path sibling = projectRoot.resolve(pathStr).normalize();
                    if (Files.exists(sibling)) {
                        abs = sibling;
                    }
                }
            }

            String location = "file:" + abs.toString().replace("\\", "/") + "/";
            System.out.println("解析后的绝对路径: " + abs);
            System.out.println("路径是否存在: " + Files.exists(abs));
            System.out.println("最终资源位置: " + location);
            registration.addResourceLocations(location);
        }

        System.out.println("静态资源映射完成");
    }
}
