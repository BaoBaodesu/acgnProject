package com.acgn.controller.game;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.game.GameNewsDetailVO;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.dto.game.GameNewsQuery;
import com.acgn.dto.game.GameNewsSearchQuery;
import com.acgn.dto.game.GamePatchModQuery;
import com.acgn.dto.game.GamePatchModVO;
import com.acgn.dto.game.GamePlatformGameQuery;
import com.acgn.dto.game.GameSearchQuery;
import com.acgn.dto.game.IdNameVO;
import com.acgn.dto.game.MonthlyHighlightVO;
import com.acgn.dto.game.PageResult;
import com.acgn.service.game.GameLibraryService;
import com.acgn.service.game.GameNewsService;
import com.acgn.service.game.GamePatchModService;
import com.acgn.service.game.GameQueryService;
import java.util.List;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/game")
@RequiredArgsConstructor
public class GamePortalController {

    private final GameQueryService gameQueryService;
    private final GameNewsService gameNewsService;
    private final GamePatchModService gamePatchModService;
    private final GameLibraryService gameLibraryService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/featured-banners")
    public CustomResponse<List<GameBriefVO>> listFeaturedBanners() {
        return CustomResponse.success(gameQueryService.listPopularGames(3));
    }

    @GetMapping("/monthly-highlight")
    public CustomResponse<MonthlyHighlightVO> getMonthlyHighlight() {
        List<GameBriefVO> briefs = gameQueryService.listPopularGames(1);
        MonthlyHighlightVO vo = new MonthlyHighlightVO()
                .setHighlightGame(briefs.isEmpty() ? null : briefs.get(0))
                .setSummary("本月推荐：精选佳作不容错过");
        return CustomResponse.success(vo);
    }

    @GetMapping("/popular")
    public CustomResponse<List<GameBriefVO>> listPopularGames() {
        return CustomResponse.success(gameQueryService.listPopularGames(10));
    }

    @GetMapping("/upcoming")
    public CustomResponse<List<GameBriefVO>> listUpcomingGames() {
        return CustomResponse.success(gameQueryService.listUpcomingGames(10));
    }

    @GetMapping("/recent")
    public CustomResponse<List<GameBriefVO>> listRecentGames() {
        return CustomResponse.success(gameQueryService.listRecentGames(10));
    }

    @GetMapping("/search")
    public CustomResponse<PageResult<GameBriefVO>> searchGames(GameSearchQuery query) {
        return CustomResponse.success(gameQueryService.searchGames(query));
    }

    @GetMapping("/search/options")
    public CustomResponse<List<IdNameVO>> searchOptions(GameSearchQuery query) {
        List<GameBriefVO> briefs = gameQueryService.searchGames(query).getItems();
        List<IdNameVO> options = briefs.stream()
                .map(item -> new IdNameVO().setId(item.getId()).setName(item.getTitle()))
                .limit(10)
                .collect(java.util.stream.Collectors.toList());
        return CustomResponse.success(options);
    }

    @GetMapping("/{id}")
    public CustomResponse<GameDetailVO> getGameDetail(@PathVariable("id") Long id) {
        return CustomResponse.success(gameQueryService.getGameDetail(id));
    }

    @GetMapping("/{id}/news")
    public CustomResponse<List<GameNewsItemVO>> listGameNews(@PathVariable("id") Long id) {
        return CustomResponse.success(gameNewsService.listGameNews(id));
    }

    @GetMapping("/{id}/patch-mods")
    public CustomResponse<List<GamePatchModVO>> listGamePatchMods(@PathVariable("id") Long id) {
        return CustomResponse.success(gamePatchModService.listGamePatchMods(id));
    }

    @GetMapping("/news")
    public CustomResponse<PageResult<GameNewsItemVO>> pageNews(GameNewsQuery query) {
        return CustomResponse.success(gameNewsService.pageNews(query));
    }

    @GetMapping("/news/top")
    public CustomResponse<List<GameNewsItemVO>> listTopNews(GameNewsQuery query) {
        return CustomResponse.success(gameNewsService.listTopNews(query.getCategory()));
    }

    @GetMapping("/news/hot")
    public CustomResponse<List<GameNewsItemVO>> listHotNews(GameNewsQuery query) {
        return CustomResponse.success(gameNewsService.listHotNews(query));
    }

    @GetMapping("/news/{id}")
    public CustomResponse<GameNewsDetailVO> getNewsDetail(@PathVariable("id") Long id) {
        return CustomResponse.success(gameNewsService.getNewsDetail(id));
    }

    @GetMapping("/news/search")
    public CustomResponse<PageResult<GameNewsItemVO>> searchNews(GameNewsSearchQuery query) {
        return CustomResponse.success(gameNewsService.searchNews(query));
    }

    @GetMapping("/patch-mods")
    public CustomResponse<PageResult<GamePatchModVO>> pagePatchMods(GamePatchModQuery query) {
        return CustomResponse.success(gamePatchModService.pagePatchMods(query));
    }

    @PostMapping("/{id}/favorite")
    public CustomResponse<Void> toggleFavorite(@PathVariable("id") Long id, @RequestBody FavoriteRequest request) {
        Long userId = getCurrentUserId();
        gameLibraryService.toggleFavorite(userId, id, Boolean.TRUE.equals(request.getFavorite()));
        return CustomResponse.success();
    }

    @PostMapping("/{id}/status")
    public CustomResponse<Void> updateStatus(@PathVariable("id") Long id, @RequestBody StatusRequest request) {
        Long userId = getCurrentUserId();
        gameLibraryService.updateGameStatus(userId, id, request.getStatus());
        return CustomResponse.success();
    }

    private Long getCurrentUserId() {
        try {
            return loginUserProvider.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }

    @Data
    private static class FavoriteRequest {
        private Boolean favorite;
    }

    @Data
    private static class StatusRequest {
        private String status;
    }
}
