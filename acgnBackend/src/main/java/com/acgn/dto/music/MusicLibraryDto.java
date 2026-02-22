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
public class MusicLibraryDto {

    private List<PlaylistCardDto> recentPlaylists;

    private List<AlbumCardDto> recentAlbums;

    /** 最近添加的曲目（按 user_action.created_at 倒序），用于「最近添加」区块 */
    private List<TrackDto> recentTracks;

    private List<ArtistDto> artists;

    private List<AlbumCardDto> albums;

    private List<TrackDto> tracks;
}
