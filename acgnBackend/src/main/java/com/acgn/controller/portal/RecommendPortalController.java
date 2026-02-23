package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.service.recommend.RecommendItemVO;
import com.acgn.service.recommend.RecommendService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recommend")
public class RecommendPortalController {

    @Autowired
    private RecommendService recommendService;

    @GetMapping("/anime/{id}/related")
    public Result<List<RecommendItemVO>> relatedAnime(@PathVariable Long id,
                                                      @RequestParam(required = false) Long userId,
                                                      @RequestParam(defaultValue = "6") int limit) {
        return Result.success(recommendService.getRelatedAnime(id, userId, limit));
    }

    @GetMapping("/comic/{id}/related")
    public Result<List<RecommendItemVO>> relatedComic(@PathVariable Long id,
                                                      @RequestParam(required = false) Long userId,
                                                      @RequestParam(defaultValue = "6") int limit) {
        return Result.success(recommendService.getRelatedComic(id, userId, limit));
    }

    @GetMapping("/novel/{id}/related")
    public Result<List<RecommendItemVO>> relatedNovel(@PathVariable Long id,
                                                      @RequestParam(required = false) Long userId,
                                                      @RequestParam(defaultValue = "6") int limit) {
        return Result.success(recommendService.getRelatedNovel(id, userId, limit));
    }

    @GetMapping("/game/{id}/related")
    public Result<List<RecommendItemVO>> relatedGame(@PathVariable Long id,
                                                     @RequestParam(required = false) Long userId,
                                                     @RequestParam(defaultValue = "6") int limit) {
        return Result.success(recommendService.getRelatedGame(id, userId, limit));
    }
}
