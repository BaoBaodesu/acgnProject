package com.acgn.service.impl.portal;

import com.acgn.common.ContentType;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.home.HomeAutoQuery;
import com.acgn.dto.home.HomeManualItem;
import com.acgn.dto.home.HomePreviewItem;
import com.acgn.dto.home.HomePreviewResponse;
import com.acgn.dto.home.HomeSectionConfig;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.GameNews;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.game.GameQueryService;
import com.acgn.service.portal.AdminHomeConfigService;
import com.acgn.service.portal.PortalConfigService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AdminHomeConfigServiceImpl implements AdminHomeConfigService {

    private static final List<String> CONFIG_KEYS = Arrays.asList(
            "home:carousel",
            "home:today_album",
            "home:fortune",
            "home:today_recommend",
            "home:latest",
            "home:hot_anime",
            "home:hot_comic",
            "home:hot_novel",
            "home:game_center",
            "home:latest_news",
            "home:ranking"
    );

    private static final Map<String, String> DEFAULT_TYPE_BY_KEY = new HashMap<>();

    static {
        DEFAULT_TYPE_BY_KEY.put("home:today_album", "album");
        DEFAULT_TYPE_BY_KEY.put("home:hot_anime", "anime");
        DEFAULT_TYPE_BY_KEY.put("home:hot_comic", "comic");
        DEFAULT_TYPE_BY_KEY.put("home:hot_novel", "novel");
        DEFAULT_TYPE_BY_KEY.put("home:game_center", "game");
        DEFAULT_TYPE_BY_KEY.put("home:latest_news", "news");
    }

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String CACHE_KEY = "portal:home";

    private final PortalConfigService portalConfigService;
    private final ContentService contentService;
    private final GameQueryService gameQueryService;
    private final AlbumMapper albumMapper;
    private final GameNewsMapper gameNewsMapper;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    public Map<String, HomeSectionConfig> getAllConfigs() {
        Map<String, HomeSectionConfig> result = new LinkedHashMap<>();
        for (String key : CONFIG_KEYS) {
            result.put(key, getConfig(key));
        }
        return result;
    }

    @Override
    public HomeSectionConfig getConfig(String key) {
        if (!CONFIG_KEYS.contains(key)) {
            return defaultConfig();
        }
        Optional<String> stored = portalConfigService.getConfigValue(key);
        if (!stored.isPresent()) {
            return defaultConfig();
        }
        try {
            HomeSectionConfig config = objectMapper.readValue(stored.get(), HomeSectionConfig.class);
            return normalizeConfig(config);
        } catch (Exception ex) {
            return defaultConfig();
        }
    }

    @Override
    public void saveConfig(String key, HomeSectionConfig config) {
        if (!CONFIG_KEYS.contains(key)) {
            return;
        }
        HomeSectionConfig normalized = normalizeConfig(config);
        try {
            portalConfigService.saveConfig(key, objectMapper.writeValueAsString(normalized));
        } catch (Exception ex) {
            throw new IllegalStateException("保存配置失败", ex);
        }
        redisTemplate.delete(CACHE_KEY);
    }

    @Override
    public HomePreviewResponse preview() {
        try {
            String cached = redisTemplate.opsForValue().get(CACHE_KEY);
            if (StringUtils.hasText(cached)) {
                return objectMapper.readValue(cached, HomePreviewResponse.class);
            }
        } catch (Exception ignored) {
        }

        HomePreviewResponse response = new HomePreviewResponse();
        HomeSectionConfig carousel = getConfig("home:carousel");
        response.setCarouselItems(resolveItems("home:carousel", carousel, null, carousel.getLimit()));

        HomeSectionConfig todayAlbum = getConfig("home:today_album");
        List<HomePreviewItem> albumItems = resolveItems("home:today_album", todayAlbum, "album", 1);
        response.setTodayAlbum(albumItems.isEmpty() ? null : albumItems.get(0));

        HomeSectionConfig fortune = getConfig("home:fortune");
        response.setFortune(resolveFortune(fortune));
        response.setDate(LocalDate.now().toString());

        HomeSectionConfig recommend = getConfig("home:today_recommend");
        response.setRecommendList(resolveItems("home:today_recommend", recommend, null, recommend.getLimit()));

        HomeSectionConfig latest = getConfig("home:latest");
        response.setLatestList(resolveItems("home:latest", latest, null, latest.getLimit()));

        HomeSectionConfig hotAnime = getConfig("home:hot_anime");
        response.setAnimeList(resolveItems("home:hot_anime", hotAnime, "anime", hotAnime.getLimit()));

        HomeSectionConfig hotComic = getConfig("home:hot_comic");
        response.setComicsList(resolveItems("home:hot_comic", hotComic, "comic", hotComic.getLimit()));

        HomeSectionConfig hotNovel = getConfig("home:hot_novel");
        response.setNovelsList(resolveItems("home:hot_novel", hotNovel, "novel", hotNovel.getLimit()));

        HomeSectionConfig gameCenter = getConfig("home:game_center");
        response.setShowGames(resolveItems("home:game_center", gameCenter, "game", gameCenter.getLimit()));

        HomeSectionConfig latestNews = getConfig("home:latest_news");
        response.setGameNews(resolveItems("home:latest_news", latestNews, "news", latestNews.getLimit()));

        HomeSectionConfig ranking = getConfig("home:ranking");
        response.setRankingList(resolveItems("home:ranking", ranking, null, ranking.getLimit()));

        try {
            redisTemplate.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(response), 10, TimeUnit.MINUTES);
        } catch (Exception ignored) {
        }

        return response;
    }

    private HomeSectionConfig defaultConfig() {
        return new HomeSectionConfig();
    }

    private HomeSectionConfig normalizeConfig(HomeSectionConfig config) {
        HomeSectionConfig normalized = config == null ? new HomeSectionConfig() : config;
        if (normalized.getEnable() == null) {
            normalized.setEnable(Boolean.TRUE);
        }
        if (!StringUtils.hasText(normalized.getMode())) {
            normalized.setMode("manual");
        }
        if (normalized.getLimit() == null || normalized.getLimit() <= 0) {
            normalized.setLimit(6);
        }
        if (normalized.getManualItems() == null) {
            normalized.setManualItems(new ArrayList<>());
        }
        if (normalized.getAutoQuery() == null) {
            normalized.setAutoQuery(new HomeAutoQuery());
        }
        if (normalized.getAutoQuery().getFilters() == null) {
            normalized.getAutoQuery().setFilters(new HashMap<>());
        }
        return normalized;
    }

    private String resolveFortune(HomeSectionConfig config) {
        if (config == null || !Boolean.TRUE.equals(config.getEnable())) {
            return "";
        }
        List<HomeManualItem> manualItems = config.getManualItems();
        if (manualItems != null && !manualItems.isEmpty()) {
            HomeManualItem item = manualItems.get(0);
            if (item != null && StringUtils.hasText(item.getTitle())) {
                return item.getTitle();
            }
        }
        return "今日好运，事事顺心";
    }

    private List<HomePreviewItem> resolveItems(String key, HomeSectionConfig config, String defaultType, Integer limit) {
        if (config == null || !Boolean.TRUE.equals(config.getEnable())) {
            return Collections.emptyList();
        }
        if (!isWithinSchedule(config)) {
            return Collections.emptyList();
        }
        int capped = limit == null ? 0 : limit;
        if (capped <= 0) {
            capped = config.getLimit();
        }
        String mode = StringUtils.hasText(config.getMode()) ? config.getMode().toLowerCase(Locale.ENGLISH) : "manual";
        List<HomePreviewItem> result = new ArrayList<>();
        if ("manual".equals(mode) || "mix".equals(mode)) {
            result.addAll(resolveManualItems(config.getManualItems()));
        }
        if ("auto".equals(mode) || "mix".equals(mode)) {
            int remaining = Math.max(capped - result.size(), 0);
            if (remaining > 0) {
                List<HomePreviewItem> autoItems = resolveAutoItems(key, config.getAutoQuery(), defaultType, remaining);
                mergeUnique(result, autoItems);
            }
        }
        if (result.size() > capped && capped > 0) {
            return new ArrayList<>(result.subList(0, capped));
        }
        return result;
    }

    private void mergeUnique(List<HomePreviewItem> base, List<HomePreviewItem> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        List<String> existingKeys = base.stream()
                .map(item -> buildKey(item.getType(), item.getId()))
                .collect(Collectors.toList());
        for (HomePreviewItem item : candidates) {
            String key = buildKey(item.getType(), item.getId());
            if (!existingKeys.contains(key)) {
                existingKeys.add(key);
                base.add(item);
            }
        }
    }

    private String buildKey(String type, Long id) {
        return (type == null ? "" : type) + "-" + (id == null ? "" : id.toString());
    }

    private List<HomePreviewItem> resolveManualItems(List<HomeManualItem> manualItems) {
        if (manualItems == null || manualItems.isEmpty()) {
            return Collections.emptyList();
        }
        List<HomePreviewItem> result = new ArrayList<>();
        for (HomeManualItem item : manualItems) {
            HomePreviewItem mapped = resolveManualItem(item);
            if (mapped != null) {
                result.add(mapped);
            }
        }
        return result;
    }

    private HomePreviewItem resolveManualItem(HomeManualItem item) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String type = normalizeType(item.getType());
        if (!StringUtils.hasText(type)) {
            return null;
        }
        switch (type) {
            case "anime":
                return resolveContentItem(item, ContentType.ANIME, "anime");
            case "comic":
                return resolveContentItem(item, ContentType.COMIC, "comic");
            case "novel":
                return resolveContentItem(item, ContentType.NOVEL, "novel");
            case "game":
                return resolveGameItem(item);
            case "music":
            case "album":
                return resolveAlbumItem(item);
            case "news":
                return resolveNewsItem(item);
            case "video":
                return resolveContentItem(item, ContentType.VIDEO, "video");
            default:
                return resolveContentItem(item, null, type);
        }
    }

    private HomePreviewItem resolveContentItem(HomeManualItem item, ContentType type, String typeLabel) {
        if (item == null || item.getId() == null) {
            return null;
        }
        Optional<Content> contentOptional;
        if (type == null) {
            contentOptional = Optional.ofNullable(contentService.getById(item.getId()));
        } else {
            contentOptional = contentService.findByIdIfType(item.getId(), type);
        }
        Content content = contentOptional.orElse(null);
        if (content == null) {
            return null;
        }
        HomePreviewItem preview = new HomePreviewItem();
        preview.setId(content.getId());
        preview.setTitle(StringUtils.hasText(item.getTitle()) ? item.getTitle() : content.getTitle());
        String cover = StringUtils.hasText(item.getCover()) ? item.getCover() : content.getCoverUrl();
        preview.setCover(cover);
        preview.setImage(cover);
        preview.setType(typeLabel);
        preview.setSummary(preview.getTitle());
        return preview;
    }

    private HomePreviewItem resolveGameItem(HomeManualItem item) {
        try {
            GameDetailVO detail = gameQueryService.getGameDetail(item.getId());
            if (detail == null) {
                return null;
            }
            HomePreviewItem preview = new HomePreviewItem();
            preview.setId(detail.getId());
            preview.setTitle(StringUtils.hasText(item.getTitle()) ? item.getTitle() : detail.getTitle());
            String cover = StringUtils.hasText(item.getCover()) ? item.getCover() : detail.getCoverUrl();
            preview.setCover(cover);
            preview.setImage(cover);
            preview.setType("game");
            preview.setSummary(preview.getTitle());
            return preview;
        } catch (Exception ex) {
            return null;
        }
    }

    private HomePreviewItem resolveAlbumItem(HomeManualItem item) {
        Album album = albumMapper.selectById(item.getId());
        if (album == null) {
            return null;
        }
        HomePreviewItem preview = new HomePreviewItem();
        preview.setId(album.getId());
        preview.setTitle(StringUtils.hasText(item.getTitle()) ? item.getTitle() : album.getTitle());
        String cover = StringUtils.hasText(item.getCover()) ? item.getCover() : album.getCoverUrl();
        preview.setCover(cover);
        preview.setImage(cover);
        preview.setType("album");
        preview.setSummary(preview.getTitle());
        return preview;
    }

    private HomePreviewItem resolveNewsItem(HomeManualItem item) {
        GameNews news = gameNewsMapper.selectById(item.getId());
        if (news == null) {
            return null;
        }
        HomePreviewItem preview = new HomePreviewItem();
        preview.setId(news.getId());
        preview.setTitle(StringUtils.hasText(item.getTitle()) ? item.getTitle() : news.getTitle());
        String cover = StringUtils.hasText(item.getCover()) ? item.getCover() : news.getCoverUrl();
        preview.setCover(cover);
        preview.setImage(cover);
        preview.setType("news");
        preview.setSummary(StringUtils.hasText(news.getSummary()) ? news.getSummary() : preview.getTitle());
        return preview;
    }

    private List<HomePreviewItem> resolveAutoItems(String key, HomeAutoQuery autoQuery, String defaultType, int limit) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        String normalizedType = StringUtils.hasText(defaultType) ? defaultType : DEFAULT_TYPE_BY_KEY.get(key);
        if ("news".equalsIgnoreCase(normalizedType)) {
            return resolveAutoNews(autoQuery, limit);
        }
        if ("album".equalsIgnoreCase(normalizedType) || "music".equalsIgnoreCase(normalizedType)) {
            return resolveAutoAlbums(autoQuery, limit);
        }
        return resolveAutoContent(autoQuery, normalizedType, limit);
    }

    private List<HomePreviewItem> resolveAutoContent(HomeAutoQuery autoQuery, String type, int limit) {
        LambdaQueryWrapper<Content> wrapper = new LambdaQueryWrapper<>();
        Integer status = getIntegerFilter(autoQuery, "status");
        if (status != null) {
            wrapper.eq(Content::getStatus, status);
        }
        if (StringUtils.hasText(type)) {
            ContentType contentType = mapTypeToContentType(type);
            if (contentType != null) {
                wrapper.eq(Content::getContentType, contentType.getCode());
            }
        }
        LocalDateTime since = resolveWindowStart(autoQuery);
        if (since != null) {
            wrapper.ge(Content::getUpdateTime, since);
        }
        applyContentSort(wrapper, autoQuery);
        wrapper.last("limit " + limit);
        List<Content> list = contentService.list(wrapper);
        return list.stream().map(content -> {
            HomePreviewItem item = new HomePreviewItem();
            item.setId(content.getId());
            item.setTitle(content.getTitle());
            item.setCover(content.getCoverUrl());
            item.setImage(content.getCoverUrl());
            item.setType(mapContentType(content.getContentType()));
            item.setSummary(content.getTitle());
            return item;
        }).collect(Collectors.toList());
    }

    private void applyContentSort(LambdaQueryWrapper<Content> wrapper, HomeAutoQuery autoQuery) {
        String sortKey = autoQuery == null ? null : autoQuery.getSortKey();
        if (!StringUtils.hasText(sortKey) || "updatedAt".equals(sortKey)) {
            wrapper.orderByDesc(Content::getUpdateTime);
            return;
        }
        if ("createdAt".equals(sortKey)) {
            wrapper.orderByDesc(Content::getCreateTime);
            return;
        }
        wrapper.orderByDesc(Content::getUpdateTime);
    }

    private List<HomePreviewItem> resolveAutoAlbums(HomeAutoQuery autoQuery, int limit) {
        QueryWrapper<Album> wrapper = new QueryWrapper<>();
        Integer status = getIntegerFilter(autoQuery, "status");
        if (status != null) {
            wrapper.eq("status", status);
        }
        LocalDateTime since = resolveWindowStart(autoQuery);
        if (since != null) {
            wrapper.ge("update_time", since);
        }
        wrapper.orderByDesc("update_time").last("limit " + limit);
        List<Album> list = albumMapper.selectList(wrapper);
        return list.stream().map(album -> {
            HomePreviewItem item = new HomePreviewItem();
            item.setId(album.getId());
            item.setTitle(album.getTitle());
            item.setCover(album.getCoverUrl());
            item.setImage(album.getCoverUrl());
            item.setType("album");
            item.setSummary(album.getTitle());
            return item;
        }).collect(Collectors.toList());
    }

    private List<HomePreviewItem> resolveAutoNews(HomeAutoQuery autoQuery, int limit) {
        QueryWrapper<GameNews> wrapper = new QueryWrapper<>();
        LocalDateTime since = resolveWindowStart(autoQuery);
        if (since != null) {
            wrapper.ge("update_time", since);
        }
        String sortKey = autoQuery == null ? null : autoQuery.getSortKey();
        if ("hotScore".equals(sortKey)) {
            wrapper.orderByDesc("hot_score");
        } else if ("viewCount".equals(sortKey)) {
            wrapper.orderByDesc("view_count");
        } else {
            wrapper.orderByDesc("update_time");
        }
        wrapper.last("limit " + limit);
        List<GameNews> list = gameNewsMapper.selectList(wrapper);
        return list.stream().map(news -> {
            HomePreviewItem item = new HomePreviewItem();
            item.setId(news.getId());
            item.setTitle(news.getTitle());
            item.setCover(news.getCoverUrl());
            item.setImage(news.getCoverUrl());
            item.setType("news");
            item.setSummary(StringUtils.hasText(news.getSummary()) ? news.getSummary() : news.getTitle());
            return item;
        }).collect(Collectors.toList());
    }

    private Integer getIntegerFilter(HomeAutoQuery autoQuery, String key) {
        if (autoQuery == null || autoQuery.getFilters() == null) {
            return null;
        }
        Object val = autoQuery.getFilters().get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        try {
            return Integer.parseInt(val.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDateTime resolveWindowStart(HomeAutoQuery autoQuery) {
        if (autoQuery == null || autoQuery.getWindowDays() == null) {
            return null;
        }
        int days = autoQuery.getWindowDays();
        if (days <= 0) {
            return null;
        }
        return LocalDateTime.now().minusDays(days);
    }

    private boolean isWithinSchedule(HomeSectionConfig config) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = parseDateTime(config.getStartAt());
        LocalDateTime end = parseDateTime(config.getEndAt());
        if (start != null && now.isBefore(start)) {
            return false;
        }
        if (end != null && now.isAfter(end)) {
            return false;
        }
        return true;
    }

    private LocalDateTime parseDateTime(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            return null;
        }
        return type.trim().toLowerCase(Locale.ENGLISH);
    }

    private String mapContentType(Integer contentType) {
        if (contentType == null) {
            return "content";
        }
        if (ContentType.ANIME.getCode() == contentType) {
            return "anime";
        }
        if (ContentType.VIDEO.getCode() == contentType) {
            return "video";
        }
        if (ContentType.COMIC.getCode() == contentType) {
            return "comic";
        }
        if (ContentType.NOVEL.getCode() == contentType) {
            return "novel";
        }
        if (ContentType.GAME.getCode() == contentType) {
            return "game";
        }
        if (ContentType.MUSIC.getCode() == contentType) {
            return "music";
        }
        return "content";
    }

    private ContentType mapTypeToContentType(String type) {
        if (!StringUtils.hasText(type)) {
            return null;
        }
        String normalized = type.trim().toLowerCase(Locale.ENGLISH);
        switch (normalized) {
            case "anime":
                return ContentType.ANIME;
            case "video":
                return ContentType.VIDEO;
            case "comic":
                return ContentType.COMIC;
            case "novel":
                return ContentType.NOVEL;
            case "game":
                return ContentType.GAME;
            case "music":
                return ContentType.MUSIC;
            default:
                return null;
        }
    }
}
