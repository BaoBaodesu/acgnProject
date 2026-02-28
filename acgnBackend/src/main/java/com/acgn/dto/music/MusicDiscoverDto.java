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
public class MusicDiscoverDto {

    /** 顶部左大卡：管理员标记的推荐歌单 */
    private PlaylistCardDto featuredPlaylist;

    /** 顶部右大卡：管理员标记的推荐专辑 */
    private AlbumCardDto featuredAlbum;

    /** 最新发行专辑（按 release_date DESC） */
    private List<AlbumCardDto> newAlbums;

    /** 最新歌曲（按 create_time DESC） */
    private List<TrackDto> newTracks;
}
