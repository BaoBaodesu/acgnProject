package com.acgn.dto.music;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrackDto {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long contentId;
    private String title;
    private String coverUrl;
    private String primaryArtistName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long primaryArtistId;
    /** 多艺人时按顺序的 id+name 列表，用于用户端分别点击跳转 */
    private List<ArtistDto> artists;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long albumId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long albumContentId;
    private String albumTitle;
    private Integer durationSeconds;
    private Long playCount;
    /** 是否有音源，用户端用于判断是否可播放 */
    private Boolean hasSource;
}
