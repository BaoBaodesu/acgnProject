package com.acgn.service.recommend.impl;

import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.service.recommend.RecommendItemVO;
import com.acgn.service.recommend.RecommendService;
import com.acgn.service.recommend.UserPreferenceService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RecommendServiceImpl implements RecommendService {

    private static final Map<String, Integer> TYPE_NUM_MAP = new HashMap<>();

    static {
        TYPE_NUM_MAP.put("anime", 1);
        TYPE_NUM_MAP.put("comic", 3);
        TYPE_NUM_MAP.put("novel", 4);
        TYPE_NUM_MAP.put("game", 5);
        TYPE_NUM_MAP.put("music", 6);
    }

    private static final int COLD_START_THRESHOLD = 5;
    private static final int LIGHT_USER_THRESHOLD = 20;
    private static final double PERSONAL_W_ACTIVE = 0.6;
    private static final double PERSONAL_W_LIGHT = 0.35;

    @Autowired
    private UserPreferenceService preferenceService;

    @Autowired
    private RankingSnapshotMapper snapshotMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots) {
        List<Map<String, Object>> adminItems = queryAdminItems("recommend", configId);
        List<RecommendItemVO> pinned = new ArrayList<>();
        Map<Long, Double> boostMap = new HashMap<>();

        for (Map<String, Object> item : adminItems) {
            long cid = toLong(item.get("content_id"));
            int ctNum = toInt(item.get("content_type"));
            int isPinned = toInt(item.get("is_pinned"));
            double boost = toDouble(item.get("boost_factor"), 1.0);

            if (isPinned == 1) {
                RecommendItemVO vo = buildAdminVO(item, ctNumToStr(ctNum));
                vo.setManualPinned(true);
                pinned.add(vo);
            } else if (boost > 1.0) {
                boostMap.put(cid, boost);
            }
        }

        int remaining = slots - pinned.size();
        if (remaining <= 0) {
            return pinned.subList(0, Math.min(pinned.size(), slots));
        }

        int actionCnt = userId != null ? preferenceService.countDistinctActions(userId, "anime") : 0;

        List<RecommendItemVO> candidates = new ArrayList<>();
        for (String type : new String[]{"anime", "comic", "novel", "game"}) {
            candidates.addAll(getSnapshotCandidates(type, remaining * 3));
        }

        Set<Long> pinnedIds = pinned.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
        candidates.removeIf(c -> pinnedIds.contains(c.getContentId()));

        boolean personalized = userId != null && actionCnt >= COLD_START_THRESHOLD;
        double personalW = actionCnt >= LIGHT_USER_THRESHOLD ? PERSONAL_W_ACTIVE : PERSONAL_W_LIGHT;
        double hotW = 1.0 - personalW;
        double maxHot = candidates.stream()
                .mapToDouble(c -> c.getHotScore() != null ? c.getHotScore().doubleValue() : 0)
                .max().orElse(1.0);
        if (maxHot == 0) {
            maxHot = 1.0;
        }

        for (RecommendItemVO c : candidates) {
            double hotNorm = (c.getHotScore() != null ? c.getHotScore().doubleValue() : 0) / maxHot;
            double finalScore = hotNorm;
            if (personalized) {
                double personalScore = calcPersonalScore(c.getContentId(), c.getContentType(), userId);
                finalScore = personalScore * personalW + hotNorm * hotW;
            }
            double boost = boostMap.getOrDefault(c.getContentId(), 1.0);
            if (boost > 1.0) {
                finalScore *= boost;
                c.setBoosted(true);
            }
            c.setFinalScore(finalScore);
        }
        candidates.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());

        List<RecommendItemVO> result = new ArrayList<>(pinned);
        int take = Math.min(remaining, candidates.size());
        result.addAll(candidates.subList(0, take));
        return result;
    }

    @Override
    public List<RecommendItemVO> getHotSection(String contentType, String sectionKey, Long configId, int slots) {
        List<Map<String, Object>> adminItems = queryAdminItems(sectionKey, configId);
        List<RecommendItemVO> pinned = new ArrayList<>();
        for (Map<String, Object> item : adminItems) {
            if (toInt(item.get("is_pinned")) == 1) {
                RecommendItemVO vo = buildAdminVO(item, contentType);
                vo.setManualPinned(true);
                pinned.add(vo);
            }
        }

        int remaining = slots - pinned.size();
        if (remaining <= 0) {
            return pinned.subList(0, Math.min(pinned.size(), slots));
        }

        Set<Long> pinnedIds = pinned.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
        List<RecommendItemVO> hotItems = getSnapshotCandidates(contentType, remaining * 2);
        hotItems.removeIf(c -> pinnedIds.contains(c.getContentId()));

        List<RecommendItemVO> result = new ArrayList<>(pinned);
        result.addAll(hotItems.subList(0, Math.min(remaining, hotItems.size())));
        return result;
    }

    @Override
    public List<RecommendItemVO> getRelatedAnime(Long animeId, Long userId, int limit) {
        int ctNum = TYPE_NUM_MAP.get("anime");
        List<Long> currentTags = getContentTags(animeId, ctNum);
        if (currentTags.isEmpty()) {
            return getSnapshotCandidates("anime", limit);
        }

        String recallSql = "SELECT ct.content_id, COUNT(*) AS overlap"
                + " FROM content_tag ct"
                + " JOIN content c ON c.id = ct.content_id"
                + " WHERE ct.content_type = " + ctNum
                + " AND ct.tag_id IN (" + joinIds(currentTags) + ")"
                + " AND ct.content_id != " + animeId
                + " AND c.status = 1 AND c.is_deleted = 0"
                + " GROUP BY ct.content_id"
                + " ORDER BY overlap DESC"
                + " LIMIT " + (limit * 5);
        List<Map<String, Object>> recalled = jdbcTemplate.queryForList(recallSql);
        if (recalled.isEmpty()) {
            return getSnapshotCandidates("anime", limit);
        }

        List<Long> recalledIds = recalled.stream().map(r -> toLong(r.get("content_id"))).collect(Collectors.toList());
        Map<Long, Double> hotMap = getHotScoreMap("anime", recalledIds);
        double maxHot = hotMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double maxOverlap = recalled.stream().mapToDouble(r -> toDouble(r.get("overlap"), 0)).max().orElse(1.0);
        if (maxHot == 0) maxHot = 1.0;
        if (maxOverlap == 0) maxOverlap = 1.0;

        Map<Long, Double> prefMap = Collections.emptyMap();
        boolean hasPersonal = false;
        if (userId != null && preferenceService.countDistinctActions(userId, "anime") >= COLD_START_THRESHOLD) {
            prefMap = preferenceService.getPreferenceMap(userId, "anime");
            hasPersonal = !prefMap.isEmpty();
        }

        List<RecommendItemVO> candidates = new ArrayList<>();
        for (Map<String, Object> row : recalled) {
            Long cid = toLong(row.get("content_id"));
            double overlap = toDouble(row.get("overlap"), 0) / maxOverlap;
            double hotNorm = hotMap.getOrDefault(cid, 0.0) / maxHot;
            double personalScore = hasPersonal ? calcPersonalScoreByPref(cid, ctNum, prefMap) : 0.0;
            double finalScore = hasPersonal ? overlap * 0.7 + personalScore * 0.3 : overlap * 0.8 + hotNorm * 0.2;

            RecommendItemVO vo = buildVOFromContentId(cid, "anime");
            vo.setFinalScore(finalScore);
            vo.setHotScore(BigDecimal.valueOf(hotMap.getOrDefault(cid, 0.0)));
            candidates.add(vo);
        }
        candidates.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());

        List<RecommendItemVO> result = new ArrayList<>(candidates.subList(0, Math.min(limit, candidates.size())));
        if (result.size() < limit) {
            Set<Long> resultIds = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            resultIds.add(animeId);
            List<RecommendItemVO> hot = getSnapshotCandidates("anime", limit * 2);
            for (RecommendItemVO h : hot) {
                if (!resultIds.contains(h.getContentId())) {
                    result.add(h);
                    if (result.size() >= limit) {
                        break;
                    }
                }
            }
        }
        return result.subList(0, Math.min(limit, result.size()));
    }

    @Override
    public List<RecommendItemVO> getRelatedComic(Long comicId, Long userId, int limit) {
        int ctNum = TYPE_NUM_MAP.get("comic");
        List<Long> currentTags = getContentTags(comicId, ctNum);
        if (currentTags.isEmpty()) {
            return getSnapshotCandidates("comic", limit);
        }

        String recallSql = "SELECT ct.content_id, COUNT(*) AS overlap"
                + " FROM content_tag ct"
                + " JOIN content c ON c.id = ct.content_id"
                + " WHERE ct.content_type = " + ctNum
                + " AND ct.tag_id IN (" + joinIds(currentTags) + ")"
                + " AND ct.content_id != " + comicId
                + " AND c.status = 1 AND c.is_deleted = 0"
                + " GROUP BY ct.content_id"
                + " ORDER BY overlap DESC"
                + " LIMIT " + (limit * 5);
        List<Map<String, Object>> recalled = jdbcTemplate.queryForList(recallSql);
        if (recalled.isEmpty()) {
            return getSnapshotCandidates("comic", limit);
        }

        List<Long> recalledIds = recalled.stream().map(r -> toLong(r.get("content_id"))).collect(Collectors.toList());
        Map<Long, Double> hotMap = getHotScoreMap("comic", recalledIds);
        double maxHot = hotMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double maxOverlap = recalled.stream().mapToDouble(r -> toDouble(r.get("overlap"), 0)).max().orElse(1.0);
        if (maxHot == 0) maxHot = 1.0;
        if (maxOverlap == 0) maxOverlap = 1.0;

        Map<Long, Double> prefMap = Collections.emptyMap();
        boolean hasPersonal = false;
        if (userId != null && preferenceService.countDistinctActions(userId, "comic") >= COLD_START_THRESHOLD) {
            prefMap = preferenceService.getPreferenceMap(userId, "comic");
            hasPersonal = !prefMap.isEmpty();
        }

        List<RecommendItemVO> candidates = new ArrayList<>();
        for (Map<String, Object> row : recalled) {
            Long cid = toLong(row.get("content_id"));
            double overlap = toDouble(row.get("overlap"), 0) / maxOverlap;
            double hotNorm = hotMap.getOrDefault(cid, 0.0) / maxHot;
            double personal = hasPersonal ? calcPersonalScoreByPref(cid, ctNum, prefMap) : 0.0;
            double finalScore = hasPersonal ? overlap * 0.7 + personal * 0.3 : overlap * 0.8 + hotNorm * 0.2;
            RecommendItemVO vo = buildVOFromContentId(cid, "comic");
            vo.setFinalScore(finalScore);
            candidates.add(vo);
        }
        candidates.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());

        List<RecommendItemVO> result = new ArrayList<>(candidates.subList(0, Math.min(limit, candidates.size())));
        if (result.size() < limit) {
            Set<Long> seen = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            seen.add(comicId);
            for (RecommendItemVO h : getSnapshotCandidates("comic", limit * 2)) {
                if (!seen.contains(h.getContentId())) {
                    result.add(h);
                    seen.add(h.getContentId());
                }
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result.subList(0, Math.min(limit, result.size()));
    }

    @Override
    public List<RecommendItemVO> getRelatedNovel(Long novelId, Long userId, int limit) {
        int ctNum = TYPE_NUM_MAP.get("novel");
        String infoSql = "SELECT author, category FROM novel WHERE id = ? AND is_deleted = 0";
        List<Map<String, Object>> infoList = jdbcTemplate.queryForList(infoSql, novelId);
        if (infoList.isEmpty()) {
            return getSnapshotCandidates("novel", limit);
        }
        String author = (String) infoList.get(0).get("author");
        String category = (String) infoList.get(0).get("category");

        List<RecommendItemVO> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        seen.add(novelId);

        if (author != null && !author.isEmpty()) {
            String authorSql = "SELECT n.id FROM novel n"
                    + " JOIN content c ON c.id = n.id"
                    + " WHERE n.author = ? AND n.id != ? AND n.is_deleted = 0 AND c.status = 1"
                    + " ORDER BY c.update_time DESC LIMIT 2";
            List<Map<String, Object>> authorRows = jdbcTemplate.queryForList(authorSql, author, novelId);
            for (Map<String, Object> row : authorRows) {
                Long cid = toLong(row.get("id"));
                if (seen.add(cid)) {
                    RecommendItemVO vo = buildVOFromContentId(cid, "novel");
                    vo.setFinalScore(999.0);
                    result.add(vo);
                }
            }
        }

        int remaining = limit - result.size();
        if (remaining <= 0) {
            return result.subList(0, limit);
        }

        List<Long> currentTags = getContentTags(novelId, ctNum);
        List<Map<String, Object>> sameCatRows = Collections.emptyList();
        if (category != null && !category.isEmpty()) {
            String catSql = "SELECT n.id, c.update_time FROM novel n"
                    + " JOIN content c ON c.id = n.id"
                    + " WHERE n.category = ? AND n.id != ? AND n.is_deleted = 0 AND c.status = 1"
                    + " ORDER BY c.update_time DESC LIMIT " + (remaining * 5);
            sameCatRows = jdbcTemplate.queryForList(catSql, category, novelId);
        }

        if (!sameCatRows.isEmpty() && !currentTags.isEmpty()) {
            List<Long> catIds = sameCatRows.stream().map(r -> toLong(r.get("id"))).collect(Collectors.toList());
            Map<Long, Double> hotMap = getHotScoreMap("novel", catIds);
            double maxHot = hotMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
            if (maxHot == 0) {
                maxHot = 1.0;
            }

            for (Map<String, Object> row : sameCatRows) {
                Long cid = toLong(row.get("id"));
                if (!seen.add(cid)) {
                    continue;
                }
                List<Long> cTags = getContentTags(cid, ctNum);
                long overlap = currentTags.stream().filter(cTags::contains).count();
                double hotNorm = hotMap.getOrDefault(cid, 0.0) / maxHot;
                double score = overlap * 0.6 + hotNorm * 0.4;
                RecommendItemVO vo = buildVOFromContentId(cid, "novel");
                vo.setFinalScore(score);
                result.add(vo);
            }
            result.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());
            if (result.size() > limit) {
                result = new ArrayList<>(result.subList(0, limit));
            }
        }

        if (result.size() < limit) {
            Set<Long> seenFinal = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            seenFinal.add(novelId);
            for (RecommendItemVO h : getSnapshotCandidates("novel", limit * 2)) {
                if (!seenFinal.contains(h.getContentId())) {
                    result.add(h);
                    seenFinal.add(h.getContentId());
                }
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result.subList(0, Math.min(limit, result.size()));
    }

    @Override
    public List<RecommendItemVO> getRelatedGame(Long gameId, Long userId, int limit) {
        int ctNum = TYPE_NUM_MAP.get("game");
        String platSql = "SELECT platform_id FROM game_platform_map WHERE game_id = ?";
        List<Long> currentPlatforms = jdbcTemplate.queryForList(platSql, Long.class, gameId);

        List<Map<String, Object>> recalled = new ArrayList<>();
        if (!currentPlatforms.isEmpty()) {
            String recallSql = "SELECT game_id, COUNT(*) AS platform_overlap"
                    + " FROM game_platform_map"
                    + " WHERE platform_id IN (" + joinIds(currentPlatforms) + ")"
                    + " AND game_id != " + gameId
                    + " GROUP BY game_id"
                    + " ORDER BY platform_overlap DESC"
                    + " LIMIT " + (limit * 5);
            recalled = jdbcTemplate.queryForList(recallSql);
        }

        if (recalled.isEmpty()) {
            List<Long> currentTags = getContentTags(gameId, ctNum);
            if (!currentTags.isEmpty()) {
                String tagRecallSql = "SELECT ct.content_id AS game_id, COUNT(*) AS platform_overlap"
                        + " FROM content_tag ct"
                        + " JOIN content c ON c.id = ct.content_id"
                        + " WHERE ct.content_type = " + ctNum
                        + " AND ct.tag_id IN (" + joinIds(currentTags) + ")"
                        + " AND ct.content_id != " + gameId
                        + " AND c.status = 1 AND c.is_deleted = 0"
                        + " GROUP BY ct.content_id"
                        + " ORDER BY platform_overlap DESC LIMIT " + (limit * 5);
                recalled = jdbcTemplate.queryForList(tagRecallSql);
            }
        }
        if (recalled.isEmpty()) {
            return getSnapshotCandidates("game", limit);
        }

        List<Long> recalledIds = recalled.stream().map(r -> toLong(r.get("game_id"))).collect(Collectors.toList());
        Map<Long, Double> hotMap = getHotScoreMap("game", recalledIds);
        double maxHot = hotMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double maxPlatform = recalled.stream().mapToDouble(r -> toDouble(r.get("platform_overlap"), 0)).max().orElse(1.0);
        if (maxHot == 0) maxHot = 1.0;
        if (maxPlatform == 0) maxPlatform = 1.0;

        List<Long> currentTags = getContentTags(gameId, ctNum);
        List<RecommendItemVO> candidates = new ArrayList<>();
        for (Map<String, Object> row : recalled) {
            Long cid = toLong(row.get("game_id"));
            double platNorm = toDouble(row.get("platform_overlap"), 0) / maxPlatform;
            double hotNorm = hotMap.getOrDefault(cid, 0.0) / maxHot;
            List<Long> cTags = getContentTags(cid, ctNum);
            double tagOverlap = !currentTags.isEmpty()
                    ? (double) currentTags.stream().filter(cTags::contains).count() / currentTags.size()
                    : 0.0;

            double finalScore = platNorm * 0.5 + tagOverlap * 0.3 + hotNorm * 0.2;
            RecommendItemVO vo = buildVOFromContentId(cid, "game");
            vo.setFinalScore(finalScore);
            candidates.add(vo);
        }
        candidates.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());

        List<RecommendItemVO> result = new ArrayList<>(candidates.subList(0, Math.min(limit, candidates.size())));
        if (result.size() < limit) {
            Set<Long> seen = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            seen.add(gameId);
            for (RecommendItemVO h : getSnapshotCandidates("game", limit * 2)) {
                if (!seen.contains(h.getContentId())) {
                    result.add(h);
                }
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result.subList(0, Math.min(limit, result.size()));
    }

    private double calcPersonalScore(Long contentId, String contentType, Long userId) {
        if (userId == null) {
            return 0.0;
        }
        Map<Long, Double> prefMap = preferenceService.getPreferenceMap(userId, contentType);
        if (prefMap.isEmpty()) {
            return 0.0;
        }
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        if (ctNum == null) {
            return 0.0;
        }
        return calcPersonalScoreByPref(contentId, ctNum, prefMap);
    }

    private double calcPersonalScoreByPref(Long contentId, int ctNum, Map<Long, Double> prefMap) {
        List<Long> tags = getContentTags(contentId, ctNum);
        return tags.stream().mapToDouble(t -> prefMap.getOrDefault(t, 0.0)).sum();
    }

    private List<Long> getContentTags(Long contentId, int ctNum) {
        String sql = "SELECT tag_id FROM content_tag WHERE content_id = ? AND content_type = ?";
        return jdbcTemplate.queryForList(sql, Long.class, contentId, ctNum);
    }

    private List<RecommendItemVO> getSnapshotCandidates(String contentType, int limit) {
        Long latestVersion = snapshotMapper.selectLatestVersion(contentType, "weekly");
        if (latestVersion == null) {
            return Collections.emptyList();
        }

        List<RankingSnapshot> snapshots = snapshotMapper.selectByVersion(contentType, "weekly", latestVersion, limit);
        List<RecommendItemVO> list = new ArrayList<>();
        for (RankingSnapshot s : snapshots) {
            RecommendItemVO vo = new RecommendItemVO();
            vo.setContentId(s.getContentId());
            vo.setContentType(contentType);
            vo.setTitle(s.getTitle());
            vo.setCoverUrl(s.getCoverUrl());
            vo.setHotScore(s.getHotScore());
            vo.setFinalScore(s.getHotScore() != null ? s.getHotScore().doubleValue() : 0.0);
            list.add(vo);
        }
        return list;
    }

    private Map<Long, Double> getHotScoreMap(String contentType, List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Long latestVersion = snapshotMapper.selectLatestVersion(contentType, "weekly");
        if (latestVersion == null) {
            return Collections.emptyMap();
        }

        List<RankingSnapshot> snapshots = snapshotMapper.selectByVersion(contentType, "weekly", latestVersion, 100);
        Set<Long> idSet = new HashSet<>(contentIds);
        Map<Long, Double> map = new HashMap<>();
        for (RankingSnapshot s : snapshots) {
            if (idSet.contains(s.getContentId()) && s.getHotScore() != null) {
                map.put(s.getContentId(), s.getHotScore().doubleValue());
            }
        }
        return map;
    }

    private List<Map<String, Object>> queryAdminItems(String sectionKey, Long configId) {
        String sql = "SELECT content_id, content_type, is_pinned, sort_order, enabled,"
                + " boost_factor, reason_text, badge_text, custom_title, custom_cover_url"
                + " FROM home_recommendation_item"
                + " WHERE section_key = ? AND config_id = ? AND enabled = 1"
                + " AND (start_time IS NULL OR start_time <= NOW())"
                + " AND (end_time IS NULL OR end_time > NOW())"
                + " ORDER BY is_pinned DESC, sort_order ASC";
        return jdbcTemplate.queryForList(sql, sectionKey, configId);
    }

    private RecommendItemVO buildAdminVO(Map<String, Object> item, String contentType) {
        Long cid = toLong(item.get("content_id"));
        String customTitle = (String) item.get("custom_title");
        String customCover = (String) item.get("custom_cover_url");

        RecommendItemVO vo = buildVOFromContentId(cid, contentType);
        if (customTitle != null && !customTitle.isEmpty()) {
            vo.setTitle(customTitle);
        }
        if (customCover != null && !customCover.isEmpty()) {
            vo.setCoverUrl(customCover);
        }
        vo.setReasonText((String) item.get("reason_text"));
        vo.setBadgeText((String) item.get("badge_text"));
        vo.setHotScore(BigDecimal.ZERO);
        vo.setFinalScore(9999.0);
        return vo;
    }

    private RecommendItemVO buildVOFromContentId(Long contentId, String contentType) {
        String sql = "SELECT title, cover_url FROM content WHERE id = ? AND is_deleted = 0";
        RecommendItemVO vo = new RecommendItemVO();
        vo.setContentId(contentId);
        vo.setContentType(contentType);
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(sql, contentId);
            vo.setTitle((String) row.get("title"));
            vo.setCoverUrl((String) row.get("cover_url"));
        } catch (Exception ignored) {
            log.debug("构建推荐条目缺少内容详情 contentId={}", contentId);
        }
        return vo;
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private String ctNumToStr(int ctNum) {
        switch (ctNum) {
            case 1:
                return "anime";
            case 3:
                return "comic";
            case 4:
                return "novel";
            case 5:
                return "game";
            case 6:
                return "music";
            default:
                return "anime";
        }
    }

    private Long toLong(Object v) {
        if (v == null) {
            return 0L;
        }
        if (v instanceof Long) {
            return (Long) v;
        }
        return ((Number) v).longValue();
    }

    private int toInt(Object v) {
        if (v == null) {
            return 0;
        }
        return ((Number) v).intValue();
    }

    private double toDouble(Object v, double def) {
        if (v == null) {
            return def;
        }
        if (v instanceof BigDecimal) {
            return ((BigDecimal) v).doubleValue();
        }
        return ((Number) v).doubleValue();
    }
}
