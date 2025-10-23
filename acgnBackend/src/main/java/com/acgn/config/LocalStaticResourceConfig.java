// config/LocalStaticResourceConfig.java
package com.acgn.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Path;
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

    // 你的“本地伪服务器”根目录，用于回退到 E 盘
    private static final String FALLBACK_ROOT = "E:/springBootProject/acgnProject/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用带回退与日志的注册方法；不要再手动拼 v/c/a
        register(registry, videoAccess, videoPath, "VIDEO");
        register(registry, coverAccess, coverPath, "COVER");
        register(registry, avatarAccess, avatarPath, "AVATAR");
    }

    /**
     * 注册单个静态资源目录映射（支持相对路径→绝对路径，并对不存在路径回退到 E 盘根）
     */
    private void register(ResourceHandlerRegistry registry, String accessPattern, String rawPath, String tag) {
        if (!StringUtils.hasText(accessPattern) || !StringUtils.hasText(rawPath)) return;

        // 1) 先按应用启动目录解析绝对路径
        Path abs = Paths.get(rawPath).toAbsolutePath().normalize();
        File dir = abs.toFile();

        // 2) 若目录不存在，回退到 E:/springBootProject/acgnProject/ 下再拼接
        if (!dir.exists()) {
            Path fallback = Paths.get(FALLBACK_ROOT, rawPath).toAbsolutePath().normalize();
            if (fallback.toFile().exists()) {
                abs = fallback;
                dir = abs.toFile();
            }
        }

        // 3) 仍不存在也注册，同时打印警告方便排查
        if (!dir.exists()) {
            System.err.println("[StaticResourceConfig][" + tag + "] 目录不存在：" + abs);
        }

        // 4) 规范化为 file: URL，保证末尾 /
        String location = "file:" + abs.toString().replace("\\", "/");
        if (!location.endsWith("/")) location += "/";

        registry.addResourceHandler(accessPattern).addResourceLocations(location);

        // 5) 打印最终映射信息
        System.out.println("[StaticResourceConfig][" + tag + "] " + accessPattern + " -> " + location);
    }
}
