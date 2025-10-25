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
}
