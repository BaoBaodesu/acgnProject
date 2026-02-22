package com.acgn.controller.portal;

import com.acgn.common.CustomResponse;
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

import java.util.List;

@RestController
@RequestMapping("/portal/game/news")
@RequiredArgsConstructor
public class GameNewsPortalController {

    private final GameNewsPortalService gameNewsPortalService;

    /**
     * 分页列表，参数名与前端 { page, size, keyword } 对齐
     */
    @GetMapping
    public CustomResponse<PageResponse<GameNewsPortalListItemVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return CustomResponse.success(gameNewsPortalService.page(page, size, keyword));
    }

    /**
     * 详情，id 为数字正则避免与 /top 路径冲突
     */
    @GetMapping("/{id:\\d+}")
    public CustomResponse<GameNewsPortalDetailVO> detail(@PathVariable("id") Long id) {
        GameNewsPortalDetailVO vo = gameNewsPortalService.detail(id);
        if (vo == null) {
            return CustomResponse.fail("资讯不存在或已下线");
        }
        return CustomResponse.success(vo);
    }

    /**
     * 首页 TopN，limit 默认 5，最大 20
     */
    @GetMapping("/top")
    public CustomResponse<List<GameNewsPortalListItemVO>> top(
            @RequestParam(defaultValue = "5") int limit) {
        int safeLimit = Math.min(limit, 20);
        return CustomResponse.success(gameNewsPortalService.topN(safeLimit));
    }
}
