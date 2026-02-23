package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ranking")
public class RankingPortalController {

    @Autowired
    private RankingService rankingService;

    @GetMapping("/{contentType}")
    public Result<List<RankingSnapshot>> getRanking(
            @PathVariable String contentType,
            @RequestParam(defaultValue = "weekly") String rankType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(rankingService.getRanking(contentType, rankType, page, size));
    }

    @GetMapping("/home")
    public Result<Map<String, List<RankingSnapshot>>> getRankingForHome() {
        return Result.success(rankingService.getRankingForHome());
    }
}
