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
public class TrackLyricsDto {

    private Long trackId;

    private String title;

    private String artistName;

    /**
     * 是否包含时间轴（至少一行有时间戳）。
     */
    private Boolean synced;

    private List<TrackLyricLineDto> lines;
}

