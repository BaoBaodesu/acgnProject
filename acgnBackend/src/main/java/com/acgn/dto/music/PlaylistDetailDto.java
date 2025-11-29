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
public class PlaylistDetailDto {

    private Long id;

    private String title;

    private String coverUrl;

    private String description;

    private List<String> tags;

    private Integer trackCount;

    private Integer totalDurationSeconds;

    private List<TrackDto> tracks;

    private Boolean isPublic;

    private String ownerName;

    private String typeText;
}
