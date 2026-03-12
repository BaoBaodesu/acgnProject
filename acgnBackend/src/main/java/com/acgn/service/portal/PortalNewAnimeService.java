package com.acgn.service.portal;

import com.acgn.common.ContentType;
import com.acgn.dto.schedule.WeeklyScheduleView;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.VideoEpisode;
import com.acgn.mapper.AnimeDetailMapper;
import com.acgn.mapper.AnimeMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PortalNewAnimeService {

    private static final String CONFIG_KEY = "portal_new_anime";
    private static final String DEFAULT_TITLE = "本季新番";

    private static final int RANKING_LIMIT = 20;

    private final PortalConfigService portalConfigService;
    private final ContentService contentService;
    private final ContentStatsService contentStatsService;
    private final AnimeMapper animeMapper;
    private final AnimeDetailMapper animeDetailMapper;
    private final ContentWeeklyScheduleService contentWeeklyScheduleService;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ObjectMapper objectMapper;

    private static final Map<String, TagInfo> TYPE_TAG_MAP = new ConcurrentHashMap<>();

    private static final List<SeasonPreset> SEASON_PRESETS = Collections.unmodifiableList(Arrays.asList(
            new SeasonPreset("winter", "冬季"),
            new SeasonPreset("spring", "春季"),
            new SeasonPreset("summer", "夏季"),
            new SeasonPreset("autumn", "秋季")));

    static {
        TYPE_TAG_MAP.put("continue", new TagInfo("续作", "tag-continue"));
        TYPE_TAG_MAP.put("sequel", new TagInfo("续作", "tag-continue"));
        TYPE_TAG_MAP.put("ongoing", new TagInfo("续作", "tag-continue"));
        TYPE_TAG_MAP.put("new", new TagInfo("新作", "tag-new"));
        TYPE_TAG_MAP.put("original", new TagInfo("新作", "tag-new"));
        TYPE_TAG_MAP.put("fresh", new TagInfo("新作", "tag-new"));
    }

    public PortalNewAnimeResponse getPortalResponse() {
        StoredConfig config = loadConfig();
        return buildPortalResponse(config);
    }

    public AdminNewAnimeResponse getAdminResponse() {
        StoredConfig config = loadConfig();
        return buildAdminResponse(config, null);
    }

    public AdminNewAnimeResponse saveSeason(SaveSeasonRequest request) {
        StoredConfig config = loadConfig();
        StoredSeason season = upsertSeason(config, request);
        persistConfig(config);
        return buildAdminResponse(config, season.getId());
    }

    public AdminNewAnimeResponse setActiveSeason(SetActiveSeasonRequest request) {
        if (request == null || !StringUtils.hasText(request.getSeasonId())) {
            throw new IllegalArgumentException("seasonId 不能为空");
        }
        StoredConfig config = loadConfig();
        if (CollectionUtils.isEmpty(config.getSeasons())) {
            return buildAdminResponse(config, null);
        }
        String targetId = request.getSeasonId().trim();
        StoredSeason target = config.getSeasons().stream()
                .filter(season -> targetId.equals(season.getId()))
                .findFirst()
                .orElse(null);
        if (target == null) {
            throw new IllegalArgumentException("指定季度不存在");
        }
        config.setActiveSeasonId(target.getId());
        if (StringUtils.hasText(target.getTitle())) {
            config.setTitle(target.getTitle());
        }
        persistConfig(config);
        return buildAdminResponse(config, target.getId());
    }

    public AdminNewAnimeResponse deleteSeason(String seasonId) {
        StoredConfig config = loadConfig();
        if (!StringUtils.hasText(seasonId) || CollectionUtils.isEmpty(config.getSeasons())) {
            return buildAdminResponse(config, config.getActiveSeasonId());
        }
        String targetId = seasonId.trim();
        boolean removed = config.getSeasons().removeIf(season -> targetId.equals(season.getId()));
        if (!removed) {
            return buildAdminResponse(config, config.getActiveSeasonId());
        }
        if (StringUtils.hasText(config.getActiveSeasonId()) && targetId.equals(config.getActiveSeasonId())) {
            config.setActiveSeasonId(null);
        }
        persistConfig(config);
        return buildAdminResponse(config, config.getActiveSeasonId());
    }

    /**
     * 新番排行榜：优先从活跃季度取新番 ID，按综合热度排序；无季度时兜底为最近更新番剧按热度排序。
     * 热门番剧榜：全量番剧按综合热度排序。
     */
    public AnimeRankingResponse getAnimeRanking() {
        StoredConfig config = loadConfig();
        List<Long> newAnimeIds = getActiveSeasonContentIds(config);

        List<AnimeRankItem> newRank;
        if (!CollectionUtils.isEmpty(newAnimeIds)) {
            newRank = buildRankByIds(newAnimeIds);
        } else {
            newRank = buildRankByLatestUpdated();
        }

        List<AnimeRankItem> hotRank = buildHotRank();

        AnimeRankingResponse resp = new AnimeRankingResponse();
        resp.setNewRank(newRank != null ? newRank : Collections.emptyList());
        resp.setHotRank(hotRank != null ? hotRank : Collections.emptyList());
        return resp;
    }

    /** 从配置中提取活跃季度下所有 contentId */
    private List<Long> getActiveSeasonContentIds(StoredConfig config) {
        if (config == null || !StringUtils.hasText(config.getActiveSeasonId()) || CollectionUtils.isEmpty(config.getSeasons())) {
            return Collections.emptyList();
        }
        String activeId = config.getActiveSeasonId().trim();
        return config.getSeasons().stream()
                .filter(season -> activeId.equals(season.getId()))
                .findFirst()
                .map(season -> {
                    if (CollectionUtils.isEmpty(season.getList())) {
                        return Collections.<Long>emptyList();
                    }
                    return season.getList().stream()
                            .map(StoredSeasonItem::getContentId)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());
                })
                .orElse(Collections.emptyList());
    }

    /** 综合热度分：view*0.8 + like*1.5 + collect*3.0 + comment*1.2 + share*1.0 */
    private double calcHotScore(ContentStats stats) {
        if (stats == null) {
            return 0.0;
        }
        long v = stats.getViewCount() != null ? stats.getViewCount() : 0L;
        long like = stats.getLikeCount() != null ? stats.getLikeCount() : 0L;
        long collect = stats.getCollectCount() != null ? stats.getCollectCount() : 0L;
        long comment = stats.getCommentCount() != null ? stats.getCommentCount() : 0L;
        long share = stats.getShareCount() != null ? stats.getShareCount() : 0L;
        return v * 0.8 + like * 1.5 + collect * 3.0 + comment * 1.2 + share * 1.0;
    }

    /** 给定番剧 ID 列表，查 content_stats 计算热度分并排序，取前 RANKING_LIMIT */
    private List<AnimeRankItem> buildRankByIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyList();
        }
        List<Content> contents = contentService.lambdaQuery()
                .in(Content::getId, ids)
                .eq(Content::getContentType, ContentType.ANIME.getCode())
                .list();
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }
        List<Long> contentIds = contents.stream().map(Content::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, Content> contentMap = contents.stream().collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        Map<Long, Anime> animeMap = animeMapper.selectBatchIds(contentIds).stream().collect(Collectors.toMap(Anime::getId, Function.identity(), (a, b) -> a));
        List<ContentStats> statsList = contentStatsService.lambdaQuery().in(ContentStats::getContentId, contentIds).list();
        Map<Long, ContentStats> statsMap = statsList.stream().collect(Collectors.toMap(ContentStats::getContentId, Function.identity(), (a, b) -> a));

        List<AnimeRankItem> items = new ArrayList<>();
        for (Long id : contentIds) {
            Content c = contentMap.get(id);
            if (c == null) continue;
            Anime a = animeMap.get(id);
            ContentStats s = statsMap.get(id);
            double hotScore = calcHotScore(s);
            AnimeRankItem item = new AnimeRankItem();
            item.setId(id);
            item.setTitle(c.getTitle() != null ? c.getTitle() : "未命名番剧");
            item.setCover(c.getCoverUrl());
            item.setReleaseDate(a != null && a.getReleaseDate() != null ? a.getReleaseDate().toString() : null);
            long viewCount = s != null && s.getViewCount() != null ? s.getViewCount() : 0L;
            item.setViewCount(viewCount);
            item.setLikeCount(s != null && s.getLikeCount() != null ? s.getLikeCount() : 0L);
            item.setCollectCount(s != null && s.getCollectCount() != null ? s.getCollectCount() : 0L);
            item.setHotScore(hotScore);
            item.setExtra("热度：" + Math.round(hotScore) + " | 播放：" + viewCount);
            items.add(item);
        }
        return items.stream()
                .sorted(Comparator.comparingDouble((AnimeRankItem item) -> item.getHotScore() != null ? item.getHotScore() : 0.0).reversed())
                .limit(RANKING_LIMIT)
                .collect(Collectors.toList());
    }

    /** 兜底：最近更新的番剧，按综合热度排序取前 RANKING_LIMIT */
    private List<AnimeRankItem> buildRankByLatestUpdated() {
        List<Content> contents = contentService.lambdaQuery()
                .eq(Content::getContentType, ContentType.ANIME.getCode())
                .orderByDesc(Content::getUpdateTime)
                .last("LIMIT 100")
                .list();
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }
        List<Long> ids = contents.stream().map(Content::getId).filter(Objects::nonNull).collect(Collectors.toList());
        return buildRankByIds(ids);
    }

    /** 全量番剧按综合热度排序取前 RANKING_LIMIT */
    private List<AnimeRankItem> buildHotRank() {
        List<Content> contents = contentService.lambdaQuery()
                .eq(Content::getContentType, ContentType.ANIME.getCode())
                .list();
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }
        List<Long> ids = contents.stream().map(Content::getId).filter(Objects::nonNull).collect(Collectors.toList());
        return buildRankByIds(ids);
    }

    private StoredConfig loadConfig() {
        Optional<String> json = portalConfigService.getConfigValue(CONFIG_KEY);
        if (json.isPresent() && StringUtils.hasText(json.get())) {
            try {
                StoredConfig config = objectMapper.readValue(json.get(), StoredConfig.class);
                if (config.getSeasons() == null) {
                    config.setSeasons(new ArrayList<>());
                }
                return config;
            } catch (Exception ignored) {
            }
        }
        StoredConfig config = new StoredConfig();
        config.setTitle(DEFAULT_TITLE);
        config.setSeasons(new ArrayList<>());
        return config;
    }

    private void persistConfig(StoredConfig config) {
        try {
            portalConfigService.saveConfig(CONFIG_KEY, objectMapper.writeValueAsString(config));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("保存新番配置失败", e);
        }
    }

    private StoredSeason upsertSeason(StoredConfig config, SaveSeasonRequest request) {
        if (config.getSeasons() == null) {
            config.setSeasons(new ArrayList<>());
        }
        String seasonId = resolveSeasonId(request);
        StoredSeason season = config.getSeasons().stream()
                .filter(item -> seasonId.equals(item.getId()))
                .findFirst()
                .orElseGet(() -> {
                    StoredSeason created = new StoredSeason();
                    created.setId(seasonId);
                    config.getSeasons().add(created);
                    return created;
                });

        season.setYear(request.getYear());
        season.setSeason(normalizeSeason(request.getSeason()));
        season.setTitle(StringUtils.hasText(request.getTitle())
                ? request.getTitle().trim()
                : buildSeasonTitle(request.getYear(), season.getSeason()));
        season.setDescription(Optional.ofNullable(request.getDescription()).orElse(""));
        season.setList(buildStoredItems(request.getList()));
        return season;
    }

    private List<StoredSeasonItem> buildStoredItems(List<SeasonAnimePayload> payloads) {
        if (CollectionUtils.isEmpty(payloads)) {
            return new ArrayList<>();
        }
        LinkedHashMap<Long, StoredSeasonItem> map = new LinkedHashMap<>();
        List<Long> ids = payloads.stream()
                .map(SeasonAnimePayload::getContentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> validIds = fetchValidAnimeIds(ids);
        for (SeasonAnimePayload payload : payloads) {
            Long id = payload.getContentId();
            if (id == null || !validIds.contains(id)) {
                continue;
            }
            StoredSeasonItem item = new StoredSeasonItem();
            item.setContentId(id);
            item.setType(normalizeType(payload.getType()));
            item.setBroadcastStatus(normalizeBroadcastStatus(payload.getBroadcastStatus()));
            item.setLatestEpisode(payload.getLatestEpisode());
            map.put(id, item);
        }
        return new ArrayList<>(map.values());
    }

    private Set<Long> fetchValidAnimeIds(Collection<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptySet();
        }
        return contentService.lambdaQuery()
                .in(Content::getId, ids)
                .eq(Content::getContentType, ContentType.ANIME.getCode())
                .list()
                .stream()
                .map(Content::getId)
                .collect(Collectors.toSet());
    }

    private String resolveSeasonId(SaveSeasonRequest request) {
        if (StringUtils.hasText(request.getSeasonId())) {
            return request.getSeasonId().trim();
        }
        if (request.getYear() != null && StringUtils.hasText(request.getSeason())) {
            return request.getYear() + "-" + normalizeSeason(request.getSeason());
        }
        return UUID.randomUUID().toString();
    }

    private String normalizeSeason(String season) {
        if (!StringUtils.hasText(season)) {
            return "winter";
        }
        String lower = season.trim().toLowerCase();
        switch (lower) {
            case "winter":
            case "spring":
            case "summer":
            case "autumn":
                return lower;
            case "fall":
                return "autumn";
            default:
                return "winter";
        }
    }

    private String buildSeasonTitle(Integer year, String season) {
        String label = SEASON_PRESETS.stream()
                .filter(preset -> preset.getValue().equals(season))
                .map(SeasonPreset::getLabel)
                .findFirst()
                .orElse("季");
        return (year != null ? year + "年" : "") + label + "新番";
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            return "new";
        }
        String lower = type.trim().toLowerCase();
        if (TYPE_TAG_MAP.containsKey(lower)) {
            return lower.equals("sequel") || lower.equals("ongoing") ? "continue" : lower;
        }
        return "new";
    }

    private String normalizeBroadcastStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        String lower = status.trim().toLowerCase();
        if ("upcoming".equals(lower) || "airing".equals(lower) || "completed".equals(lower)) {
            return lower;
        }
        return null;
    }

    private PortalNewAnimeResponse buildPortalResponse(StoredConfig config) {
        Map<Long, Content> contentMap = buildContentMap(config);
        Map<Long, Anime> animeMap = buildAnimeMap(contentMap.values());
        Map<Long, AnimeDetail> detailMap = buildAnimeDetailMap(animeMap.values());
        Map<Long, WeeklyScheduleView> scheduleMap = buildScheduleMap(contentMap.values());

        List<SeasonView> seasonViews = config.getSeasons().stream()
                .sorted(Comparator.comparing(StoredSeason::getYear, Comparator.nullsLast(Integer::compareTo)).reversed())
                .map(season -> toSeasonView(season, contentMap, animeMap, detailMap, scheduleMap))
                .collect(Collectors.toList());

        PortalNewAnimeResponse response = new PortalNewAnimeResponse();
        response.setSeasons(seasonViews);
        response.setTitle(StringUtils.hasText(config.getTitle()) ? config.getTitle() : DEFAULT_TITLE);

        SeasonView activeSeason = findConfiguredActiveSeason(seasonViews, config.getActiveSeasonId());
        response.setActiveSeasonId(activeSeason != null ? activeSeason.getId() : null);
        response.setSeasonKey(response.getActiveSeasonId());
        response.setActiveTitle(activeSeason != null && StringUtils.hasText(activeSeason.getTitle())
                ? activeSeason.getTitle()
                : response.getTitle());

        List<SeasonItemView> activeList = activeSeason != null ? activeSeason.getList() : Collections.emptyList();
        if (CollectionUtils.isEmpty(activeList)) {
            List<SeasonItemView> fallbackList = buildFallbackListByUpdateTime();
            response.setFallbackList(fallbackList);
            response.setActiveList(fallbackList);
            response.setList(fallbackList);
            if (StringUtils.hasText(response.getTitle())) {
                response.setActiveTitle(response.getTitle());
            }
        } else {
            response.setActiveList(activeList);
            response.setFallbackList(activeList);
            response.setList(activeList);
        }
        return response;
    }

    /** 无上架番剧时按 content.update_time 倒序取最近 20 条作为兜底列表 */
    private List<SeasonItemView> buildFallbackListByUpdateTime() {
        List<Content> contents = contentService.lambdaQuery()
                .eq(Content::getContentType, ContentType.ANIME.getCode())
                .orderByDesc(Content::getUpdateTime)
                .last("LIMIT 20")
                .list();
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }
        List<Long> ids = contents.stream().map(Content::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, Content> contentMap = contents.stream().collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        Map<Long, Anime> animeMap = animeMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(Anime::getId, Function.identity(), (a, b) -> a));
        Map<Long, AnimeDetail> detailMap = animeDetailMapper.selectList(
                Wrappers.<AnimeDetail>lambdaQuery().in(AnimeDetail::getAnimeId, ids))
                .stream().collect(Collectors.toMap(AnimeDetail::getAnimeId, Function.identity(), (a, b) -> a));
        List<WeeklyScheduleView> scheduleList = contentWeeklyScheduleService.listActiveByContentType(ContentType.ANIME.getCode());
        Map<Long, WeeklyScheduleView> scheduleMap = scheduleList.stream()
                .filter(v -> v.getContentId() != null && ids.contains(v.getContentId()))
                .collect(Collectors.toMap(WeeklyScheduleView::getContentId, Function.identity(), (a, b) -> a));

        List<SeasonItemView> result = new ArrayList<>();
        for (Long id : ids) {
            Content c = contentMap.get(id);
            if (c == null) continue;
            SeasonItemView view = toSeasonItemFromContent(
                    c,
                    animeMap.get(id),
                    detailMap.get(id),
                    scheduleMap.get(id));
            if (view != null) {
                result.add(view);
            }
        }
        return result;
    }

    private SeasonItemView toSeasonItemFromContent(Content content,
                                                    Anime anime,
                                                    AnimeDetail detail,
                                                    WeeklyScheduleView schedule) {
        if (content == null) return null;
        TagInfo tag = TYPE_TAG_MAP.getOrDefault("new", new TagInfo("新作", "tag-new"));
        SeasonItemView view = new SeasonItemView();
        view.setId(content.getId());
        view.setContentId(content.getId());
        view.setTitle(content.getTitle());
        view.setCover(content.getCoverUrl());
        view.setType("new");
        view.setTag(tag.getLabel());
        view.setTagClass(tag.getClassName());
        if (anime != null) {
            view.setRegion(anime.getRegion());
            LocalDate releaseDate = anime.getReleaseDate();
            view.setReleaseDate(releaseDate != null ? releaseDate.toString() : null);
            view.setTotalEpisodes(anime.getTotalEpisodes());
        }
        if (detail != null && StringUtils.hasText(detail.getSummary())) {
            String summary = detail.getSummary().trim();
            if (summary.length() > 80) summary = summary.substring(0, 80);
            view.setSummary(summary);
        }
        if (schedule != null) {
            view.setWeekday(schedule.getWeekday());
            LocalTime timeOfDay = schedule.getTimeOfDay();
            view.setTimeOfDay(timeOfDay != null ? timeOfDay.toString() : null);
        }
        view.setBroadcastStatus(null);
        view.setLatestEpisode(null);
        return view;
    }

    private AdminNewAnimeResponse buildAdminResponse(StoredConfig config, String preferredSeasonId) {
        PortalNewAnimeResponse portalResponse = buildPortalResponse(config);
        AdminNewAnimeResponse response = new AdminNewAnimeResponse();
        response.copyFrom(portalResponse);
        response.setSeasonPresets(SEASON_PRESETS);

        String currentId = StringUtils.hasText(preferredSeasonId)
                ? preferredSeasonId
                : Optional.ofNullable(portalResponse.getActiveSeasonId()).orElse(null);
        SeasonView currentSeason = findActiveSeason(portalResponse.getSeasons(), currentId);
        response.setCurrentSeasonId(currentSeason != null ? currentSeason.getId() : currentId);
        response.setCurrentSeason(currentSeason != null ? toSeasonMeta(currentSeason) : null);
        return response;
    }

    private SeasonMeta toSeasonMeta(SeasonView view) {
        SeasonMeta meta = new SeasonMeta();
        meta.setId(view.getId());
        meta.setYear(view.getYear());
        meta.setSeason(view.getSeason());
        meta.setTitle(view.getTitle());
        meta.setDescription(view.getDescription());
        return meta;
    }

    private Map<Long, Content> buildContentMap(StoredConfig config) {
        List<Long> ids = config.getSeasons().stream()
                .flatMap(season -> season.getList().stream())
                .map(StoredSeasonItem::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return contentService.lambdaQuery()
                .in(Content::getId, ids)
                .list()
                .stream()
                .filter(content -> ContentType.isAnyOf(content.getContentType(), ContentType.ANIME))
                .collect(Collectors.toMap(Content::getId, Function.identity()));
    }

    private Map<Long, Anime> buildAnimeMap(Collection<Content> contents) {
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyMap();
        }
        List<Long> ids = contents.stream()
                .map(Content::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Anime> list = animeMapper.selectBatchIds(ids);
        Map<Long, Anime> map = new LinkedHashMap<>();
        for (Anime anime : list) {
            map.put(anime.getId(), anime);
        }
        return map;
    }

    private Map<Long, AnimeDetail> buildAnimeDetailMap(Collection<Anime> animes) {
        if (CollectionUtils.isEmpty(animes)) {
            return Collections.emptyMap();
        }
        List<Long> ids = animes.stream()
                .map(Anime::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<AnimeDetail> list = animeDetailMapper.selectList(
                Wrappers.<AnimeDetail>lambdaQuery().in(AnimeDetail::getAnimeId, ids));
        Map<Long, AnimeDetail> map = new LinkedHashMap<>();
        for (AnimeDetail detail : list) {
            map.put(detail.getAnimeId(), detail);
        }
        return map;
    }

    private Map<Long, WeeklyScheduleView> buildScheduleMap(Collection<Content> contents) {
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyMap();
        }
        List<Long> ids = contents.stream()
                .map(Content::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<WeeklyScheduleView> list = contentWeeklyScheduleService.listActiveByContentType(ContentType.ANIME.getCode());
        Map<Long, WeeklyScheduleView> map = new LinkedHashMap<>();
        for (WeeklyScheduleView view : list) {
            if (view.getContentId() != null && ids.contains(view.getContentId())) {
                map.put(view.getContentId(), view);
            }
        }
        return map;
    }

    private SeasonView toSeasonView(StoredSeason season,
                                    Map<Long, Content> contentMap,
                                    Map<Long, Anime> animeMap,
                                    Map<Long, AnimeDetail> detailMap,
                                    Map<Long, WeeklyScheduleView> scheduleMap) {
        SeasonView view = new SeasonView();
        view.setId(season.getId());
        view.setTitle(season.getTitle());
        view.setDescription(season.getDescription());
        view.setSeason(season.getSeason());
        view.setYear(season.getYear());
        Map<Long, Integer> latestEpisodeMap = buildLatestEpisodeMap(season.getList());
        view.setList(buildSeasonItems(season.getList(), contentMap, animeMap, detailMap, scheduleMap, latestEpisodeMap));
        return view;
    }

    /** 从 video_episode 表按 content_id 取已发布集数的最大 ep_no，供前端展示「集数」用 */
    private Map<Long, Integer> buildLatestEpisodeMap(List<StoredSeasonItem> list) {
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyMap();
        }
        List<Long> contentIds = list.stream()
                .map(StoredSeasonItem::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (contentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<VideoEpisode> episodes = videoEpisodeMapper.selectList(
                Wrappers.<VideoEpisode>lambdaQuery()
                        .in(VideoEpisode::getContentId, contentIds)
                        .eq(VideoEpisode::getStatus, 0));
        return episodes.stream()
                .filter(ep -> ep.getContentId() != null && ep.getEpNo() != null)
                .collect(Collectors.toMap(VideoEpisode::getContentId, VideoEpisode::getEpNo, Integer::max));
    }

    private List<SeasonItemView> buildSeasonItems(List<StoredSeasonItem> list,
                                                  Map<Long, Content> contentMap,
                                                  Map<Long, Anime> animeMap,
                                                  Map<Long, AnimeDetail> detailMap,
                                                  Map<Long, WeeklyScheduleView> scheduleMap,
                                                  Map<Long, Integer> latestEpisodeMap) {
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyList();
        }
        final Map<Long, Integer> epMap = latestEpisodeMap != null ? latestEpisodeMap : Collections.emptyMap();
        return list.stream()
                .map(item -> toSeasonItem(item,
                        contentMap.get(item.getContentId()),
                        animeMap.get(item.getContentId()),
                        detailMap.get(item.getContentId()),
                        scheduleMap.get(item.getContentId()),
                        epMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private SeasonItemView toSeasonItem(StoredSeasonItem item,
                                        Content content,
                                        Anime anime,
                                        AnimeDetail detail,
                                        WeeklyScheduleView schedule,
                                        Map<Long, Integer> latestEpisodeMap) {
        if (content == null) {
            return null;
        }
        String type = normalizeType(item.getType());
        TagInfo tag = TYPE_TAG_MAP.getOrDefault(type, new TagInfo("新作", "tag-new"));
        SeasonItemView view = new SeasonItemView();
        view.setId(content.getId());
        view.setContentId(content.getId());
        view.setTitle(content.getTitle());
        view.setCover(content.getCoverUrl());
        view.setType(type);
        view.setTag(tag.getLabel());
        view.setTagClass(tag.getClassName());

        if (anime != null) {
            view.setRegion(anime.getRegion());
            LocalDate releaseDate = anime.getReleaseDate();
            view.setReleaseDate(releaseDate != null ? releaseDate.toString() : null);
            view.setTotalEpisodes(anime.getTotalEpisodes());
        }
        if (detail != null && StringUtils.hasText(detail.getSummary())) {
            String summary = detail.getSummary().trim();
            if (summary.length() > 80) {
                summary = summary.substring(0, 80);
            }
            view.setSummary(summary);
        }
        if (schedule != null) {
            view.setWeekday(schedule.getWeekday());
            LocalTime timeOfDay = schedule.getTimeOfDay();
            view.setTimeOfDay(timeOfDay != null ? timeOfDay.toString() : null);
        }
        view.setBroadcastStatus(normalizeBroadcastStatus(item.getBroadcastStatus()));
        Integer storedLatest = item.getLatestEpisode();
        if (storedLatest != null) {
            view.setLatestEpisode(storedLatest);
        } else if (latestEpisodeMap != null && content.getId() != null) {
            view.setLatestEpisode(latestEpisodeMap.get(content.getId()));
        } else {
            view.setLatestEpisode(null);
        }
        return view;
    }

    private SeasonView findActiveSeason(List<SeasonView> seasons, String preferredId) {
        if (CollectionUtils.isEmpty(seasons)) {
            return null;
        }
        if (StringUtils.hasText(preferredId)) {
            for (SeasonView view : seasons) {
                if (preferredId.equals(view.getId())) {
                    return view;
                }
            }
        }
        // 回退：根据当前日期推断季度
        LocalDateTime now = LocalDateTime.now();
        int month = now.getMonthValue();
        String seasonCode;
        if (month >= 1 && month <= 3) {
            seasonCode = "winter";
        } else if (month >= 4 && month <= 6) {
            seasonCode = "spring";
        } else if (month >= 7 && month <= 9) {
            seasonCode = "summer";
        } else {
            seasonCode = "autumn";
        }
        Integer year = now.getYear();
        String expectedId = year + "-" + seasonCode;
        for (SeasonView view : seasons) {
            if (expectedId.equals(view.getId())) {
                return view;
            }
        }
        return seasons.get(0);
    }

    /**
     * 门户展示只认显式上架的季度，避免“保存配置”触发自动上架。
     */
    private SeasonView findConfiguredActiveSeason(List<SeasonView> seasons, String activeSeasonId) {
        if (CollectionUtils.isEmpty(seasons) || !StringUtils.hasText(activeSeasonId)) {
            return null;
        }
        for (SeasonView season : seasons) {
            if (activeSeasonId.equals(season.getId())) {
                return season;
            }
        }
        return null;
    }

    @Data
    public static class SaveSeasonRequest {
        private String seasonId;
        private Integer year;
        private String season;
        private String title;
        private String description;
        private List<SeasonAnimePayload> list;
    }

    @Data
    public static class SetActiveSeasonRequest {
        private String seasonId;
    }

    @Data
    public static class SeasonAnimePayload {
        private Long contentId;
        private String type;
        private String broadcastStatus;
        private Integer latestEpisode;
    }

    @Data
    public static class StoredConfig {
        private String title;
        private String activeSeasonId;
        private String seasonKey;
        private List<StoredSeason> seasons = new ArrayList<>();
    }

    @Data
    public static class StoredSeason {
        private String id;
        private Integer year;
        private String season;
        private String title;
        private String description;
        private List<StoredSeasonItem> list = new ArrayList<>();
    }

    @Data
    public static class StoredSeasonItem {
        private Long contentId;
        private String type;
        private String broadcastStatus;
        private Integer latestEpisode;
    }

    @Data
    @AllArgsConstructor
    public static class TagInfo {
        private final String label;
        private final String className;
    }

    @Data
    public static class PortalNewAnimeResponse {
        private String title;
        private String activeTitle;
        private String activeSeasonId;
        private String seasonKey;
        private List<SeasonView> seasons = new ArrayList<>();
        private List<SeasonItemView> list = new ArrayList<>();
        private List<SeasonItemView> activeList = new ArrayList<>();
        private List<SeasonItemView> fallbackList = new ArrayList<>();
    }

    @Data
    public static class SeasonMeta {
        private String id;
        private Integer year;
        private String season;
        private String title;
        private String description;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class SeasonView extends SeasonMeta {
        private List<SeasonItemView> list = new ArrayList<>();
    }

    @Data
    public static class SeasonItemView {
        private Long id;
        private Long contentId;
        private String title;
        private String cover;
        private String type;
        private String tag;
        private String tagClass;
        private String region;
        private String releaseDate;
        private Integer totalEpisodes;
        private String summary;
        private Integer weekday;
        private String timeOfDay;
        private String broadcastStatus;
        private Integer latestEpisode;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class AdminNewAnimeResponse extends PortalNewAnimeResponse {
        private List<SeasonPreset> seasonPresets = new ArrayList<>();
        private String currentSeasonId;
        private SeasonMeta currentSeason;

        private void copyFrom(PortalNewAnimeResponse source) {
            this.setTitle(source.getTitle());
            this.setActiveTitle(source.getActiveTitle());
            this.setActiveSeasonId(source.getActiveSeasonId());
            this.setSeasonKey(source.getSeasonKey());
            this.setSeasons(new ArrayList<>(source.getSeasons()));
            this.setList(new ArrayList<>(source.getList()));
            this.setActiveList(new ArrayList<>(source.getActiveList()));
            this.setFallbackList(new ArrayList<>(source.getFallbackList()));
        }
    }

    @Data
    @AllArgsConstructor
    public static class SeasonPreset {
        private String value;
        private String label;
    }

    @Data
    public static class AnimeRankingResponse {
        private List<AnimeRankItem> newRank = new ArrayList<>();
        private List<AnimeRankItem> hotRank = new ArrayList<>();
    }

    @Data
    public static class AnimeRankItem {
        private Long id;
        private String title;
        private String cover;
        private String releaseDate;
        private String extra;
        private Long viewCount;
        private Long likeCount;
        private Long collectCount;
        /** 综合热度分，用于排序与展示 */
        private Double hotScore;
    }
}
