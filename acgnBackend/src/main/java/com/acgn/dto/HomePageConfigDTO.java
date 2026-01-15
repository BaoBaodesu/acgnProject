package com.acgn.dto;

import java.time.LocalDateTime;
import java.util.Map;
import lombok.Data;

@Data
public class HomePageConfigDTO {

    private Long id;

    private Long version;

    private String status;

    private Map<String, Object> payload;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
