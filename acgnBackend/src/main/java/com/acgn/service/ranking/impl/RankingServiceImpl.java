package com.acgn.service.ranking.impl;

import com.acgn.entity.RankingOverride;
import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingOverrideMapper;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.service.ranking.RankingService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class RankingServiceImpl implements RankingService {

    private static final Map<String, Integer> TYPE_NUM_MAP;
    private static final Map<String, String> TYPE_TABLE_MAP;

    static {
        TYPE_NUM_MAP = new HashMap<>();
        TYPE_NUM_MAP.put("anime", 1);
        TYPE_NUM_MAP.put("comic", 3);
        TYPE_NUM_MAP.put("novel", 4);
        TYPE_NUM_MAP.put("game", 5);
        TYPE_NUM_MAP.put("music", 6);

        TYPE_TABLE_MAP = new HashMap<>();
        TYPE_TABLE_MAP.put("anime", "anime");
        TYPE_TABLE_MAP.put("comic", "comic");
        TYPE_TABLE_MAP.put("novel", "novel");
        TYPE_TABLE_MAP.put("game", "game");
        TYPE_TABLE_MAP.put("music", "music");
    }

    private static final int SNAPSHOT_LIMIT = 100;
    private static final int HOT_SCORE_SCALE = 1;

    @Autowired
    private RankingSnapshotMapper snapshotMapper;

    @Autowired
    private RankingOverrideMapper overrideMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generateSnapshot(String contentType, String rankType, long version) {
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        String table = TYPE_TABLE_MAP.get(contentType);
        if (ctNum == null || table == null) {
            log.warn("[Ranking] 未知内容类型: {}", contentType);
            return;
        }

        String sql = buildRankingSourceSql(table, ctNum, rankType);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        if (rows.isEmpty()) {
            log.info("[Ranking] generateSnapshot 无数据 type={} rankType={}", contentType, rankType);
            return;
        }

        List<RankingSnapshot> snapshotList = new ArrayList<>();
        int position = 1;
        for (Map<String, Object> row : rows) {
            RankingSnapshot snap = new RankingSnapshot();
            snap.setContentType(contentType);
            snap.setRankType(rankType);
            snap.setContentId(toLong(row.get("content_id")));
            snap.setHotScore(toBigDecimal(row.get("score")));
            snap.setRankPosition(position++);
            snap.setSnapshotVersion(version);
            snap.setCalcDate(LocalDate.now());
            snap.setScoreDetail(buildScoreDetailJson(row));
            snapshotList.add(snap);
        }
        snapshotMapper.batchInsert(snapshotList);
        log.info("[Ranking] generateSnapshot type={} rankType={} version={} count={}",
                contentType, rankType, version, snapshotList.size());
    }

    private String buildRankingSourceSql(String table, int ctNum, String rankType) {
        return buildRankingSourceSql(table, ctNum, rankType, SNAPSHOT_LIMIT);
    }

    private String buildRankingSourceSql(String table, int ctNum, String rankType, int limit) {
        String viewExpr = isWindowedRankType(rankType)
                ? "COALESCE(metric.view_count, stats_fallback.view_count, 0)"
                : "COALESCE(metric.view_count, 0)";
        String likeExpr = "COALESCE(metric.like_count, 0)";
        String collectExpr = "COALESCE(metric.collect_count, 0)";
        String commentExpr = "COALESCE(comment_metric.comment_count, COALESCE(metric.comment_count, 0))";
        String shareExpr = "COALESCE(metric.share_count, 0)";
        String subscribeExpr = "COALESCE(metric.subscribe_count, COALESCE(sub.subscribe_count, 0))";
        String numerator = buildNumerator(table, viewExpr, likeExpr, collectExpr, commentExpr, shareExpr, subscribeExpr);
        double[] decayParams = getDecayParams(table);
        double base = decayParams[0];
        double decay = decayParams[1];

        return "SELECT" +
                " t.id AS content_id," +
                " " + viewExpr + " AS view_count," +
                " " + likeExpr + " AS like_count," +
                " " + collectExpr + " AS collect_count," +
                " " + commentExpr + " AS comment_count," +
                " " + shareExpr + " AS share_count," +
                " " + subscribeExpr + " AS subscribe_count," +
                " GREATEST(TIMESTAMPDIFF(HOUR, c.create_time, NOW()), 1) AS hours_since_release," +
                " (" + numerator + ")" +
                " / POWER(GREATEST(TIMESTAMPDIFF(HOUR, c.create_time, NOW()), 1)" +
                " + " + base + ", " + decay + ") AS score" +
                " FROM " + table + " t" +
                " JOIN content c ON c.id = t.id" +
                buildMetricSourceSql(ctNum, rankType) +
                " WHERE c.is_deleted = 0" +
                " ORDER BY score DESC LIMIT " + Math.max(1, Math.min(limit, SNAPSHOT_LIMIT));
    }

    private String buildMetricSourceSql(int ctNum, String rankType) {
        if (isWindowedRankType(rankType)) {
            String actionTimeFilter = buildTimeFilter(rankType, "created_at");
            String commentTimeFilter = buildTimeFilter(rankType, "create_time");
            return " LEFT JOIN (" +
                    " SELECT content_id," +
                    " SUM(CASE WHEN action = 1 THEN 1 ELSE 0 END) AS view_count," +
                    " SUM(CASE WHEN action = 2 THEN 1 ELSE 0 END) AS like_count," +
                    " SUM(CASE WHEN action = 3 THEN 1 ELSE 0 END) AS collect_count," +
                    " SUM(CASE WHEN action = 4 THEN 1 ELSE 0 END) AS subscribe_count," +
                    " SUM(CASE WHEN action = 6 THEN 1 ELSE 0 END) AS share_count," +
                    " 0 AS comment_count" +
                    " FROM user_action" +
                    " WHERE content_type = " + ctNum +
                    " AND action IN (1, 2, 3, 4, 6)" +
                    actionTimeFilter +
                    " GROUP BY content_id) metric ON metric.content_id = t.id" +
                    " LEFT JOIN (" +
                    " SELECT target_id AS content_id, COUNT(*) AS comment_count" +
                    " FROM comment" +
                    " WHERE target_type = " + ctNum +
                    " AND status = 0 AND is_deleted = 0" +
                    commentTimeFilter +
                    " GROUP BY target_id) comment_metric ON comment_metric.content_id = t.id" +
                    " LEFT JOIN (SELECT NULL AS content_id, 0 AS subscribe_count) sub ON 1 = 0" +
                    " LEFT JOIN (SELECT content_id, view_count FROM content_stats WHERE content_type = " + ctNum + ") stats_fallback ON stats_fallback.content_id = t.id";
        }
        return " LEFT JOIN (" +
                " SELECT content_id, view_count, like_count, collect_count, comment_count, share_count, 0 AS subscribe_count" +
                " FROM content_stats WHERE content_type = " + ctNum +
                " ) metric ON metric.content_id = t.id" +
                " LEFT JOIN (SELECT content_id, COUNT(*) AS subscribe_count" +
                " FROM user_action WHERE content_type = " + ctNum + " AND action = 4" +
                " GROUP BY content_id) sub ON sub.content_id = t.id" +
                " LEFT JOIN (SELECT NULL AS content_id, 0 AS comment_count) comment_metric ON 1 = 0";
    }

    private boolean isWindowedRankType(String rankType) {
        if ("all".equals(rankType)) {
            return false;
        }
        return "daily".equals(rankType)
                || "weekly".equals(rankType)
                || "monthly".equals(rankType)
                || "semiannual".equals(rankType);
    }

    private String buildTimeFilter(String rankType, String column) {
        switch (rankType) {
            case "daily":
                return " AND " + column + " >= DATE_SUB(NOW(), INTERVAL 24 HOUR)";
            case "weekly":
                return " AND " + column + " >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
            case "monthly":
                return " AND " + column + " >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
            case "semiannual":
                return " AND " + column + " >= DATE_SUB(NOW(), INTERVAL 180 DAY)";
            default:
                return "";
        }
    }

    private String buildNumerator(String table, String viewExpr, String likeExpr, String collectExpr,
                                  String commentExpr, String shareExpr, String subscribeExpr) {
        switch (table) {
            case "anime":
                return subscribeExpr + " * 5.0 + " + collectExpr + " * 3.0 + " + viewExpr + " * 0.8 + " + likeExpr + " * 1.5 + " + commentExpr + " * 1.2";
            case "comic":
                return subscribeExpr + " * 4.5 + " + viewExpr + " * 0.5 + " + collectExpr + " * 2.5 + " + likeExpr + " * 1.5 + " + commentExpr + " * 1.0";
            case "novel":
                return subscribeExpr + " * 5.0 + " + collectExpr + " * 2.5 + " + viewExpr + " * 0.3 + " + likeExpr + " * 1.2 + " + commentExpr + " * 1.0";
            case "game":
                return subscribeExpr + " * 4.0 + " + collectExpr + " * 2.5 + " + likeExpr + " * 1.5 + " + commentExpr + " * 1.2 + " + viewExpr + " * 0.2";
            case "music":
            default:
                return collectExpr + " * 4.0 + " + likeExpr + " * 2.0 + " + shareExpr + " * 1.5 + " + viewExpr + " * 0.8 + " + commentExpr + " * 1.0";
        }
    }

    private double[] getDecayParams(String table) {
        switch (table) {
            case "anime":
                return new double[]{3.0, 1.4};
            case "comic":
                return new double[]{2.0, 1.3};
            case "novel":
                return new double[]{6.0, 1.2};
            case "game":
                return new double[]{12.0, 1.1};
            case "music":
            default:
                return new double[]{4.0, 1.35};
        }
    }

    private String buildScoreDetailJson(Map<String, Object> row) {
        return "{" +
                "\"viewCount\":" + num(row, "view_count") + "," +
                "\"likeCount\":" + num(row, "like_count") + "," +
                "\"collectCount\":" + num(row, "collect_count") + "," +
                "\"commentCount\":" + num(row, "comment_count") + "," +
                "\"shareCount\":" + num(row, "share_count") + "," +
                "\"subscribeCount\":" + num(row, "subscribe_count") + "," +
                "\"hoursSinceRelease\":" + num(row, "hours_since_release") +
                "}";
    }

    @Override
    public void cleanOldSnapshots(int daysAgo) {
        int deleted = snapshotMapper.deleteOldSnapshots(daysAgo);
        log.info("[Ranking] cleanOldSnapshots deleted={}", deleted);
    }

    @Override
    public List<RankingSnapshot> getRealtimeRanking(String contentType, String rankType, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, SNAPSHOT_LIMIT));
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        String table = TYPE_TABLE_MAP.get(contentType);
        if (ctNum == null || table == null) {
            log.warn("[Ranking] realtime 未知内容类型: {}", contentType);
            return Collections.emptyList();
        }

        String sql = buildRankingSourceSql(table, ctNum, rankType, safeLimit);
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("[Ranking] realtime 查询失败 type={} rankType={}", contentType, rankType, e);
            return Collections.emptyList();
        }
        if (rows.isEmpty()) {
            return Collections.emptyList();
        }

        List<RankingSnapshot> snapshotList = new ArrayList<>();
        int position = 1;
        for (Map<String, Object> row : rows) {
            RankingSnapshot snap = new RankingSnapshot();
            snap.setContentType(contentType);
            snap.setRankType(rankType);
            snap.setContentId(toLong(row.get("content_id")));
            snap.setHotScore(toBigDecimal(row.get("score")));
            snap.setRankPosition(position++);
            snap.setCalcDate(LocalDate.now());
            snap.setScoreDetail(buildScoreDetailJson(row));
            snapshotList.add(snap);
        }

        normalizeSnapshotHotScores(snapshotList);
        List<RankingOverride> overrides = overrideMapper.selectActive(contentType, rankType, LocalDateTime.now());
        List<RankingSnapshot> merged = mergeWithOverrides(snapshotList, overrides);
        enrichSnapshotWithContent(merged);
        normalizeRankPositions(merged);
        return merged;
    }

    @Override
    public List<RankingSnapshot> getRanking(String contentType, String rankType, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(1, Math.min(size, SNAPSHOT_LIMIT));
        Long latestVersion = snapshotMapper.selectLatestVersion(contentType, rankType);
        List<RankingSnapshot> snapshot;
        if (latestVersion == null) {
            // 冷启动或尚未生成快照时，直接基于内容与统计数据构造临时榜单兜底
            snapshot = buildFallbackRanking(contentType, rankType);
        } else {
            snapshot = snapshotMapper.selectByVersion(contentType, rankType, latestVersion, SNAPSHOT_LIMIT);
        }
        if (snapshot == null || snapshot.isEmpty()) {
            return Collections.emptyList();
        }
        normalizeSnapshotHotScores(snapshot);
        List<RankingOverride> overrides = overrideMapper.selectActive(contentType, rankType, LocalDateTime.now());
        List<RankingSnapshot> merged = mergeWithOverrides(snapshot, overrides);
        enrichSnapshotWithContent(merged);
        normalizeRankPositions(merged);

        long startLong = (long) (safePage - 1) * safeSize;
        if (startLong >= merged.size()) {
            return Collections.emptyList();
        }
        int start = (int) startLong;
        return merged.subList(start, Math.min(start + safeSize, merged.size()));
    }

    @Override
    public Map<String, List<RankingSnapshot>> getRankingForHome() {
        String[] types = {"anime", "comic", "novel", "game", "music"};
        Map<String, List<RankingSnapshot>> result = new LinkedHashMap<>();
        for (String type : types) {
            // 首页热门排行：仅展示最近 24 小时内（daily）热度最高的前 3 条
            result.put(type, getRanking(type, "daily", 1, 3));
        }
        return result;
    }

    /**
     * 为榜单快照补充标题与封面信息，避免前端再次按 contentId 逐条查询。
     */
    private void enrichSnapshotWithContent(List<RankingSnapshot> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> ids = list.stream()
                .map(RankingSnapshot::getContentId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = "SELECT id, title, cover_url FROM content WHERE id IN (" + placeholders + ")";
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(sql, ids.toArray());
        } catch (Exception e) {
            log.warn("[Ranking] enrichSnapshotWithContent 查询 content 失败", e);
            return;
        }
        if (rows.isEmpty()) {
            return;
        }
        Map<Long, Map<String, Object>> contentMap = rows.stream()
                .collect(Collectors.toMap(
                        r -> ((Number) r.get("id")).longValue(),
                        r -> r,
                        (a, b) -> a
                ));
        for (RankingSnapshot snap : list) {
            Long cid = snap.getContentId();
            if (cid == null) {
                continue;
            }
            Map<String, Object> row = contentMap.get(cid);
            if (row == null) {
                continue;
            }
            Object title = row.get("title");
            Object cover = row.get("cover_url");
            if (title instanceof String) {
                snap.setTitle((String) title);
            }
            if (cover instanceof String) {
                snap.setCoverUrl((String) cover);
            }
        }
    }

    private List<RankingSnapshot> mergeWithOverrides(List<RankingSnapshot> snapshot, List<RankingOverride> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            return new ArrayList<>(snapshot);
        }

        Map<Long, RankingSnapshot> contentMap = snapshot.stream()
                .collect(Collectors.toMap(RankingSnapshot::getContentId, s -> s, (a, b) -> a));

        Set<Long> blockedIds = new HashSet<>();
        List<RankingOverride> pinTops = new ArrayList<>();
        List<RankingOverride> pinPositions = new ArrayList<>();
        for (RankingOverride o : overrides) {
            switch (o.getOverrideType()) {
                case "block":
                    blockedIds.add(o.getContentId());
                    break;
                case "pin_top":
                    pinTops.add(o);
                    break;
                case "pin_position":
                case "insert":
                    pinPositions.add(o);
                    break;
                default:
                    break;
            }
        }

        List<RankingSnapshot> filtered = snapshot.stream()
                .filter(s -> !blockedIds.contains(s.getContentId()))
                .collect(Collectors.toList());

        List<Long> pinTopIds = pinTops.stream().map(RankingOverride::getContentId).collect(Collectors.toList());
        List<RankingSnapshot> tops = new ArrayList<>();
        for (RankingOverride o : pinTops) {
            RankingSnapshot snap = prepareOverrideSnapshot(contentMap.get(o.getContentId()), o);
            tops.add(snap);
        }
        filtered.removeIf(s -> pinTopIds.contains(s.getContentId()));

        List<RankingSnapshot> result = new ArrayList<>(tops);
        result.addAll(filtered);

        pinPositions.sort(Comparator.comparingInt(o -> o.getTargetPosition() == null ? 999 : o.getTargetPosition()));
        for (RankingOverride o : pinPositions) {
            if (o.getTargetPosition() == null) {
                continue;
            }
            RankingSnapshot snap = prepareOverrideSnapshot(contentMap.get(o.getContentId()), o);
            result.removeIf(s -> s.getContentId() != null && s.getContentId().equals(o.getContentId()));
            int idx = Math.min(o.getTargetPosition() - 1, result.size());
            result.add(idx, snap);
        }
        return result;
    }

    private RankingSnapshot prepareOverrideSnapshot(RankingSnapshot existing, RankingOverride override) {
        RankingSnapshot snap = existing == null ? new RankingSnapshot() : existing;
        snap.setContentId(override.getContentId());
        if (snap.getContentType() == null) {
            snap.setContentType(override.getContentType());
        }
        if (snap.getRankType() == null) {
            snap.setRankType(override.getRankType());
        }
        if (snap.getHotScore() == null) {
            snap.setHotScore(normalizeHotScore(BigDecimal.ZERO));
        }
        snap.setManualPinned(true);
        snap.setOverrideType(override.getOverrideType());
        return snap;
    }

    private void normalizeRankPositions(List<RankingSnapshot> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        for (int i = 0; i < snapshots.size(); i++) {
            snapshots.get(i).setRankPosition(i + 1);
        }
    }

    @Override
    public List<RankingSnapshot> adminGetRanking(String contentType, String rankType, int page, int size) {
        return getRanking(contentType, rankType, page, size);
    }

    @Override
    public List<Long> listHistoryVersions(String contentType, String rankType, int page, int size) {
        return snapshotMapper.selectHistoryVersions(contentType, rankType, (page - 1) * size, size);
    }

    @Override
    public List<RankingSnapshot> getSnapshotByVersion(String contentType, String rankType, Long version) {
        List<RankingSnapshot> snapshots = snapshotMapper.selectByVersion(contentType, rankType, version, SNAPSHOT_LIMIT);
        normalizeSnapshotHotScores(snapshots);
        return snapshots;
    }

    @Override
    public void addOverride(RankingOverride override) {
        override.setCreatedAt(LocalDateTime.now());
        override.setUpdatedAt(LocalDateTime.now());
        overrideMapper.insert(override);
    }

    @Override
    public void updateOverride(RankingOverride override) {
        override.setUpdatedAt(LocalDateTime.now());
        overrideMapper.updateById(override);
    }

    @Override
    public void deleteOverride(Long id) {
        overrideMapper.deleteById(id);
    }

    @Override
    public List<RankingOverride> listActiveOverrides(String contentType, String rankType) {
        return overrideMapper.selectActive(contentType, rankType, LocalDateTime.now());
    }

    @Override
    public void manualRecalc(String contentType, String rankType) {
        generateSnapshot(contentType, rankType, System.currentTimeMillis());
    }

    /**
     * 当排名快照尚未生成时的兜底逻辑：直接基于内容与统计表按当前热度公式临时计算一批榜单数据。
     */
    private List<RankingSnapshot> buildFallbackRanking(String contentType, String rankType) {
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        String table = TYPE_TABLE_MAP.get(contentType);
        if (ctNum == null || table == null) {
            log.warn("[Ranking] fallback 未知内容类型: {}", contentType);
            return Collections.emptyList();
        }

        String sql = buildRankingSourceSql(table, ctNum, rankType);
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("[Ranking] fallback 查询失败 type={} rankType={}", contentType, rankType, e);
            return Collections.emptyList();
        }
        if (rows.isEmpty()) {
            return Collections.emptyList();
        }

        List<RankingSnapshot> snapshotList = new ArrayList<>();
        int position = 1;
        for (Map<String, Object> row : rows) {
            RankingSnapshot snap = new RankingSnapshot();
            snap.setContentType(contentType);
            snap.setRankType(rankType);
            snap.setContentId(toLong(row.get("content_id")));
            snap.setHotScore(toBigDecimal(row.get("score")));
            snap.setRankPosition(position++);
            snap.setCalcDate(LocalDate.now());
            snap.setScoreDetail(buildScoreDetailJson(row));
            snapshotList.add(snap);
        }
        return snapshotList;
    }

    private Long toLong(Object val) {
        if (val == null) {
            return 0L;
        }
        if (val instanceof Long) {
            return (Long) val;
        }
        return ((Number) val).longValue();
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return normalizeHotScore(BigDecimal.ZERO);
        }
        if (val instanceof BigDecimal) {
            return normalizeHotScore((BigDecimal) val);
        }
        return normalizeHotScore(new BigDecimal(val.toString()));
    }

    private BigDecimal normalizeHotScore(BigDecimal value) {
        return value.setScale(HOT_SCORE_SCALE, RoundingMode.HALF_UP);
    }

    private void normalizeSnapshotHotScores(List<RankingSnapshot> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        for (RankingSnapshot snapshot : snapshots) {
            BigDecimal score = snapshot.getHotScore() == null ? BigDecimal.ZERO : snapshot.getHotScore();
            snapshot.setHotScore(normalizeHotScore(score));
        }
    }

    private long num(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val == null) {
            return 0L;
        }
        return ((Number) val).longValue();
    }
}
