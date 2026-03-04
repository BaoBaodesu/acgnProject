package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicLibraryDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.PersonalizedCardDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.dto.music.TrackLyricsDto;
import com.acgn.service.music.MusicService;
import com.acgn.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/music")
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;
    private final LoginUserProvider loginUserProvider;
    private final StorageService storageService;
    private final com.acgn.service.content.ContentRelationService contentRelationService;

    @GetMapping
    public CustomResponse<MusicHomeDto> home() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getHome(userId));
    }

    @GetMapping("/library")
    public CustomResponse<MusicLibraryDto> library() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getLibrary(userId));
    }

    @GetMapping("/recommend/personalized")
    public CustomResponse<List<PersonalizedCardDto>> personalizedRecommend() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getPersonalizedRecommend(userId));
    }

    @GetMapping("/discover")
    public CustomResponse<MusicDiscoverDto> discover() {
        return CustomResponse.success(musicService.getDiscover());
    }

    @GetMapping("/library/track-ids")
    public CustomResponse<List<Long>> libraryTrackIds() {
        Long userId = getCurrentUserIdOrNull();
        List<Long> ids = musicService.getLibraryTrackIds(userId);
        return CustomResponse.success(ids != null ? ids : java.util.Collections.emptyList());
    }

    @GetMapping("/playlists/{id:\\d+}")
    public ResponseEntity<CustomResponse<PlaylistDetailDto>> playlistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).body(CustomResponse.success(musicService.getPlaylistDetail(id, userId)));
    }

    @GetMapping("/tracks/{id:\\d+}")
    public ResponseEntity<CustomResponse<TrackDetailDto>> trackDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).body(CustomResponse.success(musicService.getTrackDetail(id, userId)));
    }

    @GetMapping("/tracks/{id:\\d+}/lyrics")
    public CustomResponse<TrackLyricsDto> trackLyrics(@PathVariable("id") Long id) {
        return CustomResponse.success(musicService.getTrackLyrics(id));
    }

    @GetMapping("/tracks")
    public CustomResponse<List<TrackDto>> tracksBatch(@RequestParam(value = "ids", required = false) String idsStr) {
        if (idsStr == null || idsStr.trim().isEmpty()) {
            return CustomResponse.success(java.util.Collections.emptyList());
        }
        List<Long> ids = new java.util.ArrayList<>();
        for (String s : idsStr.split(",")) {
            s = s.trim();
            if (!s.isEmpty()) {
                try {
                    ids.add(Long.parseLong(s));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return CustomResponse.success(musicService.getTracksByIds(ids));
    }

    @GetMapping("/albums/{id:\\d+}")
    public ResponseEntity<CustomResponse<AlbumDetailDto>> albumDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).body(CustomResponse.success(musicService.getAlbumDetail(id, userId)));
    }

    @GetMapping("/artists/{id:\\d+}")
    public ResponseEntity<CustomResponse<ArtistDetailDto>> artistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).body(CustomResponse.success(musicService.getArtistDetail(id, userId)));
    }

    @GetMapping("/artists/{id:\\d+}/albums")
    public ResponseEntity<CustomResponse<List<AlbumCardDto>>> artistAlbums(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).body(CustomResponse.success(musicService.getArtistAlbums(id, userId)));
    }

    @GetMapping("/artists/{id:\\d+}/tracks")
    public CustomResponse<List<TrackDto>> artistTracks(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getArtistTracks(id, userId));
    }

    @GetMapping("/search")
    public CustomResponse<MusicSearchResultDto> search(MusicSearchQuery query) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.search(query, userId));
    }

    @PostMapping("/play/{id:\\d+}")
    public CustomResponse<Void> recordPlay(@PathVariable("id") Long id,
                                           @RequestParam(value = "pos", required = false) Long pos) {
        Long userId = getCurrentUserIdOrNull();
        musicService.recordPlay(id, userId, pos);
        return CustomResponse.success();
    }

    @GetMapping("/my/favorites")
    public CustomResponse<PageResult<PlaylistCardDto>> myFavoritePlaylists(
            @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(PageResult.empty(pageNo, pageSize));
        }
        return CustomResponse.success(musicService.pageMyFavoritePlaylists(userId, pageNo, pageSize));
    }

    @PostMapping("/playlists/{id:\\d+}/favorite")
    public CustomResponse<Boolean> toggleFavorite(@PathVariable("id") Long id, @RequestBody FavoriteRequest request) {
        Long userId = getCurrentUserIdOrNull();
        boolean favorite = request != null && Boolean.TRUE.equals(request.getFavorite());
        return CustomResponse.success(musicService.toggleFavoritePlaylist(userId, id, favorite));
    }

    @PostMapping("/play/progress")
    public CustomResponse<Void> recordPlayProgress(@RequestParam("contentId") Long contentId,
                                                   @RequestParam(value = "pos", required = false) Long pos) {
        Long userId = getCurrentUserIdOrNull();
        musicService.recordPlayProgress(contentId, userId, pos);
        return CustomResponse.success();
    }

    @GetMapping("/playlists/my")
    public CustomResponse<List<PlaylistCardDto>> myPlaylists() {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(java.util.Collections.emptyList());
        }
        return CustomResponse.success(musicService.listMyPlaylists(userId));
    }

    @PostMapping("/playlists/my")
    public CustomResponse<Long> createMyPlaylist(@RequestBody CreatePlaylistRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(null);
        }
        String title = request == null ? null : request.getTitle();
        String coverUrl = request == null ? null : request.getCoverUrl();
        String description = request == null ? null : request.getDescription();
        Boolean isPublic = request == null ? null : request.getIsPublic();
        return CustomResponse.success(musicService.createMyPlaylist(userId, title, coverUrl, description, isPublic));
    }

    @PostMapping("/playlists/{id:\\d+}/tracks")
    public CustomResponse<Integer> addTracksToPlaylist(@PathVariable("id") Long id, @RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(0);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.addTracksToPlaylist(userId, id, ids));
    }

    @DeleteMapping("/playlists/{id:\\d+}/tracks")
    public CustomResponse<Integer> removeTracksFromPlaylist(@PathVariable("id") Long id, @RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(0);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.removeTracksFromPlaylist(userId, id, ids));
    }

    @PostMapping("/library/tracks")
    public CustomResponse<Boolean> addTracksToLibrary(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.addTracksToLibrary(userId, ids));
    }

    @DeleteMapping("/library/tracks")
    public CustomResponse<Boolean> removeTracksFromLibrary(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.removeTracksFromLibrary(userId, ids));
    }

    @PostMapping("/tracks/favorite")
    public CustomResponse<Boolean> favoriteTracks(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.favoriteTracks(userId, ids));
    }

    @DeleteMapping("/tracks/favorite")
    public CustomResponse<Boolean> unfavoriteTracks(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = parseIdsToLong(request);
        return CustomResponse.success(musicService.unfavoriteTracks(userId, ids));
    }

    @PostMapping(value = {"/playlists/cover", "/playlist/cover"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadPlaylistCover(@RequestPart("file") MultipartFile file,
                                                      @RequestParam(value = "title", required = false) String title) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        try {
            String url = storageService.saveCover(file, "music-playlist", null, title);
            return CustomResponse.success("上传成功", url);
        } catch (IOException e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 全部专辑列表（系统级，分页，供“全部专辑”页面使用）
     */
    @GetMapping("/albums/all")
    public CustomResponse<PageResult<AlbumCardDto>> allAlbums(
            @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "24") int pageSize) {
        return CustomResponse.success(musicService.pageAllAlbums(pageNo, pageSize));
    }

    @GetMapping("/artists/all")
    public CustomResponse<PageResult<ArtistDto>> allArtists(
            @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "24") int pageSize) {
        return CustomResponse.success(musicService.pageAllArtists(pageNo, pageSize));
    }

    private static class CreatePlaylistRequest {
        private String title;
        private String coverUrl;
        private String description;
        private Boolean isPublic;
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCoverUrl() { return coverUrl; }
        public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Boolean getIsPublic() { return isPublic; }
        public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
    }

    /** 支持 ids 为 Number 或 String，避免前端大 contentId 精度丢失 */
    private static class IdsRequest {
        private List<?> ids;
        public List<?> getIds() { return ids; }
        public void setIds(List<?> ids) { this.ids = ids; }
    }

    private static java.util.List<Long> parseIdsToLong(IdsRequest request) {
        if (request == null || request.getIds() == null) return java.util.Collections.emptyList();
        java.util.List<Long> out = new java.util.ArrayList<>();
        for (Object o : request.getIds()) {
            if (o instanceof Number) out.add(((Number) o).longValue());
            else if (o != null && !o.toString().trim().isEmpty()) {
                try { out.add(Long.parseLong(o.toString().trim())); } catch (NumberFormatException ignored) { }
            }
        }
        return out;
    }

    private static class FavoriteRequest {
        private Boolean favorite;

        public Boolean getFavorite() {
            return favorite;
        }

        public void setFavorite(Boolean favorite) {
            this.favorite = favorite;
        }
    }

    @GetMapping("/album/{albumId:\\d+}/related-artists")
    public CustomResponse<java.util.List<java.util.Map<String, Object>>> getAlbumRelatedArtists(
            @PathVariable Long albumId) {
        return CustomResponse.success(contentRelationService.getRelatedArtists(albumId));
    }

    private Long getCurrentUserIdOrNull() {
        try {
            return loginUserProvider.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }
}
