package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/ranking", "/rankings"})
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

    /**
     * 兼容历史客户端：旧版前端仍请求 /rankings。
     */
    @GetMapping({"", "/"})
    public Result<LegacyRankingResponse> getLegacyRankings(
            @RequestParam(defaultValue = "all") String type,
            @RequestParam(defaultValue = "7d") String period,
            @RequestParam(defaultValue = "score") String metric,
            @RequestParam(defaultValue = "100") int limit) {
        String rankType = "24h".equalsIgnoreCase(period) ? "daily" : "weekly";
        int safeLimit = Math.max(1, Math.min(limit, 100));

        List<RankingSnapshot> snapshots;
        if ("all".equalsIgnoreCase(type)) {
            snapshots = new java.util.ArrayList<>();
            String[] types = {"anime", "comic", "novel", "game", "music"};
            for (String ct : types) {
                snapshots.addAll(rankingService.getRanking(ct, rankType, 1, safeLimit));
            }
            snapshots = snapshots.stream()
                    .sorted((a, b) -> {
                        BigDecimal av = a.getHotScore() == null ? BigDecimal.ZERO : a.getHotScore();
                        BigDecimal bv = b.getHotScore() == null ? BigDecimal.ZERO : b.getHotScore();
                        return bv.compareTo(av);
                    })
                    .limit(safeLimit)
                    .collect(Collectors.toList());
            for (int i = 0; i < snapshots.size(); i++) {
                snapshots.get(i).setRankPosition(i + 1);
            }
        } else {
            snapshots = rankingService.getRanking(type, rankType, 1, safeLimit);
        }

        List<LegacyRankingItem> items = snapshots.stream()
                .map(this::toLegacyItem)
                .collect(Collectors.toList());
        return Result.success(new LegacyRankingResponse(metric, items));
    }

    private LegacyRankingItem toLegacyItem(RankingSnapshot snapshot) {
        LegacyRankingItem item = new LegacyRankingItem();
        item.setRank(snapshot.getRankPosition());
        item.setContentId(snapshot.getContentId());
        item.setContentType(snapshot.getContentType());
        item.setTitle(snapshot.getTitle());
        item.setCoverUrl(snapshot.getCoverUrl());
        item.setSubTitle("");
        item.setScore(snapshot.getHotScore() == null ? BigDecimal.ZERO : snapshot.getHotScore());
        item.setDeltaRank(0);
        item.setStat(new LegacyRankingStat(snapshot.getScoreDetail()));
        return item;
    }

    @lombok.Data
    private static class LegacyRankingResponse {
        private final String metric;
        private final List<LegacyRankingItem> items;
    }

    @lombok.Data
    private static class LegacyRankingItem {
        private Integer rank;
        private Long contentId;
        private String contentType;
        private String title;
        private String coverUrl;
        private String subTitle;
        private LegacyRankingStat stat;
        private BigDecimal score;
        private Integer deltaRank;
    }

    @lombok.Data
    private static class LegacyRankingStat {
        private int view;
        private int like;
        private int collect;
        private int comment;
        private int share;

        LegacyRankingStat(String scoreDetail) {
            this.view = parseField(scoreDetail, "viewCount");
            this.like = parseField(scoreDetail, "likeCount");
            this.collect = parseField(scoreDetail, "collectCount");
            this.comment = parseField(scoreDetail, "commentCount");
            this.share = parseField(scoreDetail, "shareCount");
        }

        private static int parseField(String scoreDetail, String key) {
            if (scoreDetail == null || scoreDetail.isEmpty()) {
                return 0;
            }
            String marker = "\"" + key + "\":";
            int index = scoreDetail.indexOf(marker);
            if (index < 0) {
                return 0;
            }
            int start = index + marker.length();
            int end = scoreDetail.indexOf(',', start);
            if (end < 0) {
                end = scoreDetail.indexOf('}', start);
            }
            if (end <= start) {
                return 0;
            }
            try {
                return new BigDecimal(scoreDetail.substring(start, end).trim()).intValue();
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
    }
}
