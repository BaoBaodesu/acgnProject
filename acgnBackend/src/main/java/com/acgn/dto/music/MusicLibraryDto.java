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

    private List<ArtistDto> artists;

    private List<AlbumCardDto> albums;

    private List<TrackDto> tracks;
}
