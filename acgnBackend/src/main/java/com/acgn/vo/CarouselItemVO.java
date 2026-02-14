package com.acgn.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class CarouselItemVO {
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

    private Integer clickCount;
    private Integer exposureCount;
    private String ctr;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private String displayImageUrl;
    private String resolvedLink;
    private String contentTitle;
    private String contentCoverUrl;
    private String episodeTitle;
    private String chapterTitle;
    private Long albumId;
    private String statusText;
    private Boolean isActive;
}
