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

    private Long id;

    private String title;

    private String artist;

    private String album;

    private String coverUrl;

    private Integer durationSeconds;

    private Long viewCount;

    private Long likeCount;

    private Long collectCount;

    private String audioUrl;

    private String composer;

    private String lyricist;

    private List<MusicSourceDto> sources;
}
