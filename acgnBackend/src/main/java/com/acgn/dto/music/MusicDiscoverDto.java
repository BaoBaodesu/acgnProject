package com.acgn.dto.music;

import com.acgn.dto.person.ArtistDto;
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

    private List<TrackDto> newTracks;

    private List<PlaylistCardDto> topPlaylists;

    private List<ArtistDto> recommendArtists;

    private List<AlbumCardDto> newAlbums;
}
