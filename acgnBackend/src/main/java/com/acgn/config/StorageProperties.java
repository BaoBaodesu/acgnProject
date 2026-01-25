package com.acgn.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "acgn.storage")
public class StorageProperties {
    /**
     * storage type (e.g. local)
     */
    private String type;

    /**
     * Local filesystem root directory
     */
    private String localRoot;

    /**
     * Public URL prefix for static resources
     */
    private String publicPrefix;
}
