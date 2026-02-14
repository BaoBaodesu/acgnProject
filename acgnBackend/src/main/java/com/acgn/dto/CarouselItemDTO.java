package com.acgn.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class CarouselItemDTO {
    private Long id;
    private Long configId;

    private Integer imageType;
    private String customImageUrl;
    private Long contentId;
    private Integer contentType;
    private Long episodeId;
    private Long chapterId;

    private String title;
    private String subtitle;
    private String badgeText;
    private String badgeColor;

    private Integer linkType;
    private String linkTarget;

    private Integer sortOrder;
    private Integer enabled;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
