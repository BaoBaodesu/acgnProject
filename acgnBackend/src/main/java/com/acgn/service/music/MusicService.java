package com.acgn.service.music;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicLibraryDto;
import com.acgn.dto.music.MusicLibrarySummaryDto;
import com.acgn.dto.music.LibraryCollectRequestDto;
import com.acgn.dto.music.SimplePageDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;

import java.util.List;

public interface MusicService {

    MusicHomeDto getHome(Long currentUserId);

    MusicLibraryDto getLibrary(Long currentUserId);

    SimplePageDto<AlbumCardDto> getAllAlbumsPage(int page, int size, String keyword);

    MusicLibrarySummaryDto getLibrarySummary(Long currentUserId);

    SimplePageDto<?> getMyLibrary(Long currentUserId, String tab, int page, int size);

    boolean toggleLibraryCollect(Long currentUserId, LibraryCollectRequestDto request);

    PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId);

    TrackDetailDto getTrackDetail(Long contentId, Long currentUserId);

    AlbumDetailDto getAlbumDetail(Long contentId, Long currentUserId);

    ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId);

    List<AlbumCardDto> getArtistAlbums(Long artistId, Long currentUserId);

    List<TrackDto> getArtistTracks(Long artistId, Long currentUserId);

    MusicSearchResultDto search(MusicSearchQuery query, Long currentUserId);

    void recordPlay(Long contentId, Long currentUserId, Long positionSeconds);

    void recordPlayProgress(Long contentId, Long currentUserId, Long positionSeconds);

    PageResult<PlaylistCardDto> pageMyFavoritePlaylists(Long currentUserId, int pageNo, int pageSize);

    boolean toggleFavoritePlaylist(Long currentUserId, Long playlistId, boolean favorite);

    List<PlaylistCardDto> listMyPlaylists(Long currentUserId);
    Long createMyPlaylist(Long currentUserId, String title, String coverUrl, String description, Boolean isPublic);
    int addTracksToPlaylist(Long currentUserId, Long playlistId, List<Long> contentIds);
    int removeTracksFromPlaylist(Long currentUserId, Long playlistId, List<Long> contentIds);

    boolean addTracksToLibrary(Long currentUserId, List<Long> contentIds);
    boolean favoriteTracks(Long currentUserId, List<Long> contentIds);
}
