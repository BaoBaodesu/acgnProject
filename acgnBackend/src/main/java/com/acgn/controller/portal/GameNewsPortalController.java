package com.acgn.controller.portal;

import com.acgn.service.game.GameNewsPortalService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsPortalDetailVO;
import com.acgn.vo.game.news.GameNewsPortalListItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/portal/game/news")
public class GameNewsPortalController {

    private final GameNewsPortalService gameNewsPortalService;

    @GetMapping
    public PageResponse<GameNewsPortalListItemVO> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword
    ) {
        return gameNewsPortalService.page(page, size, keyword);
    }

    @GetMapping("/{id}")
    public GameNewsPortalDetailVO detail(@PathVariable Long id) {
        return gameNewsPortalService.detail(id);
    }
}
