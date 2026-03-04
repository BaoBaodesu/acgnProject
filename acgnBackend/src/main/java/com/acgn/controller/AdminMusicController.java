package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.music.AlbumAdminDto;
import com.acgn.dto.music.AlbumAdminQuery;
import com.acgn.dto.music.AlbumAdminSaveRequest;
import com.acgn.dto.common.IdListStringRequest;
import com.acgn.dto.music.ArtistAdminDto;
import com.acgn.dto.music.ArtistAdminQuery;
import com.acgn.dto.music.ArtistAdminSaveRequest;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.dto.music.PlaylistAdminSaveRequest;
import com.acgn.dto.music.PlaylistTrackSaveItem;
import com.acgn.dto.music.TrackAdminDto;
import com.acgn.dto.music.TrackAdminQuery;
import com.acgn.dto.music.TrackAdminSaveRequest;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.service.music.MusicAdminService;
import com.acgn.util.IdParseUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/admin/music")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminMusicController {

    private final MusicAdminService musicAdminService;
    private final com.acgn.service.content.ContentRelationService contentRelationService;

    @GetMapping("/tracks")
    public CustomResponse<Page<TrackAdminDto>> pageTracks(TrackAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageTracks(query));
    }

    @PostMapping("/tracks")
    public CustomResponse<Long> createTrack(@RequestBody @Validated TrackAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createTrack(request));
    }

    @PutMapping("/tracks/{id:\\d+}")
    public CustomResponse<Void> updateTrack(@PathVariable Long id, @RequestBody @Validated TrackAdminSaveRequest request) {
        musicAdminService.updateTrack(id, request);
        return CustomResponse.success();
    }

    @PutMapping("/tracks/{id:\\d+}/artists")
    public CustomResponse<Void> setTrackArtists(@PathVariable Long id, @RequestBody List<String> artistIdStrs) {
        List<Long> artistIds = IdParseUtils.toLongList(artistIdStrs != null ? artistIdStrs : Collections.emptyList());
        musicAdminService.setTrackArtists(id, artistIds);
        return CustomResponse.success();
    }

    @GetMapping("/tracks/{id:\\d+}/artists")
    public CustomResponse<List<ArtistDto>> getTrackArtists(@PathVariable Long id) {
        return CustomResponse.success(musicAdminService.getTrackArtists(id));
    }

    @DeleteMapping("/tracks/{id:\\d+}")
    public CustomResponse<Void> deleteTrack(@PathVariable Long id) {
        boolean deleted = musicAdminService.deleteTrack(id);
        if (!deleted) {
            throw new IllegalArgumentException("删除失败：记录不存在或已删除（可能是前端ID精度丢失）");
        }
        return CustomResponse.success();
    }

    @DeleteMapping("/tracks")
    public CustomResponse<Void> deleteTracksBatch(@RequestBody IdListStringRequest body) {
        boolean deleted = musicAdminService.deleteTracksBatch(IdParseUtils.toLongList(body.getIds()));
        if (!deleted) {
            throw new IllegalArgumentException("删除失败：记录不存在或已删除（可能是前端ID精度丢失）");
        }
        return CustomResponse.success();
    }

    @PostMapping("/tracks/{id:\\d+}/sources")
    public CustomResponse<List<MusicSourceDto>> uploadMaster(@PathVariable Long id,
                                                             @RequestPart("file") MultipartFile file,
                                                             @RequestParam(value = "masterLevel", required = false) Integer masterLevelCode) {
        AudioQualityLevel level = null;
        if (masterLevelCode != null) {
            try {
                level = AudioQualityLevel.fromCode(masterLevelCode);
            } catch (IllegalArgumentException ignored) {
                level = null;
            }
        }
        return CustomResponse.success(musicAdminService.uploadMasterAndTranscode(id, file, level));
    }

    @PostMapping(value = "/tracks/{id:\\d+}/lyrics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadTrackLyrics(@PathVariable Long id,
                                                    @RequestPart("file") MultipartFile file) {
        String filename = musicAdminService.uploadTrackLyrics(id, file);
        return CustomResponse.success(filename);
    }

    @GetMapping("/playlists")
    public CustomResponse<Page<PlaylistAdminDto>> pagePlaylists(PlaylistAdminQuery query) {
        return CustomResponse.success(musicAdminService.pagePlaylists(query));
    }

    @PostMapping("/playlists")
    public CustomResponse<Long> createPlaylist(@RequestBody @Validated PlaylistAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createPlaylist(request));
    }

    @PutMapping("/playlists/{id:\\d+}")
    public CustomResponse<Void> updatePlaylist(@PathVariable Long id, @RequestBody @Validated PlaylistAdminSaveRequest request) {
        musicAdminService.updatePlaylist(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/playlists/{id:\\d+}")
    public CustomResponse<Void> deletePlaylist(@PathVariable Long id) {
        boolean ok = musicAdminService.deletePlaylist(id);
        if (!ok) {
            throw new IllegalArgumentException("删除失败：歌单不存在或已删除（可能是前端ID精度丢失）");
        }
        return CustomResponse.success();
    }

    @PutMapping("/playlists/{id:\\d+}/tracks")
    public CustomResponse<Void> savePlaylistTracks(@PathVariable Long id, @RequestBody List<PlaylistTrackSaveItem> items) {
        musicAdminService.savePlaylistTracks(id, items);
        return CustomResponse.success();
    }

    @GetMapping({"/albums", "/albums/page"})
    public CustomResponse<Page<AlbumAdminDto>> pageAlbums(AlbumAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageAlbums(query));
    }

    @GetMapping("/artists")
    public CustomResponse<Page<ArtistAdminDto>> pageArtists(ArtistAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageArtists(query));
    }

    @PostMapping("/artists")
    public CustomResponse<Long> createArtist(@RequestBody @Validated ArtistAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createArtist(request));
    }

    @PutMapping("/artists/{id:\\d+}")
    public CustomResponse<Void> updateArtist(@PathVariable Long id, @RequestBody @Validated ArtistAdminSaveRequest request) {
        musicAdminService.updateArtist(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/artists/{id:\\d+}")
    public CustomResponse<Void> deleteArtist(@PathVariable Long id) {
        boolean ok = musicAdminService.deleteArtist(id);
        if (!ok) {
            throw new IllegalArgumentException("删除失败：艺人不存在或已删除（可能是前端ID精度丢失）");
        }
        return CustomResponse.success();
    }

    @PostMapping("/albums")
    public CustomResponse<Long> createAlbum(@RequestBody @Validated AlbumAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createAlbum(request));
    }

    @PutMapping("/albums/{id:\\d+}")
    public CustomResponse<Void> updateAlbum(@PathVariable Long id, @RequestBody @Validated AlbumAdminSaveRequest request) {
        musicAdminService.updateAlbum(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/albums/{id:\\d+}")
    public CustomResponse<Void> deleteAlbum(@PathVariable Long id) {
        boolean ok = musicAdminService.deleteAlbum(id);
        if (!ok) {
            throw new IllegalArgumentException("删除失败：专辑不存在或已删除（可能是前端ID精度丢失）");
        }
        return CustomResponse.success();
    }

    @PostMapping(value = "/cover/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadMusicCover(@RequestPart("file") MultipartFile file) {
        return CustomResponse.success(musicAdminService.uploadCover(file));
    }

    @PostMapping(value = "/artists/avatar/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadArtistAvatar(@RequestParam("artistId") Long artistId,
                                                     @RequestPart("file") MultipartFile file) {
        return CustomResponse.success(musicAdminService.uploadArtistAvatar(artistId, file));
    }

    @GetMapping("/albums/{id:\\d+}/tracks")
    public CustomResponse<List<TrackDto>> getAlbumTracks(@PathVariable Long id) {
        return CustomResponse.success(musicAdminService.getAlbumTracks(id));
    }

    @PutMapping("/albums/{id:\\d+}/tracks")
    public CustomResponse<Void> updateAlbumTracks(@PathVariable Long id, @RequestBody IdListStringRequest req) {
        List<Long> trackIds = IdParseUtils.toLongList(req.getIds());
        musicAdminService.updateAlbumTracks(id, trackIds);
        return CustomResponse.success();
    }

    @PutMapping("/albums/{id:\\d+}/tracks/order")
    public CustomResponse<Void> updateAlbumTrackOrder(@PathVariable Long id, @RequestBody List<String> trackIdStrs) {
        List<Long> trackIds = IdParseUtils.toLongList(trackIdStrs != null ? trackIdStrs : Collections.emptyList());
        musicAdminService.updateAlbumTrackOrder(id, trackIds);
        return CustomResponse.success();
    }

    @DeleteMapping("/albums/{albumId:\\d+}/tracks/{trackId:\\d+}")
    public CustomResponse<Void> removeAlbumTrack(@PathVariable Long albumId, @PathVariable Long trackId) {
        musicAdminService.removeAlbumTrack(albumId, trackId);
        return CustomResponse.success();
    }

    @GetMapping("/tracks/{trackId:\\d+}/sources")
    public CustomResponse<List<MusicSourceDto>> getTrackSources(@PathVariable Long trackId) {
        return CustomResponse.success(musicAdminService.getTrackSources(trackId));
    }

    @DeleteMapping("/sources/{sourceId:\\d+}")
    public CustomResponse<Void> deleteTrackSource(@PathVariable Long sourceId) {
        musicAdminService.deleteTrackSource(sourceId);
        return CustomResponse.success();
    }

    @PutMapping("/tracks/{trackId:\\d+}/sources/{sourceId:\\d+}/primary")
    public CustomResponse<Void> setTrackPrimarySource(@PathVariable Long trackId, @PathVariable Long sourceId) {
        musicAdminService.setTrackPrimarySource(trackId, sourceId);
        return CustomResponse.success();
    }

    // =================== 专辑关联艺人 ===================

    @GetMapping("/album/{albumId:\\d+}/artists")
    public CustomResponse<List<java.util.Map<String, Object>>> getAlbumRelatedArtists(@PathVariable Long albumId) {
        return CustomResponse.success(contentRelationService.getRelatedArtists(albumId));
    }

    @PostMapping("/album/{albumId:\\d+}/artist")
    public CustomResponse<Void> addAlbumRelatedArtist(@PathVariable Long albumId,
                                                      @RequestParam Long personId) {
        contentRelationService.addRelatedArtist(albumId, personId);
        return CustomResponse.success();
    }

    @DeleteMapping("/album/{albumId:\\d+}/artist/{personId:\\d+}")
    public CustomResponse<Void> removeAlbumRelatedArtist(@PathVariable Long albumId,
                                                         @PathVariable Long personId) {
        contentRelationService.removeRelatedArtist(albumId, personId);
        return CustomResponse.success();
    }
}
