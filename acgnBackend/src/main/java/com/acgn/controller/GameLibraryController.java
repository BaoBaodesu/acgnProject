package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.MyGameQuery;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GamePlatformVO;
import com.acgn.service.game.GameLibraryService;
import java.util.List;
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
        Long userId = loginUserProvider.getCurrentUserId();
        return CustomResponse.success(gameLibraryService.pageMyGames(userId, query));
    }

    @GetMapping("/games/platforms")
    public CustomResponse<List<GamePlatformVO>> listMyGamePlatforms() {
        Long userId = loginUserProvider.getCurrentUserId();
        return CustomResponse.success(gameLibraryService.listUserPlatforms(userId));
    }

    @DeleteMapping("/games/{id:\\d+}")
    public CustomResponse<Void> removeGame(@PathVariable("id") Long id) {
        Long userId = loginUserProvider.getCurrentUserId();
        gameLibraryService.removeFromLibrary(userId, id);
        return CustomResponse.success();
    }
}
