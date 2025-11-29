package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.controller.admin.music.request.AlbumAdminQuery;
import com.acgn.controller.admin.music.request.AlbumAdminSaveRequest;
import com.acgn.controller.admin.music.request.IdListRequest;
import com.acgn.controller.admin.music.request.PlaylistAdminQuery;
import com.acgn.controller.admin.music.request.PlaylistAdminSaveRequest;
import com.acgn.controller.admin.music.request.PlaylistTrackSaveItem;
import com.acgn.controller.admin.music.request.TrackAdminQuery;
import com.acgn.controller.admin.music.request.TrackAdminSaveRequest;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.service.admin.MusicAdminService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/admin/music")
@RequiredArgsConstructor
@Validated
public class AdminMusicController {

    private final MusicAdminService musicAdminService;

    @GetMapping("/tracks")
    public CustomResponse<Page<TrackDto>> pageTracks(TrackAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageTracks(query));
    }

    @PostMapping("/tracks")
    public CustomResponse<Long> createTrack(@RequestBody @Valid TrackAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createTrack(request));
    }

    @PutMapping("/tracks/{id}")
    public CustomResponse<Void> updateTrack(@PathVariable Long id,
                                            @RequestBody @Valid TrackAdminSaveRequest request) {
        musicAdminService.updateTrack(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/tracks/{id}")
    public CustomResponse<Void> deleteTrack(@PathVariable Long id) {
        musicAdminService.deleteTrack(id);
        return CustomResponse.success();
    }

    @DeleteMapping("/tracks")
    public CustomResponse<Void> deleteTracksBatch(@RequestBody IdListRequest request) {
        musicAdminService.deleteTracksBatch(request.getIds());
        return CustomResponse.success();
    }

    @PostMapping("/tracks/{id}/sources")
    public CustomResponse<List<MusicSourceDto>> uploadSource(@PathVariable Long id,
                                                             @RequestPart("file") MultipartFile file) {
        return CustomResponse.success(musicAdminService.uploadAndTranscodeSource(id, file));
    }

    @GetMapping("/playlists")
    public CustomResponse<Page<PlaylistCardDto>> pagePlaylists(PlaylistAdminQuery query) {
        return CustomResponse.success(musicAdminService.pagePlaylists(query));
    }

    @PostMapping("/playlists")
    public CustomResponse<Long> createPlaylist(@RequestBody @Valid PlaylistAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createPlaylist(request));
    }

    @PutMapping("/playlists/{id}")
    public CustomResponse<Void> updatePlaylist(@PathVariable Long id,
                                               @RequestBody @Valid PlaylistAdminSaveRequest request) {
        musicAdminService.updatePlaylist(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/playlists/{id}")
    public CustomResponse<Void> deletePlaylist(@PathVariable Long id) {
        musicAdminService.deletePlaylist(id);
        return CustomResponse.success();
    }

    @PutMapping("/playlists/{id}/tracks")
    public CustomResponse<Void> savePlaylistTracks(@PathVariable Long id,
                                                   @RequestBody List<PlaylistTrackSaveItem> items) {
        musicAdminService.savePlaylistTracks(id, items);
        return CustomResponse.success();
    }

    @GetMapping("/albums")
    public CustomResponse<Page<AlbumCardDto>> pageAlbums(AlbumAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageAlbums(query));
    }

    @PostMapping("/albums")
    public CustomResponse<Long> createAlbum(@RequestBody @Valid AlbumAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createAlbum(request));
    }

    @PutMapping("/albums/{id}")
    public CustomResponse<Void> updateAlbum(@PathVariable Long id,
                                            @RequestBody @Valid AlbumAdminSaveRequest request) {
        musicAdminService.updateAlbum(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/albums/{id}")
    public CustomResponse<Void> deleteAlbum(@PathVariable Long id) {
        musicAdminService.deleteAlbum(id);
        return CustomResponse.success();
    }
}
