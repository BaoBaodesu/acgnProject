package com.acgn.controller.game;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.game.MyGameItemVO;
import com.acgn.dto.game.MyGameQuery;
import com.acgn.dto.game.PageResult;
import com.acgn.service.game.GameLibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user/library")
@RequiredArgsConstructor
public class GameLibraryController {

    private final GameLibraryService gameLibraryService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/games")
    public CustomResponse<PageResult<MyGameItemVO>> pageMyGames(MyGameQuery query) {
        Long userId = getCurrentUserId();
        return CustomResponse.success(gameLibraryService.pageMyGames(userId, query));
    }

    @DeleteMapping("/games/{id}")
    public CustomResponse<Void> removeGame(@PathVariable("id") Long id) {
        Long userId = getCurrentUserId();
        gameLibraryService.removeFromLibrary(userId, id);
        return CustomResponse.success();
    }

    private Long getCurrentUserId() {
        try {
            return loginUserProvider.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }
}
