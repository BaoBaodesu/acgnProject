package com.acgn.dto;

import java.time.LocalDateTime;
import java.util.Map;
import lombok.Data;

@Data
public class HomePageConfigDTO {

    private Long id;

    private Integer version;

    private Integer status;

    private Map<String, Object> payload;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
