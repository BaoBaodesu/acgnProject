package com.acgn.service.admin;

import com.acgn.controller.admin.music.request.AlbumAdminQuery;
import com.acgn.controller.admin.music.request.AlbumAdminSaveRequest;
import com.acgn.controller.admin.music.request.PlaylistAdminQuery;
import com.acgn.controller.admin.music.request.PlaylistAdminSaveRequest;
import com.acgn.controller.admin.music.request.PlaylistTrackSaveItem;
import com.acgn.controller.admin.music.request.TrackAdminQuery;
import com.acgn.controller.admin.music.request.TrackAdminSaveRequest;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.TrackDto;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface MusicAdminService {

    Page<TrackDto> pageTracks(TrackAdminQuery query);

    Long createTrack(TrackAdminSaveRequest request);

    void updateTrack(Long trackId, TrackAdminSaveRequest request);

    void deleteTrack(Long trackId);

    void deleteTracksBatch(List<Long> trackIds);

    List<MusicSourceDto> uploadAndTranscodeSource(Long trackId, MultipartFile file);

    Page<PlaylistCardDto> pagePlaylists(PlaylistAdminQuery query);

    Long createPlaylist(PlaylistAdminSaveRequest request);

    void updatePlaylist(Long playlistId, PlaylistAdminSaveRequest request);

    void deletePlaylist(Long playlistId);

    void savePlaylistTracks(Long playlistId, List<PlaylistTrackSaveItem> items);

    Page<AlbumCardDto> pageAlbums(AlbumAdminQuery query);

    Long createAlbum(AlbumAdminSaveRequest request);

    void updateAlbum(Long albumId, AlbumAdminSaveRequest request);

    void deleteAlbum(Long albumId);
}
