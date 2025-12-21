package com.acgn.dto.search;

import java.time.LocalDateTime;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class ContentCardVO {

    private Long id;

    private String title;

    private Integer contentType;

    private String coverUrl;

    private Long viewCount;

    private LocalDateTime createTime;

    private Double score;
}
