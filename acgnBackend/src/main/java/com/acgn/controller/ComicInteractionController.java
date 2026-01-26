package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.comic.ComicInteractionStateDTO;
import com.acgn.dto.comic.MyFavoriteComicDTO;
import com.acgn.dto.comic.MyFollowComicDTO;
import com.acgn.service.comic.ComicInteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/comic")
@RequiredArgsConstructor
public class ComicInteractionController {

    private final ComicInteractionService comicInteractionService;
    private final LoginUserProvider loginUserProvider;

    private long uid() {
        return loginUserProvider.getCurrentUserId();
    }

    @PostMapping("/{contentId}/like")
    public CustomResponse<Boolean> like(@PathVariable long contentId) {
        return CustomResponse.success(comicInteractionService.toggleLike(uid(), contentId));
    }

    @PostMapping("/{contentId}/dislike")
    public CustomResponse<Boolean> dislike(@PathVariable long contentId) {
        return CustomResponse.success(comicInteractionService.toggleDislike(uid(), contentId));
    }

    @PostMapping("/{contentId}/favorite")
    public CustomResponse<Boolean> favorite(@PathVariable long contentId) {
        return CustomResponse.success(comicInteractionService.toggleFavoriteSeries(uid(), contentId));
    }

    @PostMapping("/{contentId}/follow")
    public CustomResponse<Boolean> follow(@PathVariable long contentId) {
        return CustomResponse.success(comicInteractionService.toggleFollow(uid(), contentId));
    }

    @PostMapping("/{contentId}/chapters/{chapterId}/favorite")
    public CustomResponse<Boolean> favoriteChapter(
            @PathVariable long contentId,
            @PathVariable long chapterId,
            @RequestParam("index") int chapterIndex) {
        return CustomResponse.success(
                comicInteractionService.toggleFavoriteChapter(uid(), contentId, chapterId, chapterIndex));
    }

    @PostMapping("/{contentId}/chapters/{chapterId}/progress")
    public CustomResponse<Void> progress(
            @PathVariable long contentId,
            @PathVariable long chapterId,
            @RequestParam("index") int chapterIndex) {
        comicInteractionService.saveChapterProgress(uid(), contentId, chapterId, chapterIndex);
        return CustomResponse.success();
    }

    @GetMapping("/{contentId}/interaction")
    public CustomResponse<ComicInteractionStateDTO> interaction(@PathVariable long contentId) {
        return CustomResponse.success(comicInteractionService.getInteractionState(uid(), contentId));
    }

    @GetMapping("/my/follow")
    public CustomResponse<PageResult<MyFollowComicDTO>> myFollow(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(comicInteractionService.pageMyFollowComic(uid(), pageNo, pageSize));
    }

    @GetMapping("/my/favorites")
    public CustomResponse<PageResult<MyFavoriteComicDTO>> myFavorites(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(comicInteractionService.pageMyFavoriteComic(uid(), pageNo, pageSize));
    }
}
