package com.acgn.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class HomePageContentSummary {

    private Long id;

    private Integer contentType;

    private String title;

    private String coverUrl;

    private Long albumId;

    private Integer status;

    private LocalDateTime updateTime;
}
