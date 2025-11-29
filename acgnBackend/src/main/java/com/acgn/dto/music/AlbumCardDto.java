package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlbumCardDto {

    private Long id;

    private String title;

    private String coverUrl;

    private String artistName;

    private Integer trackCount;

    private Integer totalDurationSeconds;

    private String region;

    private String releaseDate;
}
