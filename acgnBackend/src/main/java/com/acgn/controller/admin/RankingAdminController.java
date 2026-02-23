package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.entity.RankingOverride;
import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/ranking")
@PreAuthorize("hasRole('ADMIN')")
public class RankingAdminController {

    @Autowired
    private RankingService rankingService;

    @GetMapping("/list")
    public Result<List<RankingSnapshot>> list(
            @RequestParam String contentType,
            @RequestParam(defaultValue = "weekly") String rankType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        return Result.success(rankingService.adminGetRanking(contentType, rankType, page, size));
    }

    @GetMapping("/snapshot/history")
    public Result<List<Long>> snapshotHistory(
            @RequestParam String contentType,
            @RequestParam(defaultValue = "weekly") String rankType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(rankingService.listHistoryVersions(contentType, rankType, page, size));
    }

    @GetMapping("/snapshot/detail")
    public Result<List<RankingSnapshot>> snapshotDetail(
            @RequestParam String contentType,
            @RequestParam String rankType,
            @RequestParam Long version) {
        return Result.success(rankingService.getSnapshotByVersion(contentType, rankType, version));
    }

    @PostMapping("/override")
    public Result<Void> addOverride(@RequestBody RankingOverride override) {
        rankingService.addOverride(override);
        return Result.success("OK");
    }

    @PutMapping("/override/{id}")
    public Result<Void> updateOverride(@PathVariable Long id,
                                       @RequestBody RankingOverride override) {
        override.setId(id);
        rankingService.updateOverride(override);
        return Result.success("OK");
    }

    @DeleteMapping("/override/{id}")
    public Result<Void> deleteOverride(@PathVariable Long id) {
        rankingService.deleteOverride(id);
        return Result.success("OK");
    }

    @GetMapping("/override/list")
    public Result<List<RankingOverride>> overrideList(
            @RequestParam String contentType,
            @RequestParam(defaultValue = "weekly") String rankType) {
        return Result.success(rankingService.listActiveOverrides(contentType, rankType));
    }

    @PostMapping("/recalc")
    public Result<Void> recalc(@RequestBody RankingOverride body) {
        rankingService.manualRecalc(body.getContentType(), body.getRankType());
        return Result.success("OK");
    }
}
