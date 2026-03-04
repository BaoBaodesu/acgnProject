package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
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

    private final Random random = new Random();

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
        String rankType = mapPeriodToRankType(period);
        int safeLimit = Math.max(1, Math.min(limit, 100));

        List<RankingSnapshot> snapshots;
        if ("all".equalsIgnoreCase(type)) {
            List<RankingSnapshot> all = new ArrayList<>();
            String[] types = {"anime", "comic", "novel", "game", "music"};
            int perTypeLimit = Math.min(100, safeLimit * 3);
            for (String ct : types) {
                all.addAll(rankingService.getRanking(ct, rankType, 1, perTypeLimit));
            }
            all = all.stream()
                    .sorted((a, b) -> {
                        BigDecimal av = a.getHotScore() == null ? BigDecimal.ZERO : a.getHotScore();
                        BigDecimal bv = b.getHotScore() == null ? BigDecimal.ZERO : b.getHotScore();
                        return bv.compareTo(av);
                    })
                    .collect(Collectors.toList());
            snapshots = applyExploreSlots(all, safeLimit);
        } else {
            int limitForType = Math.min(100, safeLimit * 3);
            List<RankingSnapshot> all = rankingService.getRanking(type, rankType, 1, limitForType);
            snapshots = applyExploreSlots(all, safeLimit);
        }

        List<LegacyRankingItem> items = snapshots.stream()
                .map(this::toLegacyItem)
                .collect(Collectors.toList());
        return Result.success(new LegacyRankingResponse(metric, items));
    }

    private String mapPeriodToRankType(String period) {
        if ("24h".equalsIgnoreCase(period)) {
            return "daily";
        }
        if ("30d".equalsIgnoreCase(period)) {
            return "monthly";
        }
        if ("180d".equalsIgnoreCase(period)) {
            return "semiannual";
        }
        return "weekly";
    }

    /**
     * 在榜单结果中注入少量“探索位”（来自较低名次的条目），提升中长尾曝光。
     */
    private List<RankingSnapshot> applyExploreSlots(List<RankingSnapshot> all, int limit) {
        if (all == null || all.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        int total = all.size();
        int safeLimit = Math.min(limit, total);
        int exploreSlots = Math.min(2, Math.max(1, safeLimit / 10));
        if (exploreSlots <= 0 || total <= safeLimit) {
            // 数据量不足或无需探索时，直接截断
            List<RankingSnapshot> trimmed = new ArrayList<>(all.subList(0, safeLimit));
            for (int i = 0; i < trimmed.size(); i++) {
                trimmed.get(i).setRankPosition(i + 1);
            }
            return trimmed;
        }

        int mainSlots = Math.max(safeLimit - exploreSlots, 1);
        List<RankingSnapshot> main = new ArrayList<>(all.subList(0, Math.min(mainSlots, total)));
        List<RankingSnapshot> explorePool = new ArrayList<>(all.subList(main.size(), total));
        if (explorePool.isEmpty()) {
            List<RankingSnapshot> trimmed = new ArrayList<>(all.subList(0, safeLimit));
            for (int i = 0; i < trimmed.size(); i++) {
                trimmed.get(i).setRankPosition(i + 1);
            }
            return trimmed;
        }

        int actualExplore = Math.min(exploreSlots, explorePool.size());
        for (int i = 0; i < actualExplore; i++) {
            RankingSnapshot explore = explorePool.get(i);
            int insertPos = random.nextInt(Math.max(1, Math.min(main.size(), 5)));
            main.add(insertPos, explore);
        }

        if (main.size() > safeLimit) {
            main = new ArrayList<>(main.subList(0, safeLimit));
        }
        for (int i = 0; i < main.size(); i++) {
            main.get(i).setRankPosition(i + 1);
        }
        return main;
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
