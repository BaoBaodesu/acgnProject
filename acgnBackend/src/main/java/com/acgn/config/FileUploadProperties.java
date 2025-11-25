// src/main/java/com/acgn/config/FileUploadProperties.java
package com.acgn.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadProperties {
    /** file:FileData/images/assets/ */
    private String avatarPath;
    /** /avatars/** */
    private String accessPath;

    /** file:FileData/images/covers/ */
    private String coverPath;
    /** /covers/** */
    private String coverAccessPath;

    /** file:FileData/videos/ */
    private String videoPath;
    /** /videos/** */
    private String videoAccessPath;

    /** file:FileData/comics/ */
    private String comicPath;
    /** /comics/** */
    private String comicAccessPath;

    /** file:FileData/novel/raw/ */
    private String novelRawPath;

    /** ffmpeg 可执行文件路径 */
    private String ffmpegPath;

    /** ffprobe 可执行文件路径 */
    private String ffprobePath;

    /** 视频转码线程池大小 */
    private Integer transcodeThreadPoolSize;

    /** 漫画解压线程池大小 */
    private Integer comicThreadPoolSize;
}
