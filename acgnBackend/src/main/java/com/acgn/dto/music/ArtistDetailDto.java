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
public class ArtistDetailDto {

    private ArtistDto artist;

    private List<TrackDto> hotTracks;

    private List<AlbumCardDto> albums;
}
