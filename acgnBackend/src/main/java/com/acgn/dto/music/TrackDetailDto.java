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
public class TrackDetailDto {

    private Long contentId;
    private String title;
    private String coverUrl;
    private String primaryArtistName;
    private Long albumId;
    private String albumTitle;
    private Integer durationSeconds;
    private Long playCount;
    private List<MusicSourceDto> sources;
}
