package com.acgn.dto.search;

import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class ContentCardVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String title;

    private Integer contentType;

    private String coverUrl;

    private Long viewCount;

    private LocalDateTime createTime;

    private Double score;

    private String matchMode;
}
