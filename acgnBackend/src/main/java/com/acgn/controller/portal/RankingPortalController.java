package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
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

    private static final Set<String> ALLOWED_METRICS = new HashSet<>();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        ALLOWED_METRICS.add("score");
        ALLOWED_METRICS.add("view");
        ALLOWED_METRICS.add("like");
        ALLOWED_METRICS.add("collect");
        ALLOWED_METRICS.add("comment");
        ALLOWED_METRICS.add("share");
    }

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
            @RequestParam(defaultValue = "desc") String order,
            @RequestParam(defaultValue = "false") boolean explore,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        String rankType = mapPeriodToRankType(period);
        String normalizedMetric = normalizeMetric(metric);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(1, Math.min(size, 50));

        List<RankingSnapshot> snapshots;
        if ("all".equalsIgnoreCase(type)) {
            List<RankingSnapshot> all = new ArrayList<>();
            String[] types = {"anime", "comic", "novel", "game", "music"};
            int perTypeLimit = Math.min(100, safeLimit * 3);
            for (String ct : types) {
                all.addAll(rankingService.getRealtimeRanking(ct, rankType, perTypeLimit));
            }
            all = sortByMetric(all, normalizedMetric, order);
            snapshots = explore ? applyExploreSlots(all, safeLimit, "all|" + rankType + "|" + normalizedMetric)
                    : trimToLimit(all, safeLimit);
        } else {
            int limitForType = Math.min(100, safeLimit * 3);
            List<RankingSnapshot> all = rankingService.getRealtimeRanking(type, rankType, limitForType);
            all = sortByMetric(all, normalizedMetric, order);
            snapshots = explore ? applyExploreSlots(all, safeLimit, type + "|" + rankType + "|" + normalizedMetric)
                    : trimToLimit(all, safeLimit);
        }

        int total = snapshots == null ? 0 : snapshots.size();
        List<RankingSnapshot> pageSnapshots;
        if (snapshots == null || snapshots.isEmpty()) {
            pageSnapshots = Collections.emptyList();
        } else {
            long startLong = (long) (safePage - 1) * safeSize;
            if (startLong >= snapshots.size()) {
                pageSnapshots = Collections.emptyList();
            } else {
                int start = (int) startLong;
                int end = Math.min(start + safeSize, snapshots.size());
                pageSnapshots = snapshots.subList(start, end);
            }
        }

        List<LegacyRankingItem> items = pageSnapshots.stream()
                .map(this::toLegacyItem)
                .collect(Collectors.toList());
        LegacyRankingResponse response = new LegacyRankingResponse(normalizedMetric, items);
        response.setPage(safePage);
        response.setSize(safeSize);
        response.setTotal(total);
        return Result.success(response);
    }

    private String normalizeMetric(String metric) {
        if (metric == null) {
            return "score";
        }
        String normalized = metric.trim().toLowerCase();
        return ALLOWED_METRICS.contains(normalized) ? normalized : "score";
    }

    private List<RankingSnapshot> sortByMetric(List<RankingSnapshot> snapshots, String metric, String order) {
        if (snapshots == null || snapshots.isEmpty()) {
            return Collections.emptyList();
        }
        boolean desc = !"asc".equalsIgnoreCase(order != null ? order.trim() : "desc");
        Comparator<RankingSnapshot> byMetric = Comparator.comparingDouble((RankingSnapshot s) -> metricValueOf(s, metric));
        if (desc) {
            byMetric = byMetric.reversed();
        }
        Comparator<RankingSnapshot> byHotScore = Comparator.comparing(
                (RankingSnapshot s) -> s.getHotScore() == null ? BigDecimal.ZERO : s.getHotScore(),
                desc ? Comparator.reverseOrder() : Comparator.naturalOrder());
        return snapshots.stream()
                .sorted(byMetric.thenComparing(byHotScore).thenComparingLong(s -> s.getContentId() == null ? Long.MAX_VALUE : s.getContentId()))
                .collect(Collectors.toList());
    }

    private List<RankingSnapshot> trimToLimit(List<RankingSnapshot> all, int limit) {
        if (all == null || all.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        int end = Math.min(limit, all.size());
        List<RankingSnapshot> trimmed = new ArrayList<>(all.subList(0, end));
        for (int i = 0; i < trimmed.size(); i++) {
            trimmed.get(i).setRankPosition(i + 1);
        }
        return trimmed;
    }

    private double metricValueOf(RankingSnapshot snapshot, String metric) {
        if (snapshot == null) {
            return 0D;
        }
        if ("score".equals(metric)) {
            return snapshot.getHotScore() == null ? 0D : snapshot.getHotScore().doubleValue();
        }
        if ("view".equals(metric)) {
            return parseScoreDetailField(snapshot.getScoreDetail(), "viewCount");
        }
        if ("like".equals(metric)) {
            return parseScoreDetailField(snapshot.getScoreDetail(), "likeCount");
        }
        if ("collect".equals(metric)) {
            return parseScoreDetailField(snapshot.getScoreDetail(), "collectCount");
        }
        if ("comment".equals(metric)) {
            return parseScoreDetailField(snapshot.getScoreDetail(), "commentCount");
        }
        if ("share".equals(metric)) {
            return parseScoreDetailField(snapshot.getScoreDetail(), "shareCount");
        }
        return snapshot.getHotScore() == null ? 0D : snapshot.getHotScore().doubleValue();
    }

    private String mapPeriodToRankType(String period) {
        if ("all".equalsIgnoreCase(period)) {
            return "all";
        }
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
    private List<RankingSnapshot> applyExploreSlots(List<RankingSnapshot> all, int limit, String seedKey) {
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
        Random seededRandom = new Random(buildSeed(seedKey, all, safeLimit));
        for (int i = 0; i < actualExplore; i++) {
            int pickIndex = seededRandom.nextInt(explorePool.size());
            RankingSnapshot explore = explorePool.remove(pickIndex);
            int insertPos = seededRandom.nextInt(Math.max(1, Math.min(main.size(), 5)));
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

    private long buildSeed(String seedKey, List<RankingSnapshot> all, int safeLimit) {
        long seed = 1469598103934665603L;
        String key = seedKey == null ? "ranking" : seedKey;
        for (int i = 0; i < key.length(); i++) {
            seed ^= key.charAt(i);
            seed *= 1099511628211L;
        }
        seed ^= safeLimit;
        seed *= 1099511628211L;
        int sampleSize = Math.min(all.size(), 20);
        for (int i = 0; i < sampleSize; i++) {
            RankingSnapshot item = all.get(i);
            long contentId = item == null || item.getContentId() == null ? 0L : item.getContentId();
            seed ^= contentId;
            seed *= 1099511628211L;
        }
        return seed;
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
        private Integer page;
        private Integer size;
        private Integer total;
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
            this.view = parseScoreDetailField(scoreDetail, "viewCount");
            this.like = parseScoreDetailField(scoreDetail, "likeCount");
            this.collect = parseScoreDetailField(scoreDetail, "collectCount");
            this.comment = parseScoreDetailField(scoreDetail, "commentCount");
            this.share = parseScoreDetailField(scoreDetail, "shareCount");
        }
    }

    private static int parseScoreDetailField(String scoreDetail, String key) {
        if (scoreDetail == null || scoreDetail.isEmpty()) {
            return 0;
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(scoreDetail);
            JsonNode valueNode = root.path(key);
            if (valueNode.isMissingNode() || valueNode.isNull()) {
                return 0;
            }
            return valueNode.isNumber()
                    ? valueNode.intValue()
                    : new BigDecimal(valueNode.asText().trim()).intValue();
        } catch (Exception ex) {
            return 0;
        }
    }
}
