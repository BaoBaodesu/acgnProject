package com.acgn.controller.game;

import com.acgn.common.CustomResponse;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GamePlatformGameQuery;
import com.acgn.dto.game.GameTagVO;
import com.acgn.dto.game.PlatformDetailVO;
import com.acgn.dto.game.SimplePlatformVO;
import com.acgn.service.game.GameMetaService;
import com.acgn.service.game.GameQueryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/game")
@RequiredArgsConstructor
public class GameMetaController {

    private final GameMetaService gameMetaService;
    private final GameQueryService gameQueryService;

    @GetMapping("/platforms")
    public CustomResponse<List<SimplePlatformVO>> listPlatforms() {
        return CustomResponse.success(gameMetaService.listPlatforms());
    }

    @GetMapping("/tags")
    public CustomResponse<List<GameTagVO>> listTags() {
        return CustomResponse.success(gameMetaService.listTags());
    }

    @GetMapping("/platform/{code}")
    public CustomResponse<PlatformDetailVO> getPlatformDetail(@PathVariable("code") String code) {
        return CustomResponse.success(gameMetaService.getPlatformDetail(code));
    }

    @GetMapping("/platform/{code}/games")
    public CustomResponse<List<GameBriefVO>> listPlatformGames(@PathVariable("code") String code, GamePlatformGameQuery query) {
        return CustomResponse.success(gameQueryService.listPlatformGames(code, query.getMode(), query));
    }
}
