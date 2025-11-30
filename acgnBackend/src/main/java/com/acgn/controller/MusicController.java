package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.service.music.MusicService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/music")
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping
    public CustomResponse<MusicHomeDto> home() {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getHome(userId));
    }

    @GetMapping("/playlists/{id}")
    public CustomResponse<PlaylistDetailDto> playlistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getPlaylistDetail(id, userId));
    }

    @GetMapping("/tracks/{id}")
    public CustomResponse<TrackDetailDto> trackDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getTrackDetail(id, userId));
    }

    @GetMapping("/albums/{id}")
    public CustomResponse<AlbumDetailDto> albumDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getAlbumDetail(id, userId));
    }

    @GetMapping("/artists/{id}")
    public CustomResponse<ArtistDetailDto> artistDetail(@PathVariable("id") Long id) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.getArtistDetail(id, userId));
    }

    @GetMapping("/search")
    public CustomResponse<MusicSearchResultDto> search(MusicSearchQuery query) {
        Long userId = getCurrentUserIdOrNull();
        return CustomResponse.success(musicService.search(query, userId));
    }

    @PostMapping("/play/{id}")
    public CustomResponse<Void> recordPlay(@PathVariable("id") Long id,
                                           @RequestParam(value = "pos", required = false) Long pos) {
        Long userId = getCurrentUserIdOrNull();
        musicService.recordPlay(id, userId, pos);
        return CustomResponse.success();
    }

    @PostMapping("/play/progress")
    public CustomResponse<Void> recordPlayProgress(@RequestParam("contentId") Long contentId,
                                                   @RequestParam(value = "pos", required = false) Long pos) {
        Long userId = getCurrentUserIdOrNull();
        musicService.recordPlayProgress(contentId, userId, pos);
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
