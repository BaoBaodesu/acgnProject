package com.acgn.service.portal;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.service.content.ContentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private final PortalConfigService portalConfigService;
    private final ContentService contentService;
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
        config.setActiveSeasonId(season.getId());
        if (StringUtils.hasText(season.getTitle())) {
            config.setTitle(season.getTitle());
        }
        persistConfig(config);
        return buildAdminResponse(config, season.getId());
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

    private PortalNewAnimeResponse buildPortalResponse(StoredConfig config) {
        Map<Long, Content> contentMap = buildContentMap(config);
        List<SeasonView> seasonViews = config.getSeasons().stream()
                .sorted(Comparator.comparing(StoredSeason::getYear, Comparator.nullsLast(Integer::compareTo)).reversed())
                .map(season -> toSeasonView(season, contentMap))
                .collect(Collectors.toList());

        PortalNewAnimeResponse response = new PortalNewAnimeResponse();
        response.setSeasons(seasonViews);
        response.setTitle(StringUtils.hasText(config.getTitle()) ? config.getTitle() : DEFAULT_TITLE);

        SeasonView activeSeason = findActiveSeason(seasonViews, config.getActiveSeasonId());
        response.setActiveSeasonId(activeSeason != null ? activeSeason.getId() : null);
        response.setSeasonKey(response.getActiveSeasonId());
        response.setActiveTitle(activeSeason != null && StringUtils.hasText(activeSeason.getTitle())
                ? activeSeason.getTitle()
                : response.getTitle());

        List<SeasonItemView> activeList = activeSeason != null ? activeSeason.getList() : Collections.emptyList();
        response.setActiveList(activeList);
        response.setFallbackList(activeList);
        response.setList(activeList);
        return response;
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

    private SeasonView toSeasonView(StoredSeason season, Map<Long, Content> contentMap) {
        SeasonView view = new SeasonView();
        view.setId(season.getId());
        view.setTitle(season.getTitle());
        view.setDescription(season.getDescription());
        view.setSeason(season.getSeason());
        view.setYear(season.getYear());
        view.setList(buildSeasonItems(season.getList(), contentMap));
        return view;
    }

    private List<SeasonItemView> buildSeasonItems(List<StoredSeasonItem> list, Map<Long, Content> contentMap) {
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyList();
        }
        return list.stream()
                .map(item -> toSeasonItem(item, contentMap.get(item.getContentId())))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private SeasonItemView toSeasonItem(StoredSeasonItem item, Content content) {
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
        return seasons.get(0);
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
    public static class SeasonAnimePayload {
        private Long contentId;
        private String type;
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
}
