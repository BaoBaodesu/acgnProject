package com.acgn.dto.music;

import lombok.Data;

@Data
public class LibraryCollectRequestDto {
    private Integer targetType;
    private Long targetId;
    private Boolean collect;
}
