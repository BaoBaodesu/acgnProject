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

    /** 当前用户资料库中曲目 contentId 列表，用于前端显示「已添加」 */
    private List<Long> libraryTrackIds;
    /** 当前用户在喜爱歌单中的曲目 contentId 列表，用于前端显示「已喜爱」 */
    private List<Long> likedTrackIds;
}
