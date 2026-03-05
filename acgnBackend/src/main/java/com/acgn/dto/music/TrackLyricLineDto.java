package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrackLyricLineDto {

    /**
     * 时间轴（秒），无时间戳的行可为 null。
     */
    private Double timeSeconds;

    /**
     * 歌词文本。
     */
    private String text;
}

