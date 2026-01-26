package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.anime.AnimeInteractionStateDTO;
import com.acgn.dto.anime.MyFavoriteAnimeDTO;
import com.acgn.dto.anime.MyFollowAnimeDTO;
import com.acgn.service.anime.AnimeInteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/anime")
public class AnimeInteractionController {

    private final AnimeInteractionService animeInteractionService;
    private final LoginUserProvider loginUserProvider;

    private long currentUid() {
        return loginUserProvider.getCurrentUserId();
    }

    @PostMapping("/{contentId}/like")
    public CustomResponse<Boolean> toggleLike(@PathVariable long contentId) {
        boolean liked = animeInteractionService.toggleLike(currentUid(), contentId);
        return CustomResponse.success(liked);
    }

    @PostMapping("/{contentId}/dislike")
    public CustomResponse<Boolean> toggleDislike(@PathVariable long contentId) {
        boolean disliked = animeInteractionService.toggleDislike(currentUid(), contentId);
        return CustomResponse.success(disliked);
    }

    @PostMapping("/{contentId}/favorite")
    public CustomResponse<Boolean> toggleFavorite(@PathVariable long contentId) {
        boolean favorited = animeInteractionService.toggleFavoriteSeries(currentUid(), contentId);
        return CustomResponse.success(favorited);
    }

    @PostMapping("/{contentId}/follow")
    public CustomResponse<Boolean> toggleFollow(@PathVariable long contentId) {
        boolean followed = animeInteractionService.toggleFollow(currentUid(), contentId);
        return CustomResponse.success(followed);
    }

    @PostMapping("/{contentId}/episodes/{episodeId}/favorite")
    public CustomResponse<Boolean> toggleFavoriteEpisode(
            @PathVariable long contentId,
            @PathVariable long episodeId,
            @RequestParam("epNo") int epNo) {

        boolean favorited = animeInteractionService
                .toggleFavoriteEpisode(currentUid(), contentId, episodeId, epNo);
        return CustomResponse.success(favorited);
    }

    @PostMapping("/{contentId}/episodes/{episodeId}/progress")
    public CustomResponse<Void> saveEpisodeProgress(
            @PathVariable long contentId,
            @PathVariable long episodeId,
            @RequestParam("epNo") int epNo,
            @RequestParam("position") long positionSeconds) {

        animeInteractionService.saveEpisodeProgress(
                currentUid(), contentId, episodeId, epNo, positionSeconds);
        return CustomResponse.success();
    }

    @GetMapping("/{contentId}/interaction")
    public CustomResponse<AnimeInteractionStateDTO> getInteraction(@PathVariable long contentId) {
        AnimeInteractionStateDTO dto =
                animeInteractionService.getInteractionState(currentUid(), contentId);
        return CustomResponse.success(dto);
    }

    @GetMapping("/my/follow")
    public CustomResponse<PageResult<MyFollowAnimeDTO>> myFollowAnime(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {

        PageResult<MyFollowAnimeDTO> page =
                animeInteractionService.pageMyFollowAnime(currentUid(), pageNo, pageSize);
        return CustomResponse.success(page);
    }

    @GetMapping("/my/favorites")
    public CustomResponse<PageResult<MyFavoriteAnimeDTO>> myFavoriteAnime(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {

        PageResult<MyFavoriteAnimeDTO> page =
                animeInteractionService.pageMyFavoriteAnime(currentUid(), pageNo, pageSize);
        return CustomResponse.success(page);
    }
}
