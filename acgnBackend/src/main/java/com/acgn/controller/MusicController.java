package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.PlayProgressRequest;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.service.music.MusicService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/music")
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping
    public CustomResponse<MusicHomeDto> home() {
        Long userId = getCurrentUserIdOrNull();
        MusicHomeDto data = musicService.getHomeData(userId);
        return CustomResponse.success(data);
    }

    @GetMapping("/discover")
    public CustomResponse<MusicDiscoverDto> discover() {
        Long userId = getCurrentUserIdOrNull();
        MusicDiscoverDto data = musicService.getDiscoverData(userId);
        return CustomResponse.success(data);
    }

    @GetMapping("/playlists/{id}")
    public CustomResponse<PlaylistDetailDto> playlistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        PlaylistDetailDto data = musicService.getPlaylistDetail(id, userId);
        return CustomResponse.success(data);
    }

    @GetMapping("/albums/{id}")
    public CustomResponse<AlbumDetailDto> albumDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        AlbumDetailDto dto = musicService.getAlbumDetail(id, userId);
        return CustomResponse.success(dto);
    }

    @GetMapping("/artists/{id}/albums")
    public CustomResponse<List<AlbumCardDto>> artistAlbums(@PathVariable("id") Long id) {
        List<AlbumCardDto> albums = musicService.listArtistAlbums(id);
        return CustomResponse.success(albums);
    }

    @GetMapping("/library/albums")
    public CustomResponse<List<AlbumCardDto>> libraryAlbums() {
        Long userId = getCurrentUserIdOrNull();
        List<AlbumCardDto> albums = musicService.listLibraryAlbums(userId);
        return CustomResponse.success(albums);
    }

    @GetMapping("/artists/{id}")
    public CustomResponse<ArtistDetailDto> artistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        ArtistDetailDto data = musicService.getArtistDetail(id, userId);
        return CustomResponse.success(data);
    }

    @GetMapping("/tracks/{id}")
    public CustomResponse<TrackDetailDto> trackDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        TrackDetailDto data = musicService.getTrackDetail(id, userId);
        return CustomResponse.success(data);
    }

    @GetMapping("/search")
    public CustomResponse<MusicSearchResultDto> search(@RequestParam("q") String keyword) {
        if (!StringUtils.hasText(keyword)) {
            MusicSearchResultDto emptyResult = MusicSearchResultDto.builder()
                    .tracks(Collections.emptyList())
                    .playlists(Collections.emptyList())
                    .artists(Collections.emptyList())
                    .build();
            return CustomResponse.success(emptyResult);
        }
        Long userId = getCurrentUserIdOrNull();
        MusicSearchResultDto result = musicService.search(keyword, userId);
        return CustomResponse.success(result);
    }

    @PostMapping("/play/{id}")
    public CustomResponse<Void> recordPlay(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        musicService.recordPlay(id, userId);
        return CustomResponse.success();
    }

    @PostMapping("/play/progress")
    public CustomResponse<Void> recordPlayProgress(@RequestBody PlayProgressRequest request) {
        Long userId = getCurrentUserIdOrNull();
        if (request != null && request.getTrackId() != null) {
            long progressSeconds = request.getProgressSeconds() == null ? 0L : request.getProgressSeconds();
            musicService.recordPlayProgress(request.getTrackId(), userId, progressSeconds);
        }
        return CustomResponse.success();
    }

    private Long getCurrentUserIdOrNull() {
        try {
            return loginUserProvider.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }
}
