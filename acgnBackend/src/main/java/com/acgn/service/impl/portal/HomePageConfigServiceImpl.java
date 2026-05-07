package com.acgn.service.impl.portal;

import com.acgn.common.ContentType;
import com.acgn.common.LoginUserProvider;
import com.acgn.common.Result;
import com.acgn.dto.HomeConfigDTO;
import com.acgn.dto.HomePageContentSummary;
import com.acgn.dto.LatestUpdateItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.HomeCacheSnapshot;
import com.acgn.entity.HomeConfigHistory;
import com.acgn.entity.HomePageConfig;
import com.acgn.entity.HomeRecommendationItem;
import com.acgn.entity.HomeSectionConfig;
import com.acgn.entity.Music;
import com.acgn.mapper.HomeCacheSnapshotMapper;
import com.acgn.mapper.HomeConfigHistoryMapper;
import com.acgn.mapper.HomePageConfigMapper;
import com.acgn.mapper.HomeRecommendationItemMapper;
import com.acgn.mapper.HomeSectionConfigMapper;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.entity.Game;
import com.acgn.service.content.ContentService;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.game.GameNewsPortalService;
import com.acgn.service.portal.HomeCarouselService;
import com.acgn.service.portal.HomePageConfigService;
import com.acgn.service.portal.LatestUpdateService;
import com.acgn.service.recommend.RecommendItemVO;
import com.acgn.service.recommend.RecommendService;
import com.acgn.service.ranking.RankingService;
import com.acgn.entity.RankingSnapshot;
import com.acgn.vo.game.news.GameNewsPortalListItemVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class HomePageConfigServiceImpl implements HomePageConfigService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int CACHE_EXPIRE_HOURS = 24;
    private static final Duration HOME_BASE_CACHE_TTL = Duration.ofSeconds(120);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);
    private static final List<String> HOME_SECTION_KEYS = Arrays.asList(
            "carousel", "today-album", "fortune-date", "recommend", "latest",
            "hot-anime", "hot-comic", "hot-novel", "game-center", "news", "ranking");
    private static final List<String> RECOMMEND_SECTION_KEYS = Arrays.asList(
            "recommend", "hot-anime", "hot-comic", "hot-novel", "game-center");

    private final HomePageConfigMapper configMapper;
    private final HomeConfigHistoryMapper historyMapper;
    private final HomeCacheSnapshotMapper cacheSnapshotMapper;
    private final ObjectMapper objectMapper;
    private final ContentService contentService;
    private final AlbumMapper albumMapper;
    private final GameMapper gameMapper;
    private final MusicMapper musicMapper;
    private final HomeCarouselService homeCarouselService;
    private final GameNewsPortalService gameNewsPortalService;
    private final HomeSectionConfigMapper homeSectionConfigMapper;
    private final HomeRecommendationItemMapper recommendationItemMapper;
    private final RecommendService recommendService;
    private final RankingService rankingService;
    private final LoginUserProvider loginUserProvider;
    private final LatestUpdateService latestUpdateService;
    private final PortalCacheService portalCacheService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

    @Override
    public HomeConfigDTO getPortalConfig() {
        HomePageConfig config = latestByStatus(STATUS_PUBLISHED);
        if (config == null) {
            config = latestByStatus(STATUS_DRAFT);
        }
        return toDto(config, defaultPayload());
    }

    @Override
    public HomeConfigDTO getDraftConfig() {
        HomePageConfig config = latestByStatus(STATUS_DRAFT);
        if (config == null) {
            config = latestByStatus(STATUS_PUBLISHED);
        }
        if (config == null) {
            return initConfig();
        }
        return toDto(config, defaultPayload());
    }

    @Override
    public HomeConfigDTO initConfig() {
        HomePageConfig config = latestByStatus(STATUS_DRAFT);
        if (config == null) {
            config = latestByStatus(STATUS_PUBLISHED);
        }
        if (config != null) {
            return toDto(config, defaultPayload());
        }
        LocalDateTime now = LocalDateTime.now();
        HomePageConfig created = new HomePageConfig();
        created.setStatus(STATUS_DRAFT);
        created.setVersion(nextVersion());
        created.setCreatedAt(now);
        created.setUpdatedAt(now);
        created.setPayloadJson(writePayload(defaultPayload()));
        try {
            configMapper.insert(created);
            return toDto(created, defaultPayload());
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，初始化默认配置失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    public HomeConfigDTO saveDraft(HomeConfigDTO dto) {
        try {
            HomePageConfig config = latestByStatus(STATUS_DRAFT);
            LocalDateTime now = LocalDateTime.now();
            if (config == null) {
                config = new HomePageConfig();
                config.setStatus(STATUS_DRAFT);
                config.setCreatedAt(now);
                config.setVersion(nextVersion());
            }
            validatePinnedItemLimits(dto.getPayload(), config.getId());
            config.setUpdatedAt(now);
            config.setRemark(dto.getRemark());
            config.setPayloadJson(resolvePayloadJson(dto.getPayload(), true));
            if (config.getId() == null) {
                configMapper.insert(config);
            } else {
                configMapper.updateById(config);
            }
            saveHistory(config, "save", dto.getRemark());
            syncRecommendationItems(config.getId(), dto.getPayload());
            return toDto(config, defaultPayload());
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，保存草稿失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    public HomeConfigDTO publishConfig(HomeConfigDTO dto) {
        try {
            HomePageConfig config = latestByStatus(STATUS_DRAFT);
            LocalDateTime now = LocalDateTime.now();
            if (config == null) {
                config = new HomePageConfig();
                config.setCreatedAt(now);
            }
            validatePinnedItemLimits(dto.getPayload(), config.getId());
            config.setStatus(STATUS_PUBLISHED);
            config.setVersion(nextVersion());
            config.setUpdatedAt(now);
            config.setPublishedAt(now);
            config.setRemark(dto.getRemark());
            config.setPayloadJson(resolvePayloadJson(dto.getPayload(), true));
            if (config.getId() == null) {
                configMapper.insert(config);
            } else {
                configMapper.updateById(config);
            }
            saveHistory(config, "publish", dto.getRemark());
            syncRecommendationItems(config.getId(), dto.getPayload());
            refreshAllCache();
            return toDto(config, defaultPayload());
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，发布配置失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleSectionItemEnabled(Long configId, String sectionKey, Long contentId, Integer enabled) {
        if (contentId == null || !StringUtils.hasText(sectionKey)) {
            return;
        }
        int enabledVal = (enabled != null && enabled == 1) ? 1 : 0;
        HomePageConfig config = null;
        if (configId != null) {
            config = configMapper.selectById(configId);
        }
        if (config == null) {
            config = latestByStatus(STATUS_PUBLISHED);
        }
        if (config == null) {
            config = latestByStatus(STATUS_DRAFT);
        }
        if (config == null) {
            return;
        }
        Map<String, Object> payload = readPayload(config.getPayloadJson(), defaultPayload());
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        Object sectionObj = sections.get(sectionKey);
        if (!(sectionObj instanceof Map)) {
            return;
        }
        Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
        if (!(itemsObj instanceof List)) {
            return;
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Object o : (List<?>) itemsObj) {
            if (o instanceof Map) {
                items.add(copyToStringKeyMap((Map<?, ?>) o));
            }
        }
        boolean found = false;
        for (Map<String, Object> item : items) {
            Long cid = parseContentId(item.get("contentId"));
            if (cid == null) {
                cid = parseContentId(item.get("id"));
            }
            if (contentId.equals(cid)) {
                item.put("enabled", enabledVal);
                found = true;
                break;
            }
        }
        if (!found) {
            return;
        }
        Map<String, Object> sectionMap = copyToStringKeyMap((Map<?, ?>) sectionObj);
        sectionMap.put("items", items);
        sections.put(sectionKey, sectionMap);
        payload.put("sections", sections);
        validatePinnedItemLimits(payload, config.getId());
        config.setPayloadJson(writePayload(payload));
        config.setUpdatedAt(LocalDateTime.now());
        configMapper.updateById(config);
        syncRecommendationItems(config.getId(), payload);
        if (config.getStatus() == STATUS_PUBLISHED) {
            refreshAllCache();
        } else {
            HomePageConfig published = latestByStatus(STATUS_PUBLISHED);
            if (published != null && !published.getId().equals(config.getId())) {
                applySectionItemEnabled(published, sectionKey, contentId, enabledVal);
            }
            refreshAllCache();
        }
    }

    private void applySectionItemEnabled(HomePageConfig config, String sectionKey, Long contentId, int enabledVal) {
        Map<String, Object> payload = readPayload(config.getPayloadJson(), defaultPayload());
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        Object sectionObj = sections.get(sectionKey);
        if (!(sectionObj instanceof Map)) {
            return;
        }
        Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
        if (!(itemsObj instanceof List)) {
            return;
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Object o : (List<?>) itemsObj) {
            if (o instanceof Map) {
                items.add(copyToStringKeyMap((Map<?, ?>) o));
            }
        }
        for (Map<String, Object> item : items) {
            Long cid = parseContentId(item.get("contentId"));
            if (cid == null) {
                cid = parseContentId(item.get("id"));
            }
            if (contentId.equals(cid)) {
                item.put("enabled", enabledVal);
                Map<String, Object> sectionMap = copyToStringKeyMap((Map<?, ?>) sectionObj);
                sectionMap.put("items", items);
                sections.put(sectionKey, sectionMap);
                payload.put("sections", sections);
                validatePinnedItemLimits(payload, config.getId());
                config.setPayloadJson(writePayload(payload));
                config.setUpdatedAt(LocalDateTime.now());
                configMapper.updateById(config);
                syncRecommendationItems(config.getId(), payload);
                return;
            }
        }
    }

    @Override
    public Result searchContent(Integer type, String keyword, Integer page, Integer pageSize) {
        int resolvedPage = page == null ? 1 : page;
        int resolvedPageSize = pageSize == null ? 10 : pageSize;
        Page<Content> data = contentService.lambdaQuery()
                .eq(type != null, Content::getContentType, type)
                .like(StringUtils.hasText(keyword), Content::getTitle, keyword)
                .orderByDesc(Content::getUpdateTime)
                .page(new Page<>(resolvedPage, resolvedPageSize));

        Map<Long, Album> albumByContentId = loadAlbumByContentIds(
                data.getRecords().stream()
                        .filter(content -> Objects.equals(content.getContentType(), ContentType.ALBUM.getCode()))
                        .map(Content::getId)
                        .collect(Collectors.toList())
        );

        List<HomePageContentSummary> summaries = new ArrayList<>();
        for (Content content : data.getRecords()) {
            HomePageContentSummary summary = new HomePageContentSummary();
            summary.setId(content.getId());
            summary.setContentType(content.getContentType());
            summary.setTitle(content.getTitle());
            summary.setCoverUrl(content.getCoverUrl());
            if (Objects.equals(content.getContentType(), ContentType.ALBUM.getCode())) {
                Album album = albumByContentId.get(content.getId());
                summary.setAlbumId(album != null ? album.getId() : null);
            }
            summary.setStatus(content.getStatus());
            summary.setUpdateTime(content.getUpdateTime());
            summaries.add(summary);
        }

        PageResult<HomePageContentSummary> result = new PageResult<HomePageContentSummary>()
                .setTotal(data.getTotal())
                .setPage((int) data.getCurrent())
                .setPageSize((int) data.getSize())
                .setItems(summaries);
        return Result.success(result);
    }

    @Override
    public Result getConfigHistory(Integer page, Integer pageSize) {
        int resolvedPage = page == null ? 1 : page;
        int resolvedPageSize = pageSize == null ? 10 : pageSize;
        Page<HomeConfigHistory> data = historyMapper.selectPage(
                new Page<>(resolvedPage, resolvedPageSize),
                Wrappers.<HomeConfigHistory>lambdaQuery().orderByDesc(HomeConfigHistory::getCreatedAt)
        );
        PageResult<HomeConfigHistory> result = new PageResult<HomeConfigHistory>()
                .setTotal(data.getTotal())
                .setPage((int) data.getCurrent())
                .setPageSize((int) data.getSize())
                .setItems(data.getRecords());
        return Result.success(result);
    }

    @Override
    public HomeConfigDTO rollbackToHistory(Long historyId) {
        HomeConfigHistory history = historyMapper.selectById(historyId);
        if (history == null) {
            throw new RuntimeException("历史记录不存在");
        }
        HomePageConfig config = new HomePageConfig();
        LocalDateTime now = LocalDateTime.now();
        config.setStatus(STATUS_DRAFT);
        config.setVersion(history.getVersion());
        config.setPayloadJson(history.getPayloadJson());
        config.setRemark("回滚到版本 " + history.getVersion());
        config.setCreatedAt(now);
        config.setUpdatedAt(now);
        configMapper.insert(config);
        saveHistory(config, "rollback", config.getRemark());
        return toDto(config, defaultPayload());
    }

    @Override
    public void refreshSectionCache(String sectionKey) {
        HomePageConfig config = latestByStatus(STATUS_PUBLISHED);
        if (config == null) {
            return;
        }
        Map<String, Object> payload = readPayload(config.getPayloadJson(), defaultPayload());
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        Object section = sections.get(sectionKey);
        if (section == null) {
            return;
        }
        cacheSnapshotMapper.delete(new QueryWrapper<HomeCacheSnapshot>()
                .eq("config_id", config.getId())
                .eq("section_key", sectionKey));
        HomeCacheSnapshot snapshot = new HomeCacheSnapshot();
        snapshot.setConfigId(config.getId());
        snapshot.setSectionKey(sectionKey);
        snapshot.setCacheData(writePayload(section));
        snapshot.setExpireAt(LocalDateTime.now().plusHours(CACHE_EXPIRE_HOURS));
        cacheSnapshotMapper.insert(snapshot);
        contentCacheInvalidationService.evictHome();
    }

    @Override
    public void refreshAllCache() {
        HomePageConfig config = latestByStatus(STATUS_PUBLISHED);
        if (config == null) {
            return;
        }
        Map<String, Object> payload = readPayload(config.getPayloadJson(), defaultPayload());
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        cacheSnapshotMapper.delete(new QueryWrapper<HomeCacheSnapshot>().eq("config_id", config.getId()));
        LocalDateTime expireAt = LocalDateTime.now().plusHours(CACHE_EXPIRE_HOURS);
        for (Map.Entry<String, Object> entry : sections.entrySet()) {
            HomeCacheSnapshot snapshot = new HomeCacheSnapshot();
            snapshot.setConfigId(config.getId());
            snapshot.setSectionKey(entry.getKey());
            snapshot.setCacheData(writePayload(entry.getValue()));
            snapshot.setExpireAt(expireAt);
            cacheSnapshotMapper.insert(snapshot);
        }
        contentCacheInvalidationService.evictHome();
    }

    @Override
    public HomeConfigDTO getHomeDataForUser() {
        return getHomeDataForUser(null, Collections.emptySet(), null);
    }

    @Override
    public HomeConfigDTO getHomeDataForUser(Map<String, Integer> typeMinimums) {
        return getHomeDataForUser(typeMinimums, Collections.emptySet(), null);
    }

    @Override
    public HomeConfigDTO getHomeDataForUser(Map<String, Integer> typeMinimums,
                                            Set<Long> excludeRecommendIds,
                                            Long recommendNonce) {
        HomePageConfig config = latestByStatus(STATUS_PUBLISHED);
        if (config == null) {
            config = latestByStatus(STATUS_DRAFT);
        }
        if (config == null) {
            return initConfig();
        }
        final HomePageConfig resolvedConfig = config;

        String cacheKey = PortalCacheKey.homeBase(resolvedConfig.getId());
        Map<String, Object> payload = portalCacheService.getOrLoad(
                cacheKey,
                HOME_BASE_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                new TypeReference<Map<String, Object>>() {
                },
                () -> buildBasePayload(resolvedConfig)
        );
        if (payload == null) {
            payload = buildBasePayload(resolvedConfig);
        }
        enrichRecommendSections(payload, resolvedConfig.getId(), typeMinimums, excludeRecommendIds, recommendNonce);
        ensureSectionStructure(payload);
        HomeConfigDTO dto = toDto(resolvedConfig, defaultPayload());
        dto.setPayload(payload);
        return dto;
    }

    private Map<String, Object> buildBasePayload(HomePageConfig config) {
        Map<String, Object> payload = readPayload(config.getPayloadJson(), defaultPayload());
        Map<String, Object> cachedSections = loadCachedSections(config.getId());
        if (!cachedSections.isEmpty()) {
            Object sectionsObj = payload.get("sections");
            Map<String, Object> sections = sectionsObj instanceof Map ? (Map<String, Object>) sectionsObj : new HashMap<>();
            sections.putAll(cachedSections);
            payload.put("sections", sections);
        }
        filterDisabledSectionItems(payload);
        injectCarouselSection(payload, config.getId());
        enrichLatestSection(payload);
        enrichRankingSection(payload);
        enrichContentMeta(payload);
        enrichGameCenter(payload);
        ensureSectionStructure(payload);
        return payload;
    }

    @SuppressWarnings("unchecked")
    private void ensureSectionStructure(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        Map<String, Object> sections = sectionsObj instanceof Map
                ? (Map<String, Object>) sectionsObj
                : new HashMap<>();
        for (String sectionKey : HOME_SECTION_KEYS) {
            Object sectionObj = sections.get(sectionKey);
            Map<String, Object> section = sectionObj instanceof Map
                    ? (Map<String, Object>) sectionObj
                    : createEmptySection();
            Object itemsObj = section.get("items");
            if (!(itemsObj instanceof List)) {
                section.put("items", new ArrayList<>());
            }
            sections.put(sectionKey, section);
        }
        payload.put("sections", sections);
    }

    private void enrichGameCenter(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        Map<String, Object> sections = sectionsObj instanceof Map ? (Map<String, Object>) sectionsObj : new HashMap<>();
        Object gameCenterObj = sections.get("game-center");
        Map<String, Object> gameCenter = gameCenterObj instanceof Map ? (Map<String, Object>) gameCenterObj : createEmptySection();

        gameCenter.put("entryRoute", "/game/news");
        int topGameNewsLimit = resolveTopGameNewsLimit();
        List<GameNewsPortalListItemVO> topGameNews = gameNewsPortalService.topN(topGameNewsLimit);
        gameCenter.put("topGameNews", topGameNews);
        sections.put("game-center", gameCenter);
        payload.put("sections", sections);
    }

    private void enrichLatestSection(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        Map<String, Object> sections = sectionsObj instanceof Map ? (Map<String, Object>) sectionsObj : new HashMap<>();
        Map<String, Object> latestSection = createEmptySection();
        try {
            List<LatestUpdateItemDTO> items = latestUpdateService.listForHome(6);
            List<Map<String, Object>> itemMaps = new ArrayList<>();
            for (LatestUpdateItemDTO dto : items) {
                Map<String, Object> m = new HashMap<>();
                m.put("contentId", dto.getContentId());
                m.put("id", dto.getContentId());
                m.put("contentType", dto.getContentType());
                m.put("title", dto.getTitle());
                m.put("coverUrl", dto.getCoverUrl());
                m.put("updateLabel", dto.getUpdateLabel());
                m.put("updateTime", dto.getUpdateTime() != null ? dto.getUpdateTime().toString() : null);
                m.put("episodeId", dto.getEpisodeId());
                m.put("chapterId", dto.getChapterId());
                itemMaps.add(m);
            }
            latestSection.put("items", itemMaps);
        } catch (Exception e) {
            log.warn("加载最近更新区块失败", e);
        }
        sections.put("latest", latestSection);
        payload.put("sections", sections);
    }

    /**
     * 为门户首页的「热门排行」区块注入排行榜数据，供前端首页右下角展示。
     * 排行数据来自 RankingService 的聚合结果，不需要前端单独调用新接口。
     */
    private void enrichRankingSection(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        Map<String, Object> sections = sectionsObj instanceof Map ? (Map<String, Object>) sectionsObj : new HashMap<>();
        Map<String, Object> rankingSection = createEmptySection();
        try {
            Map<String, List<RankingSnapshot>> rankingMap = rankingService.getRankingForHome();
            List<Map<String, Object>> items = new ArrayList<>();
            for (Map.Entry<String, List<RankingSnapshot>> entry : rankingMap.entrySet()) {
                String contentType = entry.getKey();
                List<RankingSnapshot> snapshots = entry.getValue();
                if (snapshots == null || snapshots.isEmpty()) {
                    continue;
                }
                for (RankingSnapshot snap : snapshots) {
                    if (snap == null || snap.getContentId() == null) {
                        continue;
                    }
                    Map<String, Object> item = new HashMap<>();
                    item.put("contentId", snap.getContentId());
                    item.put("id", snap.getContentId());
                    // 这里直接使用字符串类型别名，前端会在 normalizeContentType 中做映射
                    item.put("contentType", contentType);
                    item.put("title", snap.getTitle());
                    item.put("coverUrl", snap.getCoverUrl());
                    item.put("rankType", snap.getRankType());
                    item.put("rankPosition", snap.getRankPosition());
                    item.put("hotScore", snap.getHotScore());
                    items.add(item);
                }
            }
            rankingSection.put("items", items);
        } catch (Exception e) {
            log.warn("加载首页热门排行区块失败", e);
        }
        sections.put("ranking", rankingSection);
        payload.put("sections", sections);
    }

    private int resolveTopGameNewsLimit() {
        try {
            HomeSectionConfig section = homeSectionConfigMapper.selectOne(
                    Wrappers.<HomeSectionConfig>lambdaQuery()
                            .eq(HomeSectionConfig::getSectionKey, "game-center")
                            .last("LIMIT 1")
            );
            if (section == null || !StringUtils.hasText(section.getExtraConfig())) {
                return 6;
            }
            Map<String, Object> extra = objectMapper.readValue(section.getExtraConfig(),
                    new TypeReference<Map<String, Object>>() {});
            Object limitObj = extra != null ? extra.get("topGameNewsLimit") : null;
            if (limitObj instanceof Number) {
                int v = ((Number) limitObj).intValue();
                return v > 0 ? Math.min(v, 20) : 6;
            }
        } catch (Exception e) {
            log.debug("解析 game-center topGameNewsLimit 失败，使用默认值 6", e);
        }
        return 6;
    }

    private void enrichRecommendSections(Map<String, Object> payload,
                                         Long configId,
                                         Map<String, Integer> typeMinimums,
                                         Set<Long> excludeRecommendIds,
                                         Long recommendNonce) {
        if (payload == null || configId == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        Long loginUserId = getCurrentUserId();
        fillRecommendSection(sections, "recommend", loginUserId, configId, "recommend",
                typeMinimums, excludeRecommendIds, recommendNonce);
        fillRecommendSection(sections, "hot-anime", loginUserId, configId, "anime",
                null, Collections.emptySet(), null);
        fillRecommendSection(sections, "hot-comic", loginUserId, configId, "comic",
                null, Collections.emptySet(), null);
        fillRecommendSection(sections, "hot-novel", loginUserId, configId, "novel",
                null, Collections.emptySet(), null);
        fillRecommendSection(sections, "game-center", loginUserId, configId, "game",
                null, Collections.emptySet(), null);
    }

    private void fillRecommendSection(Map<String, Object> sections,
                                      String sectionKey,
                                      Long loginUserId,
                                      Long configId,
                                      String contentType,
                                      Map<String, Integer> typeMinimums,
                                      Set<Long> excludeRecommendIds,
                                      Long recommendNonce) {
        Object sectionObj = sections.get(sectionKey);
        Map<String, Object> section = sectionObj instanceof Map ? (Map<String, Object>) sectionObj : createEmptySection();
        int slots = resolveSectionSlots(configId, sectionKey, section);
        if (slots <= 0) {
            return;
        }
        java.util.List<?> recommendItems = java.util.Collections.emptyList();
        try {
            if ("recommend".equals(sectionKey)) {
                recommendItems = recommendService.getRecommendSection(
                        loginUserId, configId, slots, typeMinimums, excludeRecommendIds, recommendNonce);
            } else {
                recommendItems = recommendService.getHotSection(contentType, sectionKey, configId, slots);
            }
        } catch (Exception e) {
            log.error("加载首页推荐区块失败 sectionKey={} configId={}", sectionKey, configId, e);
        }
        section.put("items", recommendItems != null ? recommendItems : new java.util.ArrayList<>());
        sections.put(sectionKey, section);
    }

    private int resolveSectionSlots(Long configId, String sectionKey, Map<String, Object> section) {
        if (configId != null) {
            HomeSectionConfig cfg = homeSectionConfigMapper.selectOne(
                    Wrappers.<HomeSectionConfig>lambdaQuery()
                            .eq(HomeSectionConfig::getConfigId, configId)
                            .eq(HomeSectionConfig::getSectionKey, sectionKey)
                            .last("LIMIT 1")
            );
            if (cfg != null && cfg.getMaxItems() != null && cfg.getMaxItems() > 0) {
                return cfg.getMaxItems();
            }
        }
        Object maxItemsObj = section != null ? section.get("maxItems") : null;
        if (maxItemsObj instanceof Number) {
            return Math.max(1, ((Number) maxItemsObj).intValue());
        }
        return "recommend".equals(sectionKey) ? 16 : 8;
    }

    @SuppressWarnings("unchecked")
    private void validatePinnedItemLimits(Object payload, Long configId) {
        Map<String, Object> payloadMap = payloadAsMap(payload);
        Object sectionsObj = payloadMap.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        for (String sectionKey : RECOMMEND_SECTION_KEYS) {
            Object sectionObj = sections.get(sectionKey);
            if (!(sectionObj instanceof Map)) {
                continue;
            }
            Map<String, Object> section = copyToStringKeyMap((Map<?, ?>) sectionObj);
            Object itemsObj = section.get("items");
            if (!(itemsObj instanceof List)) {
                continue;
            }
            int pinnedEnabledCount = 0;
            for (Object itemObj : (List<?>) itemsObj) {
                if (!(itemObj instanceof Map)) {
                    continue;
                }
                Map<String, Object> item = copyToStringKeyMap((Map<?, ?>) itemObj);
                String sourceType = asString(item.get("sourceType"));
                boolean manualItem = !StringUtils.hasText(sourceType) || "manual".equalsIgnoreCase(sourceType);
                if (!manualItem) {
                    continue;
                }
                if (isEnabledValue(item.get("enabled"))) {
                    pinnedEnabledCount++;
                }
            }
            int maxItems = resolveSectionSlots(configId, sectionKey, section);
            if (pinnedEnabledCount > maxItems) {
                throw new IllegalArgumentException("模块[" + sectionKey + "]固定上架数量(" + pinnedEnabledCount
                        + ")超过展示上限(" + maxItems + ")");
            }
        }
    }

    private Long getCurrentUserId() {
        try {
            return loginUserProvider.getCurrentUserIdOrNull();
        } catch (Exception e) {
            log.debug("读取当前登录用户ID失败", e);
        }
        return null;
    }

    private Map<String, Object> loadCachedSections(Long configId) {
        LocalDateTime now = LocalDateTime.now();
        List<HomeCacheSnapshot> snapshots = cacheSnapshotMapper.selectList(
                Wrappers.<HomeCacheSnapshot>lambdaQuery()
                        .eq(HomeCacheSnapshot::getConfigId, configId)
                        .gt(HomeCacheSnapshot::getExpireAt, now)
        );
        if (CollectionUtils.isEmpty(snapshots)) {
            refreshAllCache();
            return new HashMap<>();
        }
        Map<String, Object> sections = new HashMap<>();
        for (HomeCacheSnapshot snapshot : snapshots) {
            Map<String, Object> sectionPayload = readPayload(snapshot.getCacheData(), new HashMap<>());
            sections.put(snapshot.getSectionKey(), sectionPayload);
        }
        return sections;
    }

    private void saveHistory(HomePageConfig config, String operation, String remark) {
        HomeConfigHistory history = new HomeConfigHistory();
        history.setConfigId(config.getId());
        history.setVersion(config.getVersion());
        history.setStatus(config.getStatus());
        history.setPayloadJson(config.getPayloadJson());
        history.setOperatorId(config.getOperatorId());
        history.setOperation(operation);
        history.setRemark(remark);
        history.setCreatedAt(LocalDateTime.now());
        historyMapper.insert(history);
    }

    private HomePageConfig latestByStatus(int status) {
        try {
            return configMapper.selectOne(
                    Wrappers.<HomePageConfig>lambdaQuery()
                            .eq(HomePageConfig::getStatus, status)
                            .orderByDesc(HomePageConfig::getUpdatedAt)
                            .last("limit 1")
            );
        } catch (BadSqlGrammarException ex) {
            log.error("home_page_config 表不存在或SQL异常，请先执行数据库初始化脚本", ex);
            return null;
        }
    }

    private HomeConfigDTO toDto(HomePageConfig config, Map<String, Object> fallbackPayload) {
        HomeConfigDTO dto = new HomeConfigDTO();
        if (config == null) {
            dto.setStatus(STATUS_DRAFT);
            dto.setPayload(fallbackPayload);
            return dto;
        }
        dto.setId(config.getId());
        dto.setVersion(config.getVersion());
        dto.setStatus(config.getStatus());
        dto.setRemark(config.getRemark());
        dto.setUpdatedAt(config.getUpdatedAt());
        dto.setPublishedAt(config.getPublishedAt());
        dto.setPayload(readPayload(config.getPayloadJson(), fallbackPayload));
        return dto;
    }

    private Map<String, Object> readPayload(String json, Map<String, Object> fallbackPayload) {
        if (!StringUtils.hasText(json)) {
            return fallbackPayload;
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return CollectionUtils.isEmpty(parsed) ? fallbackPayload : parsed;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            log.warn("JSON解析失败，使用默认配置", ex);
            return fallbackPayload;
        } catch (Exception ex) {
            log.error("读取配置异常", ex);
            return fallbackPayload;
        }
    }

    private void enrichContentMeta(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        List<Long> contentIds = new ArrayList<>();
        for (Object sectionObj : sections.values()) {
            if (!(sectionObj instanceof Map)) {
                continue;
            }
            Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
            if (!(itemsObj instanceof List)) {
                continue;
            }
            for (Object itemObj : (List<?>) itemsObj) {
                Long contentId = null;
                if (itemObj instanceof Map) {
                    contentId = parseContentId(((Map<?, ?>) itemObj).get("contentId"));
                    if (contentId == null) {
                        contentId = parseContentId(((Map<?, ?>) itemObj).get("id"));
                    }
                } else if (itemObj instanceof RecommendItemVO) {
                    contentId = ((RecommendItemVO) itemObj).getContentId();
                }
                if (contentId != null) {
                    contentIds.add(contentId);
                }
            }
        }
        if (contentIds.isEmpty()) {
            return;
        }
        Map<Long, Content> contentMap = contentService.listByIds(contentIds)
                .stream()
                .filter(Objects::nonNull)
                // 只保留未下架且未删除的内容（status==2 为下架）
                .filter(content -> !Objects.equals(content.getStatus(), com.acgn.common.enums.NovelStatusEnum.OFF_SHELF.getCode()))
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        List<Long> gameContentIds = contentMap.values().stream()
                .filter(c -> Objects.equals(c.getContentType(), ContentType.GAME.getCode()))
                .map(Content::getId)
                .collect(Collectors.toList());
        Map<Long, Game> gameMap = CollectionUtils.isEmpty(gameContentIds)
                ? new HashMap<>()
                : gameMapper.selectBatchIds(gameContentIds).stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(Game::getId, Function.identity(), (a, b) -> a));
        Map<Long, Album> albumByContentId = loadAlbumByContentIds(contentMap.values().stream()
                .filter(content -> Objects.equals(content.getContentType(), ContentType.ALBUM.getCode()))
                .map(Content::getId)
                .collect(Collectors.toList()));
        Set<Long> albumIds = new HashSet<>();
        for (Album album : albumByContentId.values()) {
            if (album != null && album.getId() != null) {
                albumIds.add(album.getId());
            }
        }
        for (Object sectionObj : sections.values()) {
            if (!(sectionObj instanceof Map)) {
                continue;
            }
            Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
            if (!(itemsObj instanceof List)) {
                continue;
            }
            for (Object itemObj : (List<?>) itemsObj) {
                if (!(itemObj instanceof Map)) {
                    continue;
                }
                Map<?, ?> item = (Map<?, ?>) itemObj;
                Long albumId = parseContentId(item.get("albumId"));
                if (albumId == null) {
                    albumId = parseContentId(item.get("album_id"));
                }
                if (albumId != null) {
                    albumIds.add(albumId);
                }
            }
        }
        Map<Long, Album> albumById = albumIds.isEmpty()
                ? new HashMap<>()
                : albumMapper.selectBatchIds(albumIds).stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(Album::getId, Function.identity(), (a, b) -> a));
        for (Object sectionObj : sections.values()) {
            if (!(sectionObj instanceof Map)) {
                continue;
            }
            Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
            if (!(itemsObj instanceof List)) {
                continue;
            }
            for (Object itemObj : (List<?>) itemsObj) {
                if (itemObj instanceof RecommendItemVO) {
                    RecommendItemVO vo = (RecommendItemVO) itemObj;
                    Long contentId = vo.getContentId();
                    if (contentId == null) {
                        continue;
                    }
                    Game game = gameMap.get(contentId);
                    if (game != null && StringUtils.hasText(game.getDescrBrief()) && !StringUtils.hasText(vo.getDescrBrief())) {
                        vo.setDescrBrief(game.getDescrBrief());
                    }
                    continue;
                }
                if (!(itemObj instanceof Map)) {
                    continue;
                }
                Map<String, Object> item = (Map<String, Object>) itemObj;
                Long contentId = parseContentId(item.get("contentId"));
                if (contentId == null) {
                    contentId = parseContentId(item.get("id"));
                }
                Content content = contentMap.get(contentId);
                Long albumIdVal = parseContentId(item.get("albumId"));
                if (albumIdVal == null) {
                    albumIdVal = parseContentId(item.get("album_id"));
                }
                if (content == null) {
                    Album album = albumIdVal != null ? albumById.get(albumIdVal) : albumMapper.selectById(contentId);
                    if (album != null && album.getContentId() != null) {
                        item.put("contentId", album.getContentId());
                        item.put("id", album.getContentId());
                        if (StringUtils.hasText(album.getCoverUrl())) {
                            item.put("coverUrl", album.getCoverUrl());
                        }
                        content = contentMap.get(album.getContentId());
                        if (content == null) {
                            content = contentService.getById(album.getContentId());
                            if (content != null) {
                                contentMap.put(content.getId(), content);
                            }
                        }
                    }
                }
                if (content == null || Objects.equals(content.getStatus(), com.acgn.common.enums.NovelStatusEnum.OFF_SHELF.getCode())) {
                    // 内容不存在或已下架时，从首页区块里剔除
                    continue;
                }
                if (!StringUtils.hasText(asString(item.get("coverUrl")))) {
                    item.put("coverUrl", content.getCoverUrl());
                }
                if (!StringUtils.hasText(asString(item.get("title")))) {
                    item.put("title", content.getTitle());
                }
                if (item.get("contentType") == null && content.getContentType() != null) {
                    item.put("contentType", content.getContentType());
                }
                Integer contentType = content.getContentType();
                if (Objects.equals(contentType, ContentType.GAME.getCode())) {
                    Game game = contentId != null ? gameMap.get(contentId) : null;
                    if (game != null && StringUtils.hasText(game.getDescrBrief()) && !StringUtils.hasText(asString(item.get("descrBrief")))) {
                        item.put("descrBrief", game.getDescrBrief());
                    }
                }
                if (Objects.equals(contentType, ContentType.ALBUM.getCode())) {
                    item.put("contentId", content.getId());
                    item.put("id", content.getId());
                    Album album = albumByContentId.get(content.getId());
                    if (album == null) {
                        List<Album> list = albumMapper.selectList(
                                Wrappers.<Album>lambdaQuery().eq(Album::getContentId, content.getId()).eq(Album::getIsDeleted, 0).last("LIMIT 1"));
                        album = CollectionUtils.isEmpty(list) ? null : list.get(0);
                    }
                    if (album != null && album.getId() != null) {
                        item.put("albumId", album.getId());
                    }
                    if (!StringUtils.hasText(asString(item.get("coverUrl")))) {
                        String cover = (album != null && StringUtils.hasText(album.getCoverUrl())) ? album.getCoverUrl() : content.getCoverUrl();
                        if (StringUtils.hasText(cover)) {
                            item.put("coverUrl", cover);
                        }
                    }
                }
                if (Objects.equals(contentType, 6)) {
                    Long albumId = albumIdVal;
                    if (albumId == null) {
                        albumId = parseContentId(item.get("albumId"));
                    }
                    if (albumId == null) {
                        albumId = parseContentId(item.get("album_id"));
                    }
                    Album album = albumId != null ? albumById.get(albumId) : albumByContentId.get(content.getId());
                    if (albumId == null && album != null) {
                        albumId = album.getId();
                    }
                    if (albumId != null) {
                        item.put("albumId", albumId);
                    }
                    if (!StringUtils.hasText(asString(item.get("coverUrl")))) {
                        String albumCover = album != null ? album.getCoverUrl() : null;
                        if (StringUtils.hasText(albumCover)) {
                            item.put("coverUrl", albumCover);
                        }
                    }
                }
            }
        }
    }

    private void injectCarouselSection(Map<String, Object> payload, Long configId) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        Map<String, Object> sections = sectionsObj instanceof Map ? (Map<String, Object>) sectionsObj : new HashMap<>();
        Long resolvedConfigId = configId != null ? configId : 1L;
        List<?> carouselItems = homeCarouselService.getActiveCarouselList(resolvedConfigId);
        if (carouselItems.isEmpty() && !Objects.equals(resolvedConfigId, 1L)) {
            carouselItems = homeCarouselService.getActiveCarouselList(1L);
        }
        Map<String, Object> carouselSection = new HashMap<>();
        carouselSection.put("items", carouselItems);
        sections.put("carousel", carouselSection);
        payload.put("sections", sections);
    }

    private Map<Long, Album> loadAlbumByContentIds(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return new HashMap<>();
        }
        // 通过 Album.contentId = Content.id 查询专辑
        List<Album> albums = albumMapper.selectList(
                new QueryWrapper<Album>()
                        .in("content_id", contentIds)
                        .eq("is_deleted", 0));
        return albums.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Album::getContentId, Function.identity(), (a, b) -> a));
    }

    private Map<String, Object> copyToStringKeyMap(Map<?, ?> map) {
        Map<String, Object> out = new HashMap<>();
        if (map != null) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                out.put(String.valueOf(e.getKey()), e.getValue());
            }
        }
        return out;
    }

    private Long parseContentId(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number) {
            return ((Number) raw).longValue();
        }
        if (raw instanceof String) {
            String text = ((String) raw).trim();
            if (!StringUtils.hasText(text)) {
                return null;
            }
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void filterDisabledSectionItems(Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return;
        }
        Map<String, Object> sections = (Map<String, Object>) sectionsObj;
        for (Map.Entry<String, Object> entry : sections.entrySet()) {
            if (!(entry.getValue() instanceof Map)) {
                continue;
            }
            Map<String, Object> section = (Map<String, Object>) entry.getValue();
            Object itemsObj = section.get("items");
            if (!(itemsObj instanceof List)) {
                continue;
            }
            List<Object> filtered = new ArrayList<>();
            for (Object itemObj : (List<?>) itemsObj) {
                if (!(itemObj instanceof Map)) {
                    continue;
                }
                Map<?, ?> item = (Map<?, ?>) itemObj;
                Object enabled = item.get("enabled");
                if (isEnabledValue(enabled)) {
                    filtered.add(itemObj);
                }
            }
            section.put("items", filtered);
        }
    }

    private boolean isEnabledValue(Object enabled) {
        if (enabled == null) {
            return true;
        }
        if (enabled instanceof Boolean) {
            return (Boolean) enabled;
        }
        if (enabled instanceof Number) {
            return ((Number) enabled).intValue() == 1;
        }
        String text = String.valueOf(enabled).trim();
        if (!StringUtils.hasText(text)) {
            return true;
        }
        return "1".equals(text) || "true".equalsIgnoreCase(text);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> payloadAsMap(Object payload) {
        if (payload instanceof Map) {
            return (Map<String, Object>) payload;
        }
        if (payload instanceof String) {
            return readPayload((String) payload, defaultPayload());
        }
        return defaultPayload();
    }

    /**
     * 将 payload 中推荐区块的 items（含 enabled、sort）同步到 home_recommendation_item，
     * 使门户首页按配置的上架/下架展示。
     */
    private void syncRecommendationItems(Long configId, Object payload) {
        if (configId == null) {
            return;
        }
        try {
            Map<String, Object> payloadMap = payloadAsMap(payload);
            Object sectionsObj = payloadMap.get("sections");
            if (!(sectionsObj instanceof Map)) {
                return;
            }
            Map<String, Object> sections = (Map<String, Object>) sectionsObj;
            for (String sectionKey : RECOMMEND_SECTION_KEYS) {
                Object sectionObj = sections.get(sectionKey);
                if (!(sectionObj instanceof Map)) {
                    continue;
                }
                Object itemsObj = ((Map<?, ?>) sectionObj).get("items");
                if (!(itemsObj instanceof List)) {
                    continue;
                }
                List<?> items = (List<?>) itemsObj;
                Set<Long> keptContentIds = new HashSet<>();
                int sortOrder = 0;
                for (Object itemObj : items) {
                    if (!(itemObj instanceof Map)) {
                        continue;
                    }
                    Map<?, ?> item = (Map<?, ?>) itemObj;
                    String sourceType = asString(item.get("sourceType"));
                    boolean manualItem = !StringUtils.hasText(sourceType) || "manual".equalsIgnoreCase(sourceType);
                    if (!manualItem) {
                        continue;
                    }
                    Long contentId = parseContentId(item.get("contentId"));
                    if (contentId == null) {
                        contentId = parseContentId(item.get("id"));
                    }
                    if (contentId == null) {
                        continue;
                    }
                    keptContentIds.add(contentId);
                    Integer contentType = parseInteger(item.get("contentType"));
                    if (contentType == null) {
                        contentType = 0;
                    }
                    Object enabledObj = item.get("enabled");
                    int enabled = (enabledObj instanceof Boolean && (Boolean) enabledObj) || "1".equals(String.valueOf(enabledObj)) ? 1 : 0;
                    sortOrder++;
                    int sort = sortOrder;
                    QueryWrapper<HomeRecommendationItem> q = new QueryWrapper<>();
                    q.eq("config_id", configId).eq("section_key", sectionKey).eq("content_id", contentId);
                    HomeRecommendationItem existing = recommendationItemMapper.selectOne(q);
                    if (existing != null) {
                        existing.setEnabled(enabled);
                        existing.setSortOrder(sort);
                        recommendationItemMapper.updateById(existing);
                    } else {
                        HomeRecommendationItem rec = new HomeRecommendationItem();
                        rec.setSectionKey(sectionKey);
                        rec.setConfigId(configId);
                        rec.setContentId(contentId);
                        rec.setContentType(contentType);
                        rec.setSortOrder(sort);
                        rec.setEnabled(enabled);
                        rec.setIsPinned(0);
                        recommendationItemMapper.insert(rec);
                    }
                }
                QueryWrapper<HomeRecommendationItem> delQ = new QueryWrapper<>();
                delQ.eq("config_id", configId).eq("section_key", sectionKey);
                if (!keptContentIds.isEmpty()) {
                    delQ.notIn("content_id", keptContentIds);
                }
                recommendationItemMapper.delete(delQ);
            }
        } catch (Exception e) {
            log.warn("同步首页推荐项到 home_recommendation_item 失败 configId={}", configId, e);
        }
    }

    private Integer parseInteger(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof String) {
            String s = ((String) raw).trim();
            if (!StringUtils.hasText(s)) {
                return null;
            }
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private String asString(Object raw) {
        if (raw == null) {
            return null;
        }
        return String.valueOf(raw);
    }

    private String writePayload(Object payload) {
        if (payload == null) {
            payload = defaultPayload();
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private String resolvePayloadJson(Object payload, boolean validateAlbumOnly) {
        if (payload == null) {
            return writePayload(defaultPayload());
        }
        if (payload instanceof String) {
            String raw = (String) payload;
            if (!StringUtils.hasText(raw)) {
                return writePayload(defaultPayload());
            }
            if (validateAlbumOnly) {
                validateAlbumContentOnly(raw);
            }
            return raw;
        }
        String json = writePayload(payload);
        if (validateAlbumOnly) {
            validateAlbumContentOnly(json);
        }
        return json;
    }


    /**
     * 今日推荐专辑：仅校验「存在的」content 必须为专辑类型。
     * 不存在的 contentId 或已下架专辑允许保存，仅不会在用户端首页展示（由 enrichPayloadWithContent 过滤）。
     */
    private void validateAlbumContentOnly(String payloadJson) {
        if (!StringUtils.hasText(payloadJson)) {
            return;
        }
        Map<String, Object> payload = readPayload(payloadJson, defaultPayload());
        List<Long> contentIds = extractSectionContentIds(payload, "today-album");
        if (CollectionUtils.isEmpty(contentIds)) {
            return;
        }
        List<Content> contents = contentService.listByIds(contentIds);
        Map<Long, Content> contentMap = contents.stream().filter(Objects::nonNull)
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        for (Long id : contentIds) {
            Content content = contentMap.get(id);
            if (content == null) {
                continue;
            }
            if (!ContentType.isAnyOf(content.getContentType(), ContentType.ALBUM)) {
                throw new IllegalArgumentException("首页配置仅允许保存专辑 contentId，contentId " + id + " 类型不是专辑(contentType=7)");
            }
        }
    }

    private List<Long> extractSectionContentIds(Map<String, Object> payload, String sectionKey) {
        if (payload == null) {
            return Collections.emptyList();
        }
        Object sectionsObj = payload.get("sections");
        if (!(sectionsObj instanceof Map)) {
            return Collections.emptyList();
        }
        Object targetSection = ((Map<?, ?>) sectionsObj).get(sectionKey);
        if (!(targetSection instanceof Map)) {
            return Collections.emptyList();
        }
        Set<Long> ids = new HashSet<>();
        Object itemsObj = ((Map<?, ?>) targetSection).get("items");
        if (!(itemsObj instanceof List)) {
            return Collections.emptyList();
        }
        for (Object item : (List<?>) itemsObj) {
            if (!(item instanceof Map)) {
                continue;
            }
            Map<?, ?> itemMap = (Map<?, ?>) item;
            Long id = parseContentId(itemMap.get("contentId"));
            if (id == null) {
                id = parseContentId(itemMap.get("id"));
            }
            if (id != null) {
                ids.add(id);
            }
        }
        return new ArrayList<>(ids);
    }

    private Map<String, Object> defaultPayload() {
        Map<String, Object> payload = new HashMap<>();
        Map<String, Object> sections = new HashMap<>();
        sections.put("carousel", createEmptySection());
        sections.put("today-album", createEmptySection());
        sections.put("fortune-date", createEmptySection());
        sections.put("recommend", createEmptySection());
        sections.put("latest", createEmptySection());
        sections.put("hot-anime", createEmptySection());
        sections.put("hot-comic", createEmptySection());
        sections.put("hot-novel", createEmptySection());
        sections.put("game-center", createEmptySection());
        sections.put("news", createEmptySection());
        sections.put("ranking", createEmptySection());
        payload.put("sections", sections);
        return payload;
    }

    private Map<String, Object> createEmptySection() {
        Map<String, Object> section = new HashMap<>();
        section.put("items", new ArrayList<>());
        return section;
    }

    private Integer nextVersion() {
        Integer maxVersion = configMapper.selectMaxVersion();
        return maxVersion == null ? 1 : maxVersion + 1;
    }
}
