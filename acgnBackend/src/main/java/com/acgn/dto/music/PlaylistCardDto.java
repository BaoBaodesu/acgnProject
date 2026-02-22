package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaylistCardDto {

    private Long id;

    private String title;

    private String coverUrl;

    private String description;

    private Integer type;

    private Integer trackCount;

    private Long viewCount;

    private String tagText;

    private Boolean isPublic;

    private String ownerName;

    private String shortName;
}
