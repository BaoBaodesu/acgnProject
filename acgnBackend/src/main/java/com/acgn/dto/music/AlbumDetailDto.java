package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlbumDetailDto {

    private Long id;

    private Long contentId;

    private Long albumId;

    private String title;

    private String coverUrl;

    private Integer status;

    private String artistName;

    private Long primaryArtistId;

    private String description;

    private String releaseDate;

    private Integer trackCount;

    private Integer totalDurationSeconds;

    private List<TrackDto> tracks;
}
