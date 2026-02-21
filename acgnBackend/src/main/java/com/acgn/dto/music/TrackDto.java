package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrackDto {

    private Long contentId;
    private String title;
    private String coverUrl;
    private String primaryArtistName;
    private Long primaryArtistId;
    private Long albumId;
    private Long albumContentId;
    private String albumTitle;
    private Integer durationSeconds;
    private Long playCount;
}
