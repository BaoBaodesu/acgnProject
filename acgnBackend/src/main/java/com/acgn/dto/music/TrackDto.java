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
}
