package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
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
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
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

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/music")
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;
    private final LoginUserProvider loginUserProvider;
    private final StorageService storageService;

    @GetMapping
    public CustomResponse<MusicHomeDto> home() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getHome(userId));
    }

    @GetMapping("/library")
    public CustomResponse<SimplePageDto<?>> library(@RequestParam(value = "tab", defaultValue = "recent") String tab,
                                                     @RequestParam(value = "page", defaultValue = "1") int page,
                                                     @RequestParam(value = "size", defaultValue = "24") int size) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getMyLibrary(userId, tab, page, size));
    }

    @GetMapping("/library/summary")
    public CustomResponse<MusicLibrarySummaryDto> librarySummary() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getLibrarySummary(userId));
    }

    @PostMapping("/library/collect")
    public CustomResponse<Boolean> toggleLibraryCollect(@RequestBody LibraryCollectRequestDto request) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.toggleLibraryCollect(userId, request));
    }

    @GetMapping("/albums")
    public CustomResponse<SimplePageDto<AlbumCardDto>> allAlbums(@RequestParam(value = "page", defaultValue = "1") int page,
                                                                  @RequestParam(value = "size", defaultValue = "24") int size,
                                                                  @RequestParam(value = "keyword", required = false) String keyword) {
        return CustomResponse.success(musicService.getAllAlbumsPage(page, size, keyword));
    }

    @GetMapping("/playlists/{id:\\d+}")
    public CustomResponse<PlaylistDetailDto> playlistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getPlaylistDetail(id, userId));
    }

    @GetMapping("/tracks/{id:\\d+}")
    public CustomResponse<TrackDetailDto> trackDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getTrackDetail(id, userId));
    }

    @GetMapping("/albums/{id:\\d+}")
    public CustomResponse<AlbumDetailDto> albumDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getAlbumDetail(id, userId));
    }

    @GetMapping("/artists/{id:\\d+}")
    public CustomResponse<ArtistDetailDto> artistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getArtistDetail(id, userId));
    }

    @GetMapping("/artists/{id:\\d+}/albums")
    public CustomResponse<List<AlbumCardDto>> artistAlbums(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getArtistAlbums(id, userId));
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
        List<Long> ids = request == null ? null : request.getIds();
        return CustomResponse.success(musicService.addTracksToPlaylist(userId, id, ids));
    }

    @DeleteMapping("/playlists/{id:\\d+}/tracks")
    public CustomResponse<Integer> removeTracksFromPlaylist(@PathVariable("id") Long id, @RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(0);
        }
        List<Long> ids = request == null ? null : request.getIds();
        return CustomResponse.success(musicService.removeTracksFromPlaylist(userId, id, ids));
    }

    @PostMapping("/library/tracks")
    public CustomResponse<Boolean> addTracksToLibrary(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = request == null ? null : request.getIds();
        return CustomResponse.success(musicService.addTracksToLibrary(userId, ids));
    }

    @PostMapping("/tracks/favorite")
    public CustomResponse<Boolean> favoriteTracks(@RequestBody IdsRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return CustomResponse.success(false);
        }
        List<Long> ids = request == null ? null : request.getIds();
        return CustomResponse.success(musicService.favoriteTracks(userId, ids));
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

    private static class IdsRequest {
        private List<Long> ids;
        public List<Long> getIds() { return ids; }
        public void setIds(List<Long> ids) { this.ids = ids; }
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

    private Long getCurrentUserIdOrNull() {
        try {
            return loginUserProvider.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }
}
