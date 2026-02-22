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
public class TrackDto {

    private Long contentId;
    private String title;
    private String coverUrl;
    private String primaryArtistName;
    private Long primaryArtistId;
    /** 多艺人时按顺序的 id+name 列表，用于用户端分别点击跳转 */
    private List<ArtistDto> artists;
    private Long albumId;
    private Long albumContentId;
    private String albumTitle;
    private Integer durationSeconds;
    private Long playCount;
    /** 是否有音源，用户端用于判断是否可播放 */
    private Boolean hasSource;
}
