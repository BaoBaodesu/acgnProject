package com.acgn.service.music;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;

import java.util.List;

public interface MusicService {

    MusicHomeDto getHomeData(Long currentUserId);

    MusicDiscoverDto getDiscoverData(Long currentUserId);

    PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId);

    ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId);

    TrackDetailDto getTrackDetail(Long trackId, Long currentUserId);

    MusicSearchResultDto search(String keyword, Long currentUserId);

    void recordPlay(Long trackId, Long currentUserId);

    void recordPlayProgress(Long trackId, Long currentUserId, long progressSeconds);

    AlbumDetailDto getAlbumDetail(Long albumId, Long currentUserId);

    List<AlbumCardDto> listArtistAlbums(Long artistId);

    List<AlbumCardDto> listLibraryAlbums(Long currentUserId);
}
