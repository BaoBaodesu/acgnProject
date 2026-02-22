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

    /** 当前用户资料库中曲目 contentId 列表 */
    private List<Long> libraryTrackIds;
    /** 当前用户在喜爱歌单中的曲目 contentId 列表 */
    private List<Long> likedTrackIds;
}
