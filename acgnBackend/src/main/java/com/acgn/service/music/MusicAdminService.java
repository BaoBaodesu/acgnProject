package com.acgn.service.music;

import com.acgn.dto.music.AlbumAdminDto;
import com.acgn.dto.music.AlbumAdminQuery;
import com.acgn.dto.music.AlbumAdminSaveRequest;
import com.acgn.dto.music.ArtistAdminDto;
import com.acgn.dto.music.ArtistAdminQuery;
import com.acgn.dto.music.ArtistAdminSaveRequest;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.dto.music.PlaylistAdminSaveRequest;
import com.acgn.dto.music.PlaylistTrackSaveItem;
import com.acgn.dto.music.TrackDto;
import com.acgn.dto.music.TrackAdminDto;
import com.acgn.dto.music.TrackAdminQuery;
import com.acgn.dto.music.TrackAdminSaveRequest;
import com.acgn.entity.enums.AudioQualityLevel;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface MusicAdminService {
    Page<TrackAdminDto> pageTracks(TrackAdminQuery query);

    Long createTrack(TrackAdminSaveRequest request);

    void updateTrack(Long id, TrackAdminSaveRequest request);

    boolean deleteTrack(Long id);

    boolean deleteTracksBatch(List<Long> ids);

    List<MusicSourceDto> uploadMasterAndTranscode(Long musicId, MultipartFile file, AudioQualityLevel masterLevel);

    Page<PlaylistAdminDto> pagePlaylists(PlaylistAdminQuery query);

    Long createPlaylist(PlaylistAdminSaveRequest request);

    void updatePlaylist(Long id, PlaylistAdminSaveRequest request);

    boolean deletePlaylist(Long id);

    boolean deletePlaylistsBatch(List<Long> ids);

    void savePlaylistTracks(Long playlistId, List<PlaylistTrackSaveItem> items);

    Page<AlbumAdminDto> pageAlbums(AlbumAdminQuery query);

    Long createAlbum(AlbumAdminSaveRequest request);

    void updateAlbum(Long contentId, AlbumAdminSaveRequest request);

    boolean deleteAlbum(Long contentId);

    boolean deleteAlbumsBatch(List<Long> contentIds);

    String uploadCover(MultipartFile file);

    String uploadArtistAvatar(Long artistId, MultipartFile file);

    List<TrackDto> getAlbumTracks(Long contentId);

    void updateAlbumTrackOrder(Long contentId, List<Long> trackIds);

    void removeAlbumTrack(Long contentId, Long trackId);

    void updateAlbumTracks(Long contentId, List<Long> trackIds);

    List<MusicSourceDto> getTrackSources(Long trackId);

    void deleteTrackSource(Long sourceId);

    void setTrackPrimarySource(Long trackId, Long sourceId);

    void setTrackArtists(Long trackId, List<Long> artistIds);

    List<ArtistDto> getTrackArtists(Long trackId);

    Page<ArtistAdminDto> pageArtists(ArtistAdminQuery query);

    Long createArtist(ArtistAdminSaveRequest request);

    void updateArtist(Long id, ArtistAdminSaveRequest request);

    boolean deleteArtist(Long id);

    /**
     * 上传歌曲歌词（LRC），按歌曲 ID 归档到对应音频目录下。
     *
     * @param trackId 歌曲内容 ID
     * @param file    LRC 歌词文件
     * @return 实际保存的文件名或相对路径
     */
    String uploadTrackLyrics(Long trackId, MultipartFile file);

    /**
     * 查询当前用于音乐新发现顶部展示的专辑列表（最多 2 个，按上架时间升序）。
     */
    List<AlbumAdminDto> listFeaturedAlbumsForDiscover();
}
