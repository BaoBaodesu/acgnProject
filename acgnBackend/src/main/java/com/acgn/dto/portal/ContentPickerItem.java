package com.acgn.dto.portal;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ContentPickerItem {

    private Long id;

    private Integer contentType;

    private String title;

    private String coverUrl;

    private LocalDateTime updateTime;

    private Long viewCount;

    private Long collectCount;

    private Long likeCount;

    private String statsText;
}
