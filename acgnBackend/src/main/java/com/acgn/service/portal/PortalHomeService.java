package com.acgn.service.portal;

import com.acgn.common.ContentType;
import com.acgn.dto.portal.PortalHomeDTO;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.service.content.ContentService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PortalHomeService {

    private static final String KEY_CAROUSEL = "home.carousel";
    private static final String KEY_TODAY_ALBUM = "home.today_album";
    private static final String KEY_FORTUNE = "home.fortune";
    private static final String KEY_TODAY_RECOMMEND = "home.today_recommend";
    private static final String KEY_LATEST = "home.latest";
    private static final String KEY_HOT_ANIME = "home.hot_anime";
    private static final String KEY_HOT_COMIC = "home.hot_comic";
    private static final String KEY_HOT_NOVEL = "home.hot_novel";
    private static final String KEY_GAME_CENTER = "home.game_center";
    private static final String KEY_LATEST_NEWS = "home.latest_news";
    private static final String KEY_RANKING = "home.ranking";

    private final PortalConfigService portalConfigService;
    private final ContentService contentService;
    private final ContentStatsMapper contentStatsMapper;
    private final AlbumMapper albumMapper;
    private final ObjectMapper objectMapper;

    public PortalHomeDTO buildHomeDto() {
        PortalHomeDTO dto = new PortalHomeDTO();
        PortalHomeDTO.TodayAlbum todayAlbum = buildTodayAlbum();
        dto.setCarouselItems(buildCarouselItems());
        dto.setTodayAlbum(todayAlbum);
        dto.setRecommendList(buildContentList(KEY_TODAY_RECOMMEND, 8));
        dto.setLatestList(buildContentList(KEY_LATEST, 12));
        dto.setAnimeList(buildContentList(KEY_HOT_ANIME, 6));
        dto.setComicsList(buildContentList(KEY_HOT_COMIC, 6));
        dto.setNovelsList(buildContentList(KEY_HOT_NOVEL, 6));
        applyGameCenter(dto);
        dto.setGameNews(buildNewsList());
        dto.setRankingList(buildRankingList());
        FortuneResult fortuneResult = buildFortune();
        dto.setFortune(fortuneResult.getFortune());
        dto.setFortunePool(fortuneResult.getFortunePool());
        dto.setDate(LocalDate.now().format(DateTimeFormatter.ISO_DATE));
        return dto;
    }

    private List<PortalHomeDTO.CarouselItem> buildCarouselItems() {
        HomeSectionConfig config = loadSectionConfig(KEY_CAROUSEL, defaultSectionConfig());
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return Collections.emptyList();
        }
        List<HomeItemRef> items = resolveItems(config, config.getRule().getSize());
        return items.stream()
                .map(item -> {
                    PortalHomeDTO.CarouselItem dto = new PortalHomeDTO.CarouselItem();
                    dto.setId(item.getRefId());
                    dto.setImage(item.getCoverOverride());
                    dto.setLink(resolveLink(item, null));
                    String summary = StringUtils.hasText(item.getSummaryOverride())
                            ? item.getSummaryOverride()
                            : item.getTitleOverride();
                    dto.setSummary(summary);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private PortalHomeDTO.TodayAlbum buildTodayAlbum() {
        HomeSectionConfig config = loadSectionConfig(KEY_TODAY_ALBUM, defaultSectionConfig());
        if (!Boolean.TRUE.equals(config.getEnabled()) || CollectionUtils.isEmpty(config.getItems())) {
            return null;
        }
        HomeItemRef ref = config.getItems().get(0);
        if (ref == null || ref.getRefId() == null) {
            return null;
        }
        Album album = albumMapper.selectById(ref.getRefId());
        if (album == null) {
            return null;
        }
        PortalHomeDTO.TodayAlbum dto = new PortalHomeDTO.TodayAlbum();
        dto.setId(album.getId());
        dto.setTitle(StringUtils.hasText(ref.getTitleOverride()) ? ref.getTitleOverride() : album.getTitle());
        dto.setCover(StringUtils.hasText(ref.getCoverOverride()) ? ref.getCoverOverride() : album.getCoverUrl());
        dto.setType("音乐专辑");
        return dto;
    }

    private List<PortalHomeDTO.HomeContentItem> buildContentList(String key, int defaultSize) {
        HomeSectionConfig config = loadSectionConfig(key, defaultSectionConfig(defaultSize));
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return Collections.emptyList();
        }
        List<HomeItemRef> items = resolveItems(config, defaultSize);
        return items.stream()
                .map(ref -> toHomeContentItem(ref))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private void applyGameCenter(PortalHomeDTO dto) {
        GameCenterConfig config = loadGameCenterConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            dto.setHotGames(Collections.emptyList());
            dto.setUpcomingGames(Collections.emptyList());
            return;
        }
        dto.setHotGames(buildGameList(config.getHot(), 6));
        dto.setUpcomingGames(buildGameList(config.getUpcoming(), 6));
    }

    private List<PortalHomeDTO.HomeGameItem> buildGameList(HomeSectionConfig config, int size) {
        if (config == null) {
            return Collections.emptyList();
        }
        List<HomeItemRef> items = resolveItems(config, size);
        return items.stream()
                .map(ref -> {
                    Content content = contentService.getById(ref.getRefId());
                    if (content == null) {
                        return null;
                    }
                    PortalHomeDTO.HomeGameItem game = new PortalHomeDTO.HomeGameItem();
                    game.setId(content.getId());
                    game.setTitle(StringUtils.hasText(ref.getTitleOverride()) ? ref.getTitleOverride() : content.getTitle());
                    game.setCover(StringUtils.hasText(ref.getCoverOverride()) ? ref.getCoverOverride() : content.getCoverUrl());
                    game.setType(resolveTypeLabel(content.getContentType()));
                    game.setReleaseDate(Optional.ofNullable(content.getUpdateTime()).map(Object::toString).orElse(null));
                    game.setLink(resolveLink(ref, content));
                    return game;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<PortalHomeDTO.HomeNewsItem> buildNewsList() {
        HomeSectionConfig config = loadSectionConfig(KEY_LATEST_NEWS, defaultSectionConfig(5));
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return Collections.emptyList();
        }
        List<HomeItemRef> items = resolveItems(config, 5);
        return items.stream()
                .map(ref -> {
                    Content content = contentService.getById(ref.getRefId());
                    if (content == null) {
                        return null;
                    }
                    PortalHomeDTO.HomeNewsItem item = new PortalHomeDTO.HomeNewsItem();
                    item.setId(content.getId());
                    item.setTitle(StringUtils.hasText(ref.getTitleOverride()) ? ref.getTitleOverride() : content.getTitle());
                    item.setDate(Optional.ofNullable(content.getUpdateTime()).map(Object::toString).orElse(null));
                    item.setLink(resolveLink(ref, content));
                    return item;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<PortalHomeDTO.HomeRankingItem> buildRankingList() {
        HomeSectionConfig config = loadSectionConfig(KEY_RANKING, defaultSectionConfig(10));
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return Collections.emptyList();
        }
        List<HomeItemRef> refs = resolveItems(config, 10);
        if (CollectionUtils.isEmpty(refs)) {
            return Collections.emptyList();
        }
        return refs.stream()
                .map(ref -> {
                    Content content = contentService.getById(ref.getRefId());
                    if (content == null) {
                        return null;
                    }
                    PortalHomeDTO.HomeRankingItem item = new PortalHomeDTO.HomeRankingItem();
                    item.setId(content.getId());
                    item.setTitle(StringUtils.hasText(ref.getTitleOverride()) ? ref.getTitleOverride() : content.getTitle());
                    return item;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private FortuneResult buildFortune() {
        FortuneConfig config = loadFortuneConfig();
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            return new FortuneResult("点击抽签获取今日运势~", Collections.emptyList());
        }
        List<String> pool = Optional.ofNullable(config.getItems())
                .orElse(Collections.emptyList())
                .stream()
                .map(FortuneItem::getText)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
        if (pool.isEmpty()) {
            return new FortuneResult("点击抽签获取今日运势~", Collections.emptyList());
        }
        String fortune;
        if ("date".equalsIgnoreCase(config.getMode())) {
            int index = LocalDate.now().getDayOfYear() % pool.size();
            fortune = pool.get(index);
        } else {
            fortune = pool.get(new Random().nextInt(pool.size()));
        }
        return new FortuneResult(fortune, pool);
    }

    private HomeSectionConfig loadSectionConfig(String key, HomeSectionConfig fallback) {
        Optional<String> json = portalConfigService.getConfigValue(key);
        if (json.isPresent() && StringUtils.hasText(json.get())) {
            try {
                HomeSectionConfig config = objectMapper.readValue(json.get(), HomeSectionConfig.class);
                normalizeSectionConfig(config, fallback);
                return config;
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private GameCenterConfig loadGameCenterConfig() {
        Optional<String> json = portalConfigService.getConfigValue(KEY_GAME_CENTER);
        GameCenterConfig fallback = defaultGameCenterConfig();
        if (json.isPresent() && StringUtils.hasText(json.get())) {
            try {
                GameCenterConfig config = objectMapper.readValue(json.get(), GameCenterConfig.class);
                if (config.getHot() == null) {
                    config.setHot(defaultSectionConfig(6));
                }
                if (config.getUpcoming() == null) {
                    config.setUpcoming(defaultSectionConfig(6));
                }
                return config;
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private FortuneConfig loadFortuneConfig() {
        Optional<String> json = portalConfigService.getConfigValue(KEY_FORTUNE);
        FortuneConfig fallback = defaultFortuneConfig();
        if (json.isPresent() && StringUtils.hasText(json.get())) {
            try {
                FortuneConfig config = objectMapper.readValue(json.get(), FortuneConfig.class);
                if (config.getItems() == null) {
                    config.setItems(fallback.getItems());
                }
                if (!StringUtils.hasText(config.getMode())) {
                    config.setMode(fallback.getMode());
                }
                if (config.getEnabled() == null) {
                    config.setEnabled(true);
                }
                return config;
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private void normalizeSectionConfig(HomeSectionConfig config, HomeSectionConfig fallback) {
        if (config.getEnabled() == null) {
            config.setEnabled(fallback.getEnabled());
        }
        if (!StringUtils.hasText(config.getMode())) {
            config.setMode(fallback.getMode());
        }
        if (config.getItems() == null) {
            config.setItems(new ArrayList<>());
        }
        if (config.getRule() == null) {
            config.setRule(fallback.getRule());
        }
        if (config.getRule().getSize() == null) {
            config.getRule().setSize(fallback.getRule().getSize());
        }
        if (config.getRule().getContentTypes() == null) {
            config.getRule().setContentTypes(new ArrayList<>());
        }
    }

    private HomeSectionConfig defaultSectionConfig() {
        return defaultSectionConfig(8);
    }

    private HomeSectionConfig defaultSectionConfig(int size) {
        HomeSectionConfig config = new HomeSectionConfig();
        config.setEnabled(true);
        config.setMode("manual");
        config.setItems(new ArrayList<>());
        Rule rule = new Rule();
        rule.setContentTypes(new ArrayList<>());
        rule.setSize(size);
        rule.setOrderBy("updateTime");
        config.setRule(rule);
        return config;
    }

    private GameCenterConfig defaultGameCenterConfig() {
        GameCenterConfig config = new GameCenterConfig();
        config.setEnabled(true);
        config.setHot(defaultSectionConfig(6));
        config.setUpcoming(defaultSectionConfig(6));
        return config;
    }

    private FortuneConfig defaultFortuneConfig() {
        FortuneConfig config = new FortuneConfig();
        config.setEnabled(true);
        config.setMode("random");
        List<FortuneItem> items = new ArrayList<>();
        items.add(new FortuneItem("大吉：今日欧气爆棚！"));
        items.add(new FortuneItem("中吉：有小惊喜"));
        items.add(new FortuneItem("小吉：一切平顺"));
        items.add(new FortuneItem("凶：小心网购剁手"));
        config.setItems(items);
        return config;
    }

    private List<HomeItemRef> resolveItems(HomeSectionConfig config, int limit) {
        if (config == null) {
            return Collections.emptyList();
        }
        List<HomeItemRef> manualItems = Optional.ofNullable(config.getItems()).orElse(Collections.emptyList());
        List<HomeItemRef> resolved = new ArrayList<>();
        for (HomeItemRef item : manualItems) {
            if (item == null || item.getRefId() == null) {
                continue;
            }
            if (StringUtils.hasText(item.getTitleOverride()) || StringUtils.hasText(item.getCoverOverride())) {
                resolved.add(item);
                continue;
            }
            Content content = contentService.getById(item.getRefId());
            if (content == null) {
                continue;
            }
            item.setTitleOverride(content.getTitle());
            item.setCoverOverride(content.getCoverUrl());
            resolved.add(item);
        }
        if (!"manual".equalsIgnoreCase(config.getMode())) {
            int targetSize = config.getRule() != null && config.getRule().getSize() != null ? config.getRule().getSize() : limit;
            if (resolved.size() < targetSize) {
                Set<Long> usedIds = resolved.stream().map(HomeItemRef::getRefId).filter(Objects::nonNull).collect(Collectors.toSet());
                List<HomeItemRef> autoItems = fetchAutoItems(config.getRule(), targetSize - resolved.size(), usedIds);
                resolved.addAll(autoItems);
            }
        }
        return resolved.stream().limit(limit).collect(Collectors.toList());
    }

    private List<HomeItemRef> fetchAutoItems(Rule rule, int limit, Set<Long> excludeIds) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        List<Integer> types = Optional.ofNullable(rule).map(Rule::getContentTypes).orElse(Collections.emptyList());
        String orderBy = Optional.ofNullable(rule)
                .map(item -> StringUtils.hasText(item.getMetric()) ? item.getMetric() : item.getOrderBy())
                .orElse("updateTime");
        if ("viewCount".equalsIgnoreCase(orderBy) || "collectCount".equalsIgnoreCase(orderBy) || "likeCount".equalsIgnoreCase(orderBy)) {
            return fetchByStats(orderBy, limit, types, excludeIds);
        }
        QueryWrapper<Content> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        if (!CollectionUtils.isEmpty(types)) {
            wrapper.in("content_type", types);
        }
        if (!CollectionUtils.isEmpty(excludeIds)) {
            wrapper.notIn("id", excludeIds);
        }
        wrapper.orderByDesc("update_time");
        wrapper.last("limit " + limit);
        List<Content> contents = contentService.list(wrapper);
        return contents.stream().map(this::toItemRef).collect(Collectors.toList());
    }

    private List<HomeItemRef> fetchByStats(String metric, int limit, List<Integer> types, Set<Long> excludeIds) {
        QueryWrapper<ContentStats> wrapper = new QueryWrapper<>();
        if (!CollectionUtils.isEmpty(types)) {
            wrapper.in("content_type", types);
        }
        if (!CollectionUtils.isEmpty(excludeIds)) {
            wrapper.notIn("content_id", excludeIds);
        }
        if ("collectCount".equalsIgnoreCase(metric)) {
            wrapper.orderByDesc("collect_count");
        } else if ("likeCount".equalsIgnoreCase(metric)) {
            wrapper.orderByDesc("like_count");
        } else {
            wrapper.orderByDesc("view_count");
        }
        wrapper.last("limit " + limit);
        List<ContentStats> stats = contentStatsMapper.selectList(wrapper);
        if (CollectionUtils.isEmpty(stats)) {
            return Collections.emptyList();
        }
        List<Long> ids = stats.stream().map(ContentStats::getContentId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, Content> contentMap = contentService.listByIds(ids).stream()
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        List<HomeItemRef> refs = new ArrayList<>();
        for (Long id : ids) {
            Content content = contentMap.get(id);
            if (content == null) {
                continue;
            }
            refs.add(toItemRef(content));
        }
        return refs;
    }

    private HomeItemRef toItemRef(Content content) {
        HomeItemRef item = new HomeItemRef();
        item.setRefType("content");
        item.setRefId(content.getId());
        item.setTitleOverride(content.getTitle());
        item.setCoverOverride(content.getCoverUrl());
        return item;
    }

    private PortalHomeDTO.HomeContentItem toHomeContentItem(HomeItemRef ref) {
        if (ref == null || ref.getRefId() == null) {
            return null;
        }
        Content content = contentService.getById(ref.getRefId());
        if (content == null) {
            return null;
        }
        PortalHomeDTO.HomeContentItem item = new PortalHomeDTO.HomeContentItem();
        item.setId(content.getId());
        item.setTitle(StringUtils.hasText(ref.getTitleOverride()) ? ref.getTitleOverride() : content.getTitle());
        item.setCover(StringUtils.hasText(ref.getCoverOverride()) ? ref.getCoverOverride() : content.getCoverUrl());
        item.setType(resolveTypeLabel(content.getContentType()));
        item.setLink(resolveLink(ref, content));
        return item;
    }

    private String resolveTypeLabel(Integer contentType) {
        if (ContentType.isAnyOf(contentType, ContentType.ANIME)) {
            return "动画";
        }
        if (ContentType.isAnyOf(contentType, ContentType.COMIC)) {
            return "漫画";
        }
        if (ContentType.isAnyOf(contentType, ContentType.NOVEL)) {
            return "小说";
        }
        if (ContentType.isAnyOf(contentType, ContentType.GAME)) {
            return "游戏";
        }
        if (ContentType.isAnyOf(contentType, ContentType.MUSIC)) {
            return "音乐";
        }
        if (ContentType.isAnyOf(contentType, ContentType.VIDEO)) {
            return "视频";
        }
        return "内容";
    }

    private String resolveLink(HomeItemRef ref, Content content) {
        if (ref != null && StringUtils.hasText(ref.getLinkOverride())) {
            return ref.getLinkOverride();
        }
        if (content == null) {
            return ref != null ? ref.getLinkOverride() : null;
        }
        Integer type = content.getContentType();
        if (ContentType.isAnyOf(type, ContentType.ANIME)) {
            return "/anime/" + content.getId();
        }
        if (ContentType.isAnyOf(type, ContentType.COMIC)) {
            return "/comic/" + content.getId();
        }
        if (ContentType.isAnyOf(type, ContentType.NOVEL)) {
            return "/novel/" + content.getId();
        }
        if (ContentType.isAnyOf(type, ContentType.GAME)) {
            return "/game/" + content.getId();
        }
        if (ContentType.isAnyOf(type, ContentType.MUSIC)) {
            return "/music/" + content.getId();
        }
        return "/content/" + content.getId();
    }

    @Data
    private static class HomeSectionConfig {
        private Boolean enabled;
        private String mode;
        private List<HomeItemRef> items;
        private Rule rule;
    }

    @Data
    private static class HomeItemRef {
        private String refType;
        private Long refId;
        private String titleOverride;
        private String coverOverride;
        private String linkOverride;
        private String summaryOverride;
    }

    @Data
    private static class Rule {
        private List<Integer> contentTypes;
        private Integer size;
        private String orderBy;
        private String metric;
    }

    @Data
    private static class GameCenterConfig {
        private Boolean enabled;
        private HomeSectionConfig hot;
        private HomeSectionConfig upcoming;
    }

    @Data
    private static class FortuneConfig {
        private Boolean enabled;
        private String mode;
        private List<FortuneItem> items;
    }

    @Data
    private static class FortuneItem {
        private String text;

        FortuneItem() {
        }

        FortuneItem(String text) {
            this.text = text;
        }
    }

    @Data
    private static class FortuneResult {
        private final String fortune;
        private final List<String> fortunePool;
    }
}
