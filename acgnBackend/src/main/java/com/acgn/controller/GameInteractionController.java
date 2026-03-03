package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameInteractionStateDTO;
import com.acgn.dto.game.MyGameItemDTO;
import com.acgn.service.game.GameInteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/game")
@RequiredArgsConstructor
public class GameInteractionController {

    private final GameInteractionService gameInteractionService;
    private final LoginUserProvider loginUserProvider;

    private long uid() {
        return loginUserProvider.getLoginUserId();
    }

    @PostMapping("/{contentId}/like")
    public CustomResponse<Boolean> like(@PathVariable long contentId) {
        return CustomResponse.success(gameInteractionService.toggleLike(uid(), contentId));
    }

    @PostMapping("/{contentId}/dislike")
    public CustomResponse<Boolean> dislike(@PathVariable long contentId) {
        return CustomResponse.success(gameInteractionService.toggleDislike(uid(), contentId));
    }

    @PostMapping("/{contentId}/library")
    public CustomResponse<Boolean> library(@PathVariable long contentId) {
        return CustomResponse.success(gameInteractionService.toggleLibrary(uid(), contentId));
    }

    @PostMapping("/{contentId}/wishlist")
    public CustomResponse<Boolean> wishlist(@PathVariable long contentId) {
        return CustomResponse.success(gameInteractionService.toggleWishlist(uid(), contentId));
    }

    @GetMapping("/{contentId}/interaction")
    public CustomResponse<GameInteractionStateDTO> interaction(@PathVariable long contentId) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        if (uid == null) {
            GameInteractionStateDTO dto = new GameInteractionStateDTO();
            dto.setUserStatus("not_started");
            return CustomResponse.success(dto);
        }
        return CustomResponse.success(gameInteractionService.getInteractionState(uid, contentId));
    }

    @GetMapping("/my/library")
    public CustomResponse<PageResult<MyGameItemDTO>> myLibrary(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(gameInteractionService.pageMyLibrary(uid(), pageNo, pageSize));
    }

    @GetMapping("/my/wishlist")
    public CustomResponse<PageResult<MyGameItemDTO>> myWishlist(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(gameInteractionService.pageMyWishlist(uid(), pageNo, pageSize));
    }
}
