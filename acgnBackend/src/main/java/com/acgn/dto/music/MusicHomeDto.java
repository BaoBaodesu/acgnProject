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
public class MusicHomeDto {

    private List<PlaylistCardDto> recommendPlaylists;

    private List<TrackDto> newReleases;

    private List<TrackDto> hotTracks;

    private List<TrackDto> recentPlayed;
}
