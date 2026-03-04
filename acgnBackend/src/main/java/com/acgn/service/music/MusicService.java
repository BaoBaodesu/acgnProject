package com.acgn.service.music;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicLibraryDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PersonalizedCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.dto.music.TrackLyricsDto;

import java.util.List;

public interface MusicService {

    MusicHomeDto getHome(Long currentUserId);

    MusicLibraryDto getLibrary(Long currentUserId);

    PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId);

    TrackDetailDto getTrackDetail(Long contentId, Long currentUserId);

    /** 按 ID 顺序返回曲目列表（用于 mix 页等） */
    List<TrackDto> getTracksByIds(List<Long> contentIds);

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

    List<Long> getLibraryTrackIds(Long currentUserId);
    boolean addTracksToLibrary(Long currentUserId, List<Long> contentIds);
    boolean removeTracksFromLibrary(Long currentUserId, List<Long> contentIds);
    boolean favoriteTracks(Long currentUserId, List<Long> contentIds);
    boolean unfavoriteTracks(Long currentUserId, List<Long> contentIds);

    PageResult<AlbumCardDto> pageAllAlbums(int pageNo, int pageSize);

    PageResult<ArtistDto> pageAllArtists(int pageNo, int pageSize);

    /** 专属精选推荐 4 张卡片（每日推荐、心仪艺人、相似音源、新碟） */
    List<PersonalizedCardDto> getPersonalizedRecommend(Long currentUserId);

    /** 新发现页数据（顶部大卡 + 最新发行 + 最新歌曲） */
    MusicDiscoverDto getDiscover();

    /**
     * 获取歌曲歌词（如存在 LRC 文件则解析返回，否则返回空行列表）。
     */
    TrackLyricsDto getTrackLyrics(Long contentId);
}
