package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.novel.MyFavoriteNovelDTO;
import com.acgn.dto.novel.MyFollowNovelDTO;
import com.acgn.dto.novel.NovelInteractionStateDTO;
import com.acgn.service.novel.NovelInteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/novel")
@RequiredArgsConstructor
public class NovelInteractionController {

    private final NovelInteractionService novelInteractionService;
    private final LoginUserProvider loginUserProvider;

    private long uid() {
        return loginUserProvider.getCurrentUserId();
    }

    @PostMapping("/{contentId}/like")
    public CustomResponse<Boolean> like(@PathVariable long contentId) {
        return CustomResponse.success(novelInteractionService.toggleLike(uid(), contentId));
    }

    @PostMapping("/{contentId}/dislike")
    public CustomResponse<Boolean> dislike(@PathVariable long contentId) {
        return CustomResponse.success(novelInteractionService.toggleDislike(uid(), contentId));
    }

    @PostMapping("/{contentId}/favorite")
    public CustomResponse<Boolean> favorite(@PathVariable long contentId) {
        return CustomResponse.success(novelInteractionService.toggleFavoriteBook(uid(), contentId));
    }

    @PostMapping("/{contentId}/subscribe")
    public CustomResponse<Boolean> subscribe(@PathVariable long contentId) {
        return CustomResponse.success(novelInteractionService.toggleSubscribe(uid(), contentId));
    }

    @PostMapping("/{contentId}/chapters/{chapterId}/favorite")
    public CustomResponse<Boolean> favoriteChapter(
            @PathVariable long contentId,
            @PathVariable long chapterId,
            @RequestParam("index") int chapterIndex) {
        return CustomResponse.success(
                novelInteractionService.toggleFavoriteChapter(uid(), contentId, chapterId, chapterIndex));
    }

    @PostMapping("/{contentId}/chapters/{chapterId}/progress")
    public CustomResponse<Void> progress(
            @PathVariable long contentId,
            @PathVariable long chapterId,
            @RequestParam("index") int chapterIndex,
            @RequestParam("percent") double percent) {
        int pct = (int) Math.round(Math.max(0, Math.min(100, percent)));
        novelInteractionService.saveChapterProgress(uid(), contentId, chapterId, chapterIndex, pct);
        return CustomResponse.success();
    }

    @GetMapping("/{contentId}/interaction")
    public CustomResponse<NovelInteractionStateDTO> interaction(@PathVariable long contentId) {
        return CustomResponse.success(novelInteractionService.getInteractionState(uid(), contentId));
    }

    @GetMapping("/my/follow")
    public CustomResponse<PageResult<MyFollowNovelDTO>> myFollow(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(novelInteractionService.pageMyFollowNovel(uid(), pageNo, pageSize));
    }

    @GetMapping("/my/favorites")
    public CustomResponse<PageResult<MyFavoriteNovelDTO>> myFavorites(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(novelInteractionService.pageMyFavoriteNovel(uid(), pageNo, pageSize));
    }
}
