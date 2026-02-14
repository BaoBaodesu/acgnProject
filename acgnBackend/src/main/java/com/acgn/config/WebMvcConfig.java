package com.acgn.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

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

    @Value("${file.upload.anime-path:FileData/anime/}")
    private String animePath;
    @Value("${file.upload.anime-access-path:/anime/**}")
    private String animeAccessPath;

    @Value("${file.upload.comic-path}")
    private String comicPath;
    @Value("${file.upload.comic-access-path}")
    private String comicAccessPath;

    @Value("${file.upload.audio-path}")
    private String audioPath;
    @Value("${file.upload.audio-access-path}")
    private String audioAccessPath;

    private final ObjectMapper objectMapper;
    private final StorageProperties storageProperties;

    public WebMvcConfig(ObjectMapper objectMapper, StorageProperties storageProperties) {
        this.objectMapper = objectMapper;
        this.storageProperties = storageProperties;
    }

    @PostConstruct
    public void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(JsonGenerator.Feature.ESCAPE_NON_ASCII, false);
        System.out.println("JavaTimeModule 已启用，支持 LocalDate / LocalDateTime 序列化");
        System.out.println("Jackson UTF-8 编码配置已启用");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registerStaticResource(registry, animeAccessPath, animePath);
        registerStaticResource(registry, videoAccessPath, videoPath, storageProperties.getLocalRoot() + "/video");
        registerStaticResource(registry, comicAccessPath, comicPath, storageProperties.getLocalRoot() + "/comic");

        registerStaticResource(
                registry,
                coverAccessPath,
                coverPath,
                "FileData/images/covers/",
                storageProperties.getLocalRoot() + "/cocers"
        );

        registerStaticResource(registry, accessPath, avatarPath);
        registerStaticResource(registry, audioAccessPath, audioPath);

        registerStaticResource(registry, "/animes/**", animePath);
        registerStaticResource(registry, "/videos/**", storageProperties.getLocalRoot() + "/video", videoPath);
        registerStaticResource(registry, "/comics/**", storageProperties.getLocalRoot() + "/comic", comicPath);
        registerStaticResource(registry, "/musics/**", audioPath);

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

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
    }

    private void registerStaticResource(
            ResourceHandlerRegistry registry,
            String accessPattern,
            String... basePaths
    ) {
        System.out.println("开始配置静态资源映射: " + accessPattern);

        if (accessPattern == null || basePaths == null || basePaths.length == 0) {
            return;
        }
        String pattern = accessPattern.trim();
        if (pattern.isEmpty()) {
            return;
        }

        ResourceHandlerRegistration registration = registry.addResourceHandler(pattern);
        System.out.println("当前工作目录: " + Paths.get("").toAbsolutePath());

        for (String basePath : basePaths) {
            if (basePath == null) {
                continue;
            }
            String pathStr = basePath.trim();
            if (pathStr.isEmpty()) {
                continue;
            }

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
            System.out.println("解析后绝对路径: " + abs);
            System.out.println("路径是否存在: " + Files.exists(abs));
            System.out.println("最终资源位置: " + location);
            registration.addResourceLocations(location);
        }

        System.out.println("静态资源映射完成");
    }
}
