package com.acgn.service.recommend.impl;

import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.service.recommend.BanditStrategyService;
import com.acgn.service.recommend.RecommendItemVO;
import com.acgn.service.recommend.RecommendService;
import com.acgn.service.recommend.UserPreferenceService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RecommendServiceImpl implements RecommendService {
    private static final double FRESH_CONTENT_SCORE = 0.35;
    private static final String SOURCE_MANUAL = "manual";
    private static final String SOURCE_GENERATED = "generated";
    private static final int DEFAULT_LOW_DATA_THRESHOLD = 16;
    private static final double DEFAULT_HOT_WEIGHT = 0.75;
    private static final double DEFAULT_FRESH_WEIGHT = 0.25;
    private static final double DEFAULT_EXPLORE_RATIO = 0.1;
    private static final double RECOMMEND_DEFAULT_EXPLORE_RATIO = 0.2;

    private static final Map<String, Integer> TYPE_NUM_MAP = new HashMap<>();

    static {
        TYPE_NUM_MAP.put("anime", 1);
        TYPE_NUM_MAP.put("comic", 3);
        TYPE_NUM_MAP.put("novel", 4);
        TYPE_NUM_MAP.put("game", 5);
        TYPE_NUM_MAP.put("music", 6);
    }

    private static final double ADMIN_BOOST_FACTOR = 2.0;

    @Value("${recommend.cold-start-threshold:5}")
    private int coldStartThreshold;

    @Value("${recommend.light-user-threshold:20}")
    private int lightUserThreshold;

    @Value("${recommend.personal-weight.active:0.6}")
    private double personalWeightActive;

    @Value("${recommend.personal-weight.light:0.35}")
    private double personalWeightLight;

    @Autowired
    private UserPreferenceService preferenceService;

    @Autowired
    private RankingSnapshotMapper snapshotMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BanditStrategyService banditStrategyService;

    @Autowired
    private ObjectMapper objectMapper;

    private final Random random = new Random();

    private static final String[] RECOMMEND_TYPES = new String[]{"anime", "comic", "novel", "game"};
    /** 类型优先级用于填充剩余槽位：番剧 > 漫画 > 轻小说 > 游戏 */
    private static final double TYPE_PRIORITY_OFFSET = 0.001;
    private static final Map<String, Integer> TYPE_PRIORITY_ORDER = new HashMap<>();
    static {
        TYPE_PRIORITY_ORDER.put("anime", 4);
        TYPE_PRIORITY_ORDER.put("comic", 3);
        TYPE_PRIORITY_ORDER.put("novel", 2);
        TYPE_PRIORITY_ORDER.put("game", 1);
    }

    @Override
    public List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots) {
        Map<String, Integer> defaultMins = new HashMap<>();
        defaultMins.put("anime", 2);
        defaultMins.put("comic", 2);
        defaultMins.put("novel", 2);
        defaultMins.put("game", 2);
        return getRecommendSection(userId, configId, slots, defaultMins, Collections.emptySet(), null);
    }

    @Override
    public List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots, Map<String, Integer> typeMinimums) {
        return getRecommendSection(userId, configId, slots, typeMinimums, Collections.emptySet(), null);
    }

    @Override
    public List<RecommendItemVO> getRecommendSection(Long userId,
                                                     Long configId,
                                                     int slots,
                                                     Map<String, Integer> typeMinimums,
                                                     Set<Long> excludeRecommendIds,
                                                     Long recommendNonce) {
        SectionDisplayPolicy displayPolicy = resolveSectionDisplayPolicy(configId, "recommend");
        if (!displayPolicy.isExploreRatioCustomized()) {
            displayPolicy.setExploreRatio(RECOMMEND_DEFAULT_EXPLORE_RATIO);
        }
        List<RecommendItemVO> pinnedCandidates = new ArrayList<>();
        Set<Long> adminIds = new HashSet<>();
        List<Map<String, Object>> adminItems = queryAdminItems("recommend", configId);
        for (Map<String, Object> item : adminItems) {
            long cid = toLong(item.get("content_id"));
            int ctNum = toInt(item.get("content_type"));
            RecommendItemVO vo = buildAdminVO(item, ctNumToStr(ctNum));
            vo.setSlotType("main");
            vo.setStrategyId("admin_selected");
            vo.setBoosted(true);
            vo.setFinalScore(ADMIN_BOOST_FACTOR);
            vo.setSourceType(SOURCE_MANUAL);
            vo.setManualPinned(true);
            pinnedCandidates.add(vo);
            adminIds.add(cid);
        }

        Map<String, Integer> mins = typeMinimums != null ? new HashMap<>(typeMinimums) : new HashMap<>();
        for (String t : RECOMMEND_TYPES) {
            mins.putIfAbsent(t, 2);
        }
        Map<String, List<RecommendItemVO>> pinnedByType = groupByContentType(pinnedCandidates);
        Map<String, Integer> adjustedMins = smartAdjustMinimums(userId, mins, pinnedByType, slots);

        Set<Long> externalExcluded = excludeRecommendIds == null ? Collections.emptySet() : excludeRecommendIds;
        Set<Long> usedIds = new HashSet<>(adminIds);
        usedIds.addAll(externalExcluded);
        List<RecommendItemVO> result = new ArrayList<>(pinnedCandidates);

        int actionCnt = 0;
        if (userId != null) {
            for (String type : RECOMMEND_TYPES) {
                actionCnt += preferenceService.countDistinctActions(userId, type);
            }
        }
        boolean personalized = userId != null && actionCnt >= coldStartThreshold;
        double personalW = clamp01(displayPolicy.getPersonalWeight());
        if (personalW <= 0) {
            personalW = clamp01(actionCnt >= lightUserThreshold ? personalWeightActive : personalWeightLight);
        }

        for (String type : RECOMMEND_TYPES) {
            int pinnedCount = pinnedByType.getOrDefault(type, Collections.emptyList()).size();
            int need = Math.max(0, adjustedMins.getOrDefault(type, 0) - pinnedCount);
            if (need <= 0) {
                continue;
            }
            List<RecommendItemVO> typeCandidates = getScoredCandidatesForType(type, slots * 2, usedIds, userId, displayPolicy, personalW, personalized);
            int take = Math.min(need, typeCandidates.size());
            for (int i = 0; i < take; i++) {
                RecommendItemVO c = typeCandidates.get(i);
                result.add(c);
                if (c.getContentId() != null) {
                    usedIds.add(c.getContentId());
                }
            }
        }

        int remainSlots = Math.max(0, slots - result.size());
        if (remainSlots > 0) {
            List<RecommendItemVO> allRemaining = new ArrayList<>();
            for (String type : RECOMMEND_TYPES) {
                List<RecommendItemVO> typeCandidates = getScoredCandidatesForType(type, slots * 2, usedIds, userId, displayPolicy, personalW, personalized);
                int order = TYPE_PRIORITY_ORDER.getOrDefault(type, 0);
                for (RecommendItemVO c : typeCandidates) {
                    double priorityScore = (c.getFinalScore() != null ? c.getFinalScore() : 0) + order * TYPE_PRIORITY_OFFSET;
                    c.setFinalScore(priorityScore);
                    allRemaining.add(c);
                }
            }
            allRemaining = deduplicateByContentId(allRemaining);
            allRemaining.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());
            for (int i = 0; i < Math.min(remainSlots, allRemaining.size()); i++) {
                RecommendItemVO c = allRemaining.get(i);
                result.add(c);
                if (c.getContentId() != null) {
                    usedIds.add(c.getContentId());
                }
            }
        }

        int safeSlots = Math.max(0, slots);
        if (safeSlots == 0) {
            return Collections.emptyList();
        }
        if (result.size() > safeSlots) {
            result = new ArrayList<>(result.subList(0, safeSlots));
        }

        List<RecommendItemVO> pinnedPart = result.stream()
                .filter(item -> item != null && Boolean.TRUE.equals(item.getManualPinned()))
                .collect(Collectors.toList());
        List<RecommendItemVO> generatedPart = result.stream()
                .filter(item -> item != null && !Boolean.TRUE.equals(item.getManualPinned()))
                .collect(Collectors.toList());

        if (!externalExcluded.isEmpty()) {
            generatedPart.removeIf(item -> item.getContentId() != null && externalExcluded.contains(item.getContentId()));
        }

        if (recommendNonce != null && generatedPart.size() > 1) {
            Collections.shuffle(generatedPart, new Random(recommendNonce));
        }

        int pinnedKeep = Math.min(safeSlots, pinnedPart.size());
        List<RecommendItemVO> finalResult = new ArrayList<>();
        if (pinnedKeep > 0) {
            finalResult.addAll(pinnedPart.subList(0, pinnedKeep));
        }
        int generatedSlots = safeSlots - finalResult.size();
        if (generatedSlots > 0) {
            List<RecommendItemVO> baseGenerated = new ArrayList<>(
                    generatedPart.subList(0, Math.min(generatedSlots, generatedPart.size()))
            );
            Set<Long> exploreExcludeIds = new HashSet<>(externalExcluded);
            exploreExcludeIds.addAll(finalResult.stream()
                    .map(RecommendItemVO::getContentId)
                    .filter(id -> id != null && id > 0)
                    .collect(Collectors.toSet()));
            List<RecommendItemVO> diversified = injectExploreSlots(
                    null, baseGenerated, generatedSlots, exploreExcludeIds, displayPolicy);
            finalResult.addAll(diversified);
        }

        if (finalResult.size() > safeSlots) {
            return new ArrayList<>(finalResult.subList(0, safeSlots));
        }
        return finalResult;
    }

    private Map<String, List<RecommendItemVO>> groupByContentType(List<RecommendItemVO> list) {
        Map<String, List<RecommendItemVO>> map = new HashMap<>();
        for (RecommendItemVO vo : list) {
            String type = vo.getContentType();
            if (type == null) {
                type = "anime";
            }
            map.computeIfAbsent(type, k -> new ArrayList<>()).add(vo);
        }
        return map;
    }

    /** 当管理端上架 + 保底总数超过 slots 时，按用户兴趣从低到高缩减各类型 min。 */
    private Map<String, Integer> smartAdjustMinimums(Long userId, Map<String, Integer> typeMinimums,
                                                     Map<String, List<RecommendItemVO>> pinnedByType, int slots) {
        int pinnedTotal = pinnedByType.values().stream().mapToInt(List::size).sum();
        int minsSum = 0;
        for (String t : RECOMMEND_TYPES) {
            minsSum += typeMinimums.getOrDefault(t, 0);
        }
        if (pinnedTotal + minsSum <= slots) {
            return new HashMap<>(typeMinimums);
        }
        Map<String, Integer> adjusted = new HashMap<>(typeMinimums);
        List<String> reduceOrder;
        if (userId != null) {
            List<String> typesByInterest = new ArrayList<>(Arrays.asList(RECOMMEND_TYPES));
            typesByInterest.sort(Comparator.comparingInt(t -> preferenceService.countDistinctActions(userId, t)));
            reduceOrder = typesByInterest;
        } else {
            reduceOrder = Arrays.asList("game", "novel", "comic", "anime");
        }
        int targetTotal = slots - pinnedTotal;
        if (targetTotal <= 0) {
            for (String t : RECOMMEND_TYPES) {
                adjusted.put(t, 0);
            }
            return adjusted;
        }
        for (String type : reduceOrder) {
            int current = adjusted.values().stream().mapToInt(Integer::intValue).sum();
            if (current <= targetTotal) {
                break;
            }
            int minVal = adjusted.getOrDefault(type, 0);
            if (minVal <= 0) {
                continue;
            }
            int deduct = Math.min(minVal, current - targetTotal);
            adjusted.put(type, Math.max(0, minVal - deduct));
        }
        return adjusted;
    }

    private List<RecommendItemVO> getScoredCandidatesForType(String contentType, int limit, Set<Long> excludeIds,
                                                            Long userId, SectionDisplayPolicy displayPolicy,
                                                            double personalW, boolean personalized) {
        List<RecommendItemVO> raw = getSnapshotCandidates(contentType, limit);
        raw.removeIf(c -> c.getContentId() != null && excludeIds.contains(c.getContentId()));
        for (RecommendItemVO c : raw) {
            double finalScore = scoreByPolicy(c, displayPolicy);
            if (personalized && userId != null) {
                double personalScore = calcPersonalScore(c.getContentId(), c.getContentType(), userId);
                finalScore = personalScore * personalW + finalScore * (1.0 - personalW);
            }
            c.setFinalScore(finalScore);
            c.setSlotType("main");
            c.setStrategyId(personalized ? "hot_personalized" : "hot");
            c.setSourceType(SOURCE_GENERATED);
            c.setManualPinned(false);
        }
        raw.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());
        return raw;
    }

    @Override
    public List<RecommendItemVO> getHotSection(String contentType, String sectionKey, Long configId, int slots) {
        SectionDisplayPolicy displayPolicy = resolveSectionDisplayPolicy(configId, sectionKey);
        List<Map<String, Object>> adminItems = queryAdminItems(sectionKey, configId);
        List<RecommendItemVO> pinnedCandidates = new ArrayList<>();
        Set<Long> adminIds = new HashSet<>();

        for (Map<String, Object> item : adminItems) {
            RecommendItemVO vo = buildAdminVO(item, contentType);
            vo.setSlotType("main");
            vo.setStrategyId("admin_selected");
            vo.setBoosted(true);
            vo.setFinalScore(ADMIN_BOOST_FACTOR);
            vo.setSourceType(SOURCE_MANUAL);
            vo.setManualPinned(true);
            pinnedCandidates.add(vo);
            adminIds.add(toLong(item.get("content_id")));
        }

        List<RecommendItemVO> hotItems = getSnapshotCandidates(contentType, slots * 2);
        hotItems.removeIf(c -> adminIds.contains(c.getContentId()));
        hotItems = deduplicateByContentId(hotItems);
        for (RecommendItemVO item : hotItems) {
            item.setFinalScore(scoreByPolicy(item, displayPolicy));
            item.setSlotType("main");
            item.setStrategyId("hot");
            item.setSourceType(SOURCE_GENERATED);
            item.setManualPinned(false);
        }
        hotItems.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());
        return composeSectionWithPinned(contentType, slots, displayPolicy, pinnedCandidates, hotItems);
    }

    private List<RecommendItemVO> composeSectionWithPinned(String contentType,
                                                           int slots,
                                                           SectionDisplayPolicy displayPolicy,
                                                           List<RecommendItemVO> pinnedCandidates,
                                                           List<RecommendItemVO> rankedCandidates) {
        List<RecommendItemVO> pinned = pinnedCandidates == null ? new ArrayList<>() : new ArrayList<>(pinnedCandidates);
        List<RecommendItemVO> generated = rankedCandidates == null ? new ArrayList<>() : new ArrayList<>(rankedCandidates);
        Set<Long> pinnedIds = pinned.stream()
                .map(RecommendItemVO::getContentId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        generated.removeIf(item -> pinnedIds.contains(item.getContentId()));

        List<RecommendItemVO> merged = new ArrayList<>(pinned);
        merged.addAll(generated);
        if (shouldShowAllCandidates(displayPolicy, contentType, merged.size())) {
            return merged;
        }

        int safeSlots = Math.max(slots, 0);
        if (safeSlots == 0) {
            return Collections.emptyList();
        }

        List<RecommendItemVO> result = new ArrayList<>();
        int pinnedKeep = Math.min(safeSlots, pinned.size());
        if (pinnedKeep > 0) {
            result.addAll(pinned.subList(0, pinnedKeep));
        }
        int remainSlots = safeSlots - result.size();
        if (remainSlots <= 0) {
            return result;
        }

        List<RecommendItemVO> base = new ArrayList<>(generated.subList(0, Math.min(remainSlots, generated.size())));
        Set<Long> externalExcludeIds = result.stream()
                .map(RecommendItemVO::getContentId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        List<RecommendItemVO> mergedGenerated = injectExploreSlots(contentType, base, remainSlots, externalExcludeIds, displayPolicy);
        result.addAll(mergedGenerated);
        if (result.size() > safeSlots) {
            return new ArrayList<>(result.subList(0, safeSlots));
        }
        return result;
    }

    private double scoreByPolicy(RecommendItemVO item, SectionDisplayPolicy policy) {
        double hotNorm = normalizeHotScore(item);
        double freshNorm = normalizeFreshnessScore(item);
        double hotWeight = policy != null && policy.getHotWeight() > 0 ? policy.getHotWeight() : DEFAULT_HOT_WEIGHT;
        double freshWeight = policy != null && policy.getFreshWeight() > 0 ? policy.getFreshWeight() : DEFAULT_FRESH_WEIGHT;
        double sum = hotWeight + freshWeight;
        if (sum <= 0) {
            hotWeight = DEFAULT_HOT_WEIGHT;
            freshWeight = DEFAULT_FRESH_WEIGHT;
            sum = hotWeight + freshWeight;
        }
        return (hotNorm * hotWeight + freshNorm * freshWeight) / sum;
    }

    private double normalizeHotScore(RecommendItemVO item) {
        if (item == null || item.getHotScore() == null) {
            return 0.0;
        }
        double score = item.getHotScore().doubleValue();
        if (score <= 0) {
            return 0.0;
        }
        return score / (score + 100.0);
    }

    private double normalizeFreshnessScore(RecommendItemVO item) {
        if (item == null || item.getFreshnessScore() == null) {
            return 0.0;
        }
        double freshness = item.getFreshnessScore();
        if (freshness <= 0) {
            return 0.0;
        }
        double base = FRESH_CONTENT_SCORE > 0 ? FRESH_CONTENT_SCORE : 1.0;
        return Math.min(freshness / base, 1.0);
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
                + " AND c.is_deleted = 0"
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
        if (userId != null && preferenceService.countDistinctActions(userId, "anime") >= coldStartThreshold) {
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
        if (result.isEmpty()) {
            // 极端冷启动：没有相似内容且快照兜底无数据时，从内容表按更新时间补充
            return fallbackFromContentByType("anime", limit, Collections.singleton(animeId));
        }
        if (result.size() < limit) {
            Set<Long> exclude = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            exclude.add(animeId);
            List<RecommendItemVO> more = fallbackFromContentByType("anime", limit - result.size(), exclude);
            result.addAll(more);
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
                + " AND c.is_deleted = 0"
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
        if (userId != null && preferenceService.countDistinctActions(userId, "comic") >= coldStartThreshold) {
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
        if (result.isEmpty()) {
            return fallbackFromContentByType("comic", limit, Collections.singleton(comicId));
        }
        if (result.size() < limit) {
            Set<Long> exclude = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            exclude.add(comicId);
            List<RecommendItemVO> more = fallbackFromContentByType("comic", limit - result.size(), exclude);
            result.addAll(more);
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
                    + " WHERE n.author = ? AND n.id != ? AND n.is_deleted = 0 AND c.is_deleted = 0"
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
                    + " WHERE n.category = ? AND n.id != ? AND n.is_deleted = 0 AND c.is_deleted = 0"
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
        if (result.isEmpty()) {
            return fallbackFromContentByType("novel", limit, Collections.singleton(novelId));
        }
        if (result.size() < limit) {
            Set<Long> exclude = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            exclude.add(novelId);
            List<RecommendItemVO> more = fallbackFromContentByType("novel", limit - result.size(), exclude);
            result.addAll(more);
        }
        return result.subList(0, Math.min(limit, result.size()));
    }

    @Override
    public List<RecommendItemVO> getRelatedGame(Long gameId, Long userId, int limit) {
        int ctNum = TYPE_NUM_MAP.get("game");
        List<Long> currentTags = getContentTags(gameId, ctNum);
        List<Map<String, Object>> recalled = new ArrayList<>();
        if (!currentTags.isEmpty()) {
            String tagRecallSql = "SELECT ct.content_id AS game_id, COUNT(*) AS tag_overlap"
                    + " FROM content_tag ct"
                    + " JOIN content c ON c.id = ct.content_id"
                    + " WHERE ct.content_type = " + ctNum
                    + " AND ct.tag_id IN (" + joinIds(currentTags) + ")"
                    + " AND ct.content_id != " + gameId
                    + " AND c.is_deleted = 0"
                    + " GROUP BY ct.content_id"
                    + " ORDER BY tag_overlap DESC LIMIT " + (limit * 5);
            recalled = jdbcTemplate.queryForList(tagRecallSql);
        }
        if (recalled.isEmpty()) {
            return getSnapshotCandidates("game", limit);
        }

        List<Long> recalledIds = recalled.stream().map(r -> toLong(r.get("game_id"))).collect(Collectors.toList());
        Map<Long, Double> hotMap = getHotScoreMap("game", recalledIds);
        double maxHot = hotMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double maxOverlap = recalled.stream().mapToDouble(r -> toDouble(r.get("tag_overlap"), 0)).max().orElse(1.0);
        if (maxHot == 0) maxHot = 1.0;
        if (maxOverlap == 0) maxOverlap = 1.0;

        List<RecommendItemVO> candidates = new ArrayList<>();
        for (Map<String, Object> row : recalled) {
            Long cid = toLong(row.get("game_id"));
            double overlapNorm = toDouble(row.get("tag_overlap"), 0) / maxOverlap;
            double hotNorm = hotMap.getOrDefault(cid, 0.0) / maxHot;
            double finalScore = overlapNorm * 0.7 + hotNorm * 0.3;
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
        if (result.isEmpty()) {
            return fallbackFromContentByType("game", limit, Collections.singleton(gameId));
        }
        if (result.size() < limit) {
            Set<Long> exclude = result.stream().map(RecommendItemVO::getContentId).collect(Collectors.toSet());
            exclude.add(gameId);
            List<RecommendItemVO> more = fallbackFromContentByType("game", limit - result.size(), exclude);
            result.addAll(more);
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

    private List<RecommendItemVO> fallbackRandomRecommend(String contentType, int limit, Set<Long> excludeIds) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT id, content_type, title, cover_url FROM content " +
                            "WHERE is_deleted = 0 AND (status IS NULL OR status <> 2)");
            List<Object> params = new ArrayList<>();
            if (contentType != null && TYPE_NUM_MAP.containsKey(contentType)) {
                sql.append(" AND content_type = ?");
                params.add(TYPE_NUM_MAP.get(contentType));
            } else {
                sql.append(" AND content_type IN (1,3,4,5)");
            }
            if (excludeIds != null && !excludeIds.isEmpty()) {
                String placeholders = excludeIds.stream().map(id -> "?").collect(Collectors.joining(","));
                sql.append(" AND id NOT IN (").append(placeholders).append(")");
                params.addAll(excludeIds);
            }
            sql.append(" ORDER BY RAND() LIMIT ?");
            params.add(limit);

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            if (rows.isEmpty()) {
                return Collections.emptyList();
            }
            List<RecommendItemVO> list = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Long cid = toLong(row.get("id"));
                int ctNum = toInt(row.get("content_type"));
                String typeStr = ctNumToStr(ctNum);
                RecommendItemVO vo = new RecommendItemVO();
                vo.setContentId(cid);
                vo.setContentType(typeStr);
                vo.setTitle((String) row.get("title"));
                vo.setCoverUrl((String) row.get("cover_url"));
                vo.setHotScore(BigDecimal.ZERO);
                vo.setFinalScore(0.0);
                vo.setSourceType(SOURCE_GENERATED);
                list.add(vo);
            }
            return list;
        } catch (Exception e) {
            log.error("随机兜底推荐失败 contentType={}", contentType, e);
            return Collections.emptyList();
        }
    }

    private List<RecommendItemVO> getSnapshotCandidates(String contentType, int limit) {
        Long latestVersion = snapshotMapper.selectLatestVersion(contentType, "weekly");
        if (latestVersion == null) {
            // 冷启动或尚未生成周榜快照时，按内容表的更新时间做兜底推荐
            return fallbackFromContentByType(contentType, limit, Collections.emptySet());
        }

        List<RankingSnapshot> snapshots = snapshotMapper.selectByVersion(contentType, "weekly", latestVersion, limit);
        if (snapshots == null || snapshots.isEmpty()) {
            return fallbackFromContentByType(contentType, limit, Collections.emptySet());
        }

        List<RecommendItemVO> list = new ArrayList<>();
        for (RankingSnapshot s : snapshots) {
            RecommendItemVO vo = new RecommendItemVO();
            vo.setContentId(s.getContentId());
            vo.setContentType(contentType);
            vo.setTitle(s.getTitle());
            vo.setCoverUrl(s.getCoverUrl());
            vo.setHotScore(s.getHotScore());
            vo.setFinalScore(s.getHotScore() != null ? s.getHotScore().doubleValue() : 0.0);
            vo.setFreshnessScore(0.0);
            vo.setSourceType(SOURCE_GENERATED);
            list.add(vo);
        }
        if (list.size() >= limit) {
            return supplementRecentCandidates(contentType, list, limit);
        }
        return supplementRecentCandidates(contentType, list, limit);
    }

    private List<RecommendItemVO> supplementRecentCandidates(String contentType,
                                                             List<RecommendItemVO> existing,
                                                             int limit) {
        List<RecommendItemVO> result = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
        Set<Long> excludeIds = result.stream()
                .map(RecommendItemVO::getContentId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        int supplementLimit = Math.max(limit, 6);
        List<RecommendItemVO> recent = fallbackFromContentByType(contentType, supplementLimit, excludeIds);
        if (!recent.isEmpty()) {
            result.addAll(recent);
        }
        return result;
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

    private SectionDisplayPolicy resolveSectionDisplayPolicy(Long configId, String sectionKey) {
        SectionDisplayPolicy policy = new SectionDisplayPolicy();
        if (configId == null || sectionKey == null || sectionKey.isEmpty()) {
            return policy;
        }
        try {
            String sql = "SELECT extra_config FROM home_section_config"
                    + " WHERE config_id = ? AND section_key = ? LIMIT 1";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, configId, sectionKey);
            if (rows.isEmpty()) {
                return policy;
            }
            Object raw = rows.get(0).get("extra_config");
            if (!(raw instanceof String) || ((String) raw).trim().isEmpty()) {
                return policy;
            }
            Map<String, Object> config = objectMapper.readValue((String) raw, new TypeReference<Map<String, Object>>() {});
            policy.setShowAllWhenLowData(toBoolean(config.get("showAllWhenLowData")));
            policy.setLowDataThreshold(toInt(config.get("lowDataThreshold"), DEFAULT_LOW_DATA_THRESHOLD));
            policy.setHotWeight(toDouble(config.get("hotWeight"), DEFAULT_HOT_WEIGHT));
            policy.setFreshWeight(toDouble(config.get("freshWeight"), DEFAULT_FRESH_WEIGHT));
            policy.setPersonalWeight(toDouble(config.get("personalWeight"), 0.0));
            if (config.containsKey("exploreRatio")) {
                policy.setExploreRatio(toDouble(config.get("exploreRatio"), DEFAULT_EXPLORE_RATIO));
                policy.setExploreRatioCustomized(true);
            }
        } catch (Exception e) {
            log.debug("解析分区展示策略失败 configId={} sectionKey={}", configId, sectionKey, e);
        }
        return policy;
    }

    private boolean shouldShowAllCandidates(SectionDisplayPolicy policy, String contentType, int candidateSize) {
        if (policy == null || !policy.isShowAllWhenLowData()) {
            return false;
        }
        int threshold = policy.getLowDataThreshold() > 0 ? policy.getLowDataThreshold() : DEFAULT_LOW_DATA_THRESHOLD;
        if (candidateSize <= threshold) {
            return true;
        }
        int availableCount = countAvailableContent(contentType);
        return availableCount > 0 && availableCount <= threshold;
    }

    private int countAvailableContent(String contentType) {
        try {
            List<Object> params = new ArrayList<>();
            StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM content WHERE is_deleted = 0");
            Integer statusOffShelf = 2;
            sql.append(" AND (status IS NULL OR status <> ?)");
            params.add(statusOffShelf);

            if (contentType != null && TYPE_NUM_MAP.containsKey(contentType)) {
                sql.append(" AND content_type = ?");
                params.add(TYPE_NUM_MAP.get(contentType));
            } else {
                sql.append(" AND content_type IN (1,3,4,5)");
            }
            Integer count = jdbcTemplate.queryForObject(sql.toString(), Integer.class, params.toArray());
            return count == null ? 0 : count;
        } catch (Exception e) {
            log.debug("统计可推荐内容数量失败 contentType={}", contentType, e);
            return 0;
        }
    }

    private List<Map<String, Object>> queryAdminItems(String sectionKey, Long configId) {
        String sql = "SELECT hri.content_id, hri.content_type, hri.is_pinned, hri.sort_order, hri.enabled,"
                + " hri.reason_text, hri.badge_text, hri.custom_title, hri.custom_cover_url"
                + " FROM home_recommendation_item hri"
                + " JOIN content c ON c.id = hri.content_id"
                + " WHERE hri.section_key = ? AND hri.config_id = ? AND hri.enabled = 1"
                + " AND c.is_deleted = 0"
                + " AND (hri.start_time IS NULL OR hri.start_time <= NOW())"
                + " AND (hri.end_time IS NULL OR hri.end_time > NOW())"
                + " ORDER BY hri.is_pinned DESC, hri.sort_order ASC";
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
        vo.setSourceType(SOURCE_MANUAL);
        vo.setManualPinned(toInt(item.get("is_pinned")) == 1);
        return vo;
    }

    private RecommendItemVO buildVOFromContentId(Long contentId, String contentType) {
        String sql = "SELECT title, cover_url FROM content WHERE id = ? AND is_deleted = 0";
        RecommendItemVO vo = new RecommendItemVO();
        vo.setContentId(contentId);
        vo.setContentType(contentType);
        vo.setSourceType(SOURCE_GENERATED);
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(sql, contentId);
            vo.setTitle((String) row.get("title"));
            vo.setCoverUrl((String) row.get("cover_url"));
        } catch (Exception ignored) {
            log.debug("构建推荐条目缺少内容详情 contentId={}", contentId);
        }
        if ("game".equals(contentType)) {
            try {
                Map<String, Object> gameRow = jdbcTemplate.queryForMap("SELECT descr_brief FROM game WHERE id = ? AND is_deleted = 0", contentId);
                Object brief = gameRow.get("descr_brief");
                vo.setDescrBrief(brief != null ? brief.toString().trim() : null);
            } catch (Exception ignored) {
                // 无 game 行或无简介时忽略
            }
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
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v instanceof Boolean) {
            return (Boolean) v ? 1 : 0;
        }
        if (v instanceof String) {
            String text = ((String) v).trim();
            if (text.isEmpty()) {
                return 0;
            }
            if ("true".equalsIgnoreCase(text)) {
                return 1;
            }
            if ("false".equalsIgnoreCase(text)) {
                return 0;
            }
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignore) {
                return 0;
            }
        }
        return 0;
    }

    private int toInt(Object v, int def) {
        if (v == null) {
            return def;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v instanceof Boolean) {
            return (Boolean) v ? 1 : 0;
        }
        if (v instanceof String) {
            String text = ((String) v).trim();
            if (text.isEmpty()) {
                return def;
            }
            if ("true".equalsIgnoreCase(text)) {
                return 1;
            }
            if ("false".equalsIgnoreCase(text)) {
                return 0;
            }
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignore) {
                return def;
            }
        }
        return def;
    }

    private boolean toBoolean(Object v) {
        if (v == null) {
            return false;
        }
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue() == 1;
        }
        return "true".equalsIgnoreCase(String.valueOf(v)) || "1".equals(String.valueOf(v));
    }

    private double toDouble(Object v, double def) {
        if (v == null) {
            return def;
        }
        if (v instanceof BigDecimal) {
            return ((BigDecimal) v).doubleValue();
        }
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            String text = ((String) v).trim();
            if (text.isEmpty()) {
                return def;
            }
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignore) {
                return def;
            }
        }
        return def;
    }

    private static double clamp01(double value) {
        if (Double.isNaN(value)) {
            return 0.0;
        }
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 1.0) {
            return 1.0;
        }
        return value;
    }

    private List<RecommendItemVO> deduplicateByContentId(List<RecommendItemVO> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, RecommendItemVO> map = new HashMap<>();
        for (RecommendItemVO item : list) {
            if (item == null || item.getContentId() == null || item.getContentId() <= 0) {
                continue;
            }
            map.putIfAbsent(item.getContentId(), item);
        }
        return new ArrayList<>(map.values());
    }

    /**
     * 在基础推荐结果上注入少量"探索位"条目（Epsilon-Greedy 简化版）。
     *
     * @param contentType 限定探索内容的类型，null 表示不限（跨类型，如"今日推荐"）
     */
    private List<RecommendItemVO> injectExploreSlots(String contentType,
                                                     List<RecommendItemVO> base,
                                                     int slots,
                                                     Set<Long> externalExcludeIds,
                                                     SectionDisplayPolicy policy) {
        if (slots <= 0) {
            return Collections.emptyList();
        }
        if (base == null) {
            base = Collections.emptyList();
        }
        Set<Long> preExcluded = externalExcludeIds == null ? new HashSet<>() : new HashSet<>(externalExcludeIds);
        double ratio = policy != null && policy.getExploreRatio() > 0 ? policy.getExploreRatio() : DEFAULT_EXPLORE_RATIO;
        int exploreSlots = Math.min(2, Math.max(1, (int) Math.ceil(slots * ratio)));
        if (base.isEmpty()) {
            String armId = banditStrategyService.chooseArm(
                    "home_explore",
                    Arrays.asList("explore_random", "explore_hot")
            );
            List<RecommendItemVO> explorePool = buildExplorePoolByArm(contentType, armId, slots, preExcluded);
            if (explorePool.isEmpty()) {
                return Collections.emptyList();
            }
            return new ArrayList<>(explorePool.subList(0, Math.min(slots, explorePool.size())));
        }

        int mainSlots = Math.max(slots - exploreSlots, 1);
        List<RecommendItemVO> main = new ArrayList<>(base.subList(0, Math.min(mainSlots, base.size())));

        Set<Long> existedIds = main.stream()
                .map(RecommendItemVO::getContentId)
                .collect(Collectors.toSet());
        existedIds.addAll(preExcluded);

        String armId = banditStrategyService.chooseArm(
                "home_explore",
                Arrays.asList("explore_random", "explore_hot")
        );
        List<RecommendItemVO> explorePool = buildExplorePoolByArm(contentType, armId, exploreSlots * 3, existedIds);
        if (explorePool.isEmpty()) {
            return new ArrayList<>(base.subList(0, Math.min(slots, base.size())));
        }
        int actualExplore = Math.min(exploreSlots, explorePool.size());
        for (int i = 0; i < actualExplore; i++) {
            RecommendItemVO explore = explorePool.get(i);
            int insertPos = random.nextInt(Math.max(1, Math.min(main.size(), 5)));
            main.add(insertPos, explore);
        }

        if (main.size() > slots) {
            return new ArrayList<>(main.subList(0, slots));
        }
        return main;
    }

    private List<RecommendItemVO> injectExploreSlots(String contentType, List<RecommendItemVO> base, int slots) {
        return injectExploreSlots(contentType, base, slots, Collections.emptySet(), new SectionDisplayPolicy());
    }

    /**
     * 根据指定策略臂构造探索池，并为条目标记 slotType / strategyId 便于后续埋点分析。
     * 若当前臂无数据，则自动回退到另一种策略（优先保证有内容可用）。
     */
    private List<RecommendItemVO> buildExplorePoolByArm(String contentType, String armId, int limit, Set<Long> existedIds) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        String resolvedArm = (armId == null || armId.isEmpty()) ? "explore_random" : armId;
        List<RecommendItemVO> pool;
        switch (resolvedArm) {
            case "explore_hot":
                pool = fallbackHotExplore(contentType, limit, existedIds);
                if (pool.isEmpty()) {
                    pool = fallbackRandomRecommend(contentType, limit, existedIds);
                    for (RecommendItemVO item : pool) {
                        item.setSlotType("explore");
                        item.setStrategyId("bandit_explore_random");
                    }
                } else {
                    for (RecommendItemVO item : pool) {
                        item.setSlotType("explore");
                        item.setStrategyId("bandit_explore_hot");
                    }
                }
                return pool;
            case "explore_random":
            default:
                pool = fallbackRandomRecommend(contentType, limit, existedIds);
                if (pool.isEmpty()) {
                    pool = fallbackHotExplore(contentType, limit, existedIds);
                    for (RecommendItemVO item : pool) {
                        item.setSlotType("explore");
                        item.setStrategyId("bandit_explore_hot");
                    }
                } else {
                    for (RecommendItemVO item : pool) {
                        item.setSlotType("explore");
                        item.setStrategyId("bandit_explore_random");
                    }
                }
                return pool;
        }
    }

    private static class SectionDisplayPolicy {
        private boolean showAllWhenLowData;
        private int lowDataThreshold = DEFAULT_LOW_DATA_THRESHOLD;
        private double hotWeight = DEFAULT_HOT_WEIGHT;
        private double freshWeight = DEFAULT_FRESH_WEIGHT;
        private double personalWeight;
        private double exploreRatio = DEFAULT_EXPLORE_RATIO;
        private boolean exploreRatioCustomized;

        public boolean isShowAllWhenLowData() {
            return showAllWhenLowData;
        }

        public void setShowAllWhenLowData(boolean showAllWhenLowData) {
            this.showAllWhenLowData = showAllWhenLowData;
        }

        public int getLowDataThreshold() {
            return lowDataThreshold;
        }

        public void setLowDataThreshold(int lowDataThreshold) {
            this.lowDataThreshold = lowDataThreshold;
        }

        public double getHotWeight() {
            return hotWeight;
        }

        public void setHotWeight(double hotWeight) {
            this.hotWeight = hotWeight;
        }

        public double getFreshWeight() {
            return freshWeight;
        }

        public void setFreshWeight(double freshWeight) {
            this.freshWeight = freshWeight;
        }

        public double getPersonalWeight() {
            return personalWeight;
        }

        public void setPersonalWeight(double personalWeight) {
            this.personalWeight = clamp01(personalWeight);
        }

        public double getExploreRatio() {
            return exploreRatio;
        }

        public void setExploreRatio(double exploreRatio) {
            this.exploreRatio = exploreRatio;
        }

        public boolean isExploreRatioCustomized() {
            return exploreRatioCustomized;
        }

        public void setExploreRatioCustomized(boolean exploreRatioCustomized) {
            this.exploreRatioCustomized = exploreRatioCustomized;
        }
    }

    /**
     * 从热度榜快照中构造一个“偏热但非 Top 的探索池”，用于与随机策略对比。
     */
    private List<RecommendItemVO> fallbackHotExplore(String contentType, int limit, Set<Long> excludeIds) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        List<RecommendItemVO> all = new ArrayList<>();
        if (contentType != null && TYPE_NUM_MAP.containsKey(contentType)) {
            all.addAll(getSnapshotCandidates(contentType, limit * 2));
        } else {
            for (String type : new String[]{"anime", "comic", "novel", "game"}) {
                all.addAll(getSnapshotCandidates(type, limit * 2));
            }
        }
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        all = deduplicateByContentId(all);
        all.sort(Comparator.comparingDouble(RecommendItemVO::getFinalScore).reversed());
        if (excludeIds != null && !excludeIds.isEmpty()) {
            all.removeIf(c -> excludeIds.contains(c.getContentId()));
        }
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        int start = Math.min(Math.max(2, all.size() / 10), Math.max(0, all.size() - 1));
        int windowSize = Math.max(limit * 4, 8);
        int end = Math.min(all.size(), start + windowSize);
        List<RecommendItemVO> window = new ArrayList<>(all.subList(start, end));
        Collections.shuffle(window, random);
        int size = Math.min(limit, window.size());
        return new ArrayList<>(window.subList(0, size));
    }

    /**
     * 按内容类型从内容表中按更新时间兜底召回一批推荐条目，在缺少热度快照时用于冷启动。
     */
    private List<RecommendItemVO> fallbackFromContentByType(String contentType, int limit, Set<Long> excludeIds) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        if (ctNum == null) {
            return Collections.emptyList();
        }
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT id, title, cover_url FROM content " +
                            "WHERE is_deleted = 0 AND (status IS NULL OR status <> 2) AND content_type = ?");
            List<Object> params = new ArrayList<>();
            params.add(ctNum);
            if (excludeIds != null && !excludeIds.isEmpty()) {
                String placeholders = excludeIds.stream().map(id -> "?").collect(Collectors.joining(","));
                sql.append(" AND id NOT IN (").append(placeholders).append(")");
                params.addAll(excludeIds);
            }
            sql.append(" ORDER BY update_time DESC, id DESC LIMIT ?");
            params.add(limit);

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            if (rows.isEmpty()) {
                return Collections.emptyList();
            }
            List<RecommendItemVO> list = new ArrayList<>();
            int index = 0;
            for (Map<String, Object> row : rows) {
                RecommendItemVO vo = new RecommendItemVO();
                vo.setContentId(toLong(row.get("id")));
                vo.setContentType(contentType);
                vo.setTitle((String) row.get("title"));
                vo.setCoverUrl((String) row.get("cover_url"));
                vo.setHotScore(BigDecimal.ZERO);
                vo.setFinalScore(0.0);
                vo.setFreshnessScore(Math.max(0.05, FRESH_CONTENT_SCORE - index * 0.03));
                vo.setSourceType(SOURCE_GENERATED);
                list.add(vo);
                index++;
            }
            return list;
        } catch (Exception e) {
            log.error("按类型兜底推荐失败 contentType={}", contentType, e);
            return Collections.emptyList();
        }
    }
}
