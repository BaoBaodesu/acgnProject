package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.ExternalLinkVO;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.game.GameSearchQuery;
import com.acgn.dto.game.GameStatsVO;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Game;
import com.acgn.entity.Tag;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.TagMapper;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.game.GameQueryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameQueryServiceImpl implements GameQueryService {

    private static final int GAME_TYPE = ContentType.GAME.getCode();
    private static final int PUBLISHED_STATUS = 1;
    private static final Duration GAME_DETAIL_CACHE_TTL = Duration.ofSeconds(300);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);

    private final ContentMapper contentMapper;
    private final GameMapper gameMapper;
    private final ContentTagMapper contentTagMapper;
    private final TagMapper tagMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final GamePlatformPersistenceSupport gamePlatformPersistenceSupport;
    private final PortalCacheService portalCacheService;

    @Override
    public PageResult<GameBriefVO> searchGames(GameSearchQuery query) {
        GameSearchQuery safeQuery = query == null ? new GameSearchQuery() : query;
        List<GameAggregate> aggregates = loadGameAggregates(safeQuery);
        int page = safePage(safeQuery.getPage());
        int pageSize = safePageSize(safeQuery.getPageSize(), 20);
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, aggregates.size());
        List<GameBriefVO> items = from >= aggregates.size()
                ? Collections.emptyList()
                : aggregates.subList(from, to).stream().map(this::toBrief).collect(Collectors.toList());
        return new PageResult<GameBriefVO>()
                .setTotal(aggregates.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GameBriefVO> listPopularGames(int limit) {
        return loadGameAggregates(new GameSearchQuery()).stream()
                .sorted(Comparator.comparingLong(this::favoriteCount).reversed()
                        .thenComparingLong(this::viewCount).reversed()
                        .thenComparing(GameAggregate::getContentUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(Math.max(limit, 0))
                .map(this::toBrief)
                .collect(Collectors.toList());
    }

    @Override
    public List<GameBriefVO> listBannerGames(int limit) {
        List<Long> publishedIds = contentMapper.selectList(
                        new LambdaQueryWrapper<Content>()
                                .eq(Content::getContentType, GAME_TYPE)
                                .eq(Content::getStatus, PUBLISHED_STATUS)
                                .eq(Content::getIsDeleted, 0))
                .stream()
                .map(Content::getId)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(publishedIds)) {
            return Collections.emptyList();
        }
        List<Game> games = gameMapper.selectList(
                new LambdaQueryWrapper<Game>()
                        .in(Game::getId, publishedIds)
                        .eq(Game::getIsDeleted, 0)
                        .isNotNull(Game::getCoverBannerUrl)
                        .ne(Game::getCoverBannerUrl, "")
                        .orderByDesc(Game::getUpdateTime)
                        .last("LIMIT " + Math.min(Math.max(limit, 0), 20)));
        List<GameBriefVO> result = new ArrayList<>();
        for (Game g : games) {
            GameAggregate agg = loadGameAggregate(g.getId());
            if (agg != null) {
                result.add(toBrief(agg));
            }
        }
        return result;
    }

    @Override
    public List<GameBriefVO> listUpcomingGames(int limit) {
        GameSearchQuery query = new GameSearchQuery();
        query.setStatus("upcoming");
        query.setSort("releaseDate");
        return loadGameAggregates(query).stream()
                .limit(Math.max(limit, 0))
                .map(this::toBrief)
                .collect(Collectors.toList());
    }

    @Override
    public List<GameBriefVO> listRecentGames(int limit) {
        GameSearchQuery query = new GameSearchQuery();
        query.setSort("latest");
        return loadGameAggregates(query).stream()
                .limit(Math.max(limit, 0))
                .map(this::toBrief)
                .collect(Collectors.toList());
    }

    @Override
    public void recordGameView(Long gameId) {
        if (gameId == null) {
            return;
        }
        UpdateWrapper<ContentStats> update = new UpdateWrapper<>();
        update.eq("content_id", gameId).eq("content_type", GAME_TYPE)
                .setSql("view_count = IFNULL(view_count,0) + 1");
        int rows = contentStatsMapper.update(null, update);
        if (rows == 0) {
            ContentStats stats = new ContentStats();
            stats.setContentId(gameId);
            stats.setContentType(GAME_TYPE);
            stats.setViewCount(1L);
            contentStatsMapper.insert(stats);
        }
    }

    @Override
    public GameDetailVO getGameDetail(Long gameId) {
        GameDetailVO cached = portalCacheService.getOrLoad(
                PortalCacheKey.gameDetail(gameId),
                GAME_DETAIL_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                GameDetailVO.class,
                () -> buildGameDetail(gameId)
        );
        if (cached == null) {
            throw new NoSuchElementException("游戏不存在");
        }
        return cached;
    }

    private GameDetailVO buildGameDetail(Long gameId) {
        if (gameId == null) {
            return null;
        }
        GameAggregate aggregate = loadGameAggregate(gameId);
        if (aggregate == null) {
            return null;
        }
        Game game = aggregate.getGame();
        Content content = aggregate.getContent();
        return new GameDetailVO()
                .setId(content.getId())
                .setTitle(content.getTitle())
                .setDescrBrief(game.getDescrBrief())
                .setCoverUrl(content.getCoverUrl())
                .setHeroImage(StringUtils.hasText(game.getCoverBannerUrl()) ? game.getCoverBannerUrl() : content.getCoverUrl())
                .setOfficialUrl(game.getOfficialUrl())
                .setReleaseDate(game.getReleaseDate())
                .setDescription(game.getDescription())
                .setDeveloper(game.getDeveloper())
                .setPublisher(game.getPublisher())
                .setRegion(game.getRegion())
                .setSupportLangList(game.getSupportLangList())
                .setPlatforms(GamePlatformCatalog.resolve(game.getPlatformCodeList()))
                .setTags(aggregate.getTagNames())
                .setStatus(resolveReleaseStatus(game.getReleaseDate()))
                .setLinks(buildLinks(game))
                .setStats(toStats(aggregate.getStats(), game));
    }

    private List<GameAggregate> loadGameAggregates(GameSearchQuery query) {
        LambdaQueryWrapper<Content> wrapper = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, GAME_TYPE)
                .eq(Content::getIsDeleted, 0)
                .eq(Content::getStatus, PUBLISHED_STATUS)
                .like(StringUtils.hasText(query.getKeyword()), Content::getTitle, trimToNull(query.getKeyword()));
        List<Content> contents = contentMapper.selectList(wrapper);
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }

        List<Long> contentIds = contents.stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, Game> gameMap = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(contentIds)).stream()
                .filter(Objects::nonNull)
                .filter(game -> !Objects.equals(game.getIsDeleted(), 1))
                .collect(Collectors.toMap(Game::getId, Function.identity(), (a, b) -> a));
        if (gameMap.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<String>> tagNamesMap = buildTagNames(contentIds);
        Map<Long, ContentStats> statsMap = buildStatsMap(contentIds, GAME_TYPE);

        return contents.stream()
                .map(content -> toAggregate(content, gameMap.get(content.getId()), tagNamesMap, statsMap))
                .filter(Objects::nonNull)
                .filter(aggregate -> matchesQuery(aggregate, query))
                .sorted(buildGameComparator(query))
                .collect(Collectors.toList());
    }

    private GameAggregate loadGameAggregate(Long gameId) {
        Content content = contentMapper.selectById(gameId);
        if (content == null
                || !Objects.equals(content.getContentType(), GAME_TYPE)
                || Objects.equals(content.getIsDeleted(), 1)
                || !Objects.equals(content.getStatus(), PUBLISHED_STATUS)) {
            return null;
        }
        Game game = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectById(gameId));
        if (game == null || Objects.equals(game.getIsDeleted(), 1)) {
            return null;
        }
        Map<Long, List<String>> tagNamesMap = buildTagNames(Collections.singletonList(gameId));
        Map<Long, ContentStats> statsMap = buildStatsMap(Collections.singletonList(gameId), GAME_TYPE);
        return toAggregate(content, game, tagNamesMap, statsMap);
    }

    private GameAggregate toAggregate(Content content,
                                      Game game,
                                      Map<Long, List<String>> tagNamesMap,
                                      Map<Long, ContentStats> statsMap) {
        if (content == null || game == null) {
            return null;
        }
        GameAggregate aggregate = new GameAggregate();
        aggregate.setContent(content);
        aggregate.setGame(game);
        aggregate.setTagNames(tagNamesMap.getOrDefault(content.getId(), Collections.emptyList()));
        aggregate.setStats(statsMap.get(content.getId()));
        return aggregate;
    }

    private boolean matchesQuery(GameAggregate aggregate, GameSearchQuery query) {
        Game game = aggregate.getGame();
        LocalDate releaseDate = game.getReleaseDate();
        if (StringUtils.hasText(query.getStatus())) {
            String status = query.getStatus().trim().toLowerCase();
            if ("upcoming".equals(status) && (releaseDate == null || !releaseDate.isAfter(LocalDate.now()))) {
                return false;
            }
            if ("released".equals(status) && (releaseDate != null && releaseDate.isAfter(LocalDate.now()))) {
                return false;
            }
        }
        if (query.getDateStart() != null && (releaseDate == null || releaseDate.isBefore(query.getDateStart()))) {
            return false;
        }
        if (query.getDateEnd() != null && (releaseDate == null || releaseDate.isAfter(query.getDateEnd()))) {
            return false;
        }
        if (StringUtils.hasText(query.getTag())) {
            Set<String> targetTags = splitCsvValues(query.getTag());
            if (Collections.disjoint(targetTags, new LinkedHashSet<>(aggregate.getTagNames()))) {
                return false;
            }
        }
        if (!CollectionUtils.isEmpty(query.getPlatform())) {
            Set<String> targetPlatforms = query.getPlatform().stream()
                    .filter(StringUtils::hasText)
                    .flatMap(s -> Arrays.stream(s.split(",")))
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .map(String::toLowerCase)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (targetPlatforms.isEmpty() || Collections.disjoint(targetPlatforms, new LinkedHashSet<>(game.getPlatformCodeList()))) {
                return false;
            }
        }
        return true;
    }

    private Comparator<GameAggregate> buildGameComparator(GameSearchQuery query) {
        String sort = query == null ? null : trimToNull(query.getSort());
        if ("latest".equalsIgnoreCase(sort) || "releaseDate".equalsIgnoreCase(sort)) {
            return Comparator.comparing(GameAggregate::getReleaseDate, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(GameAggregate::getContentUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        if ("rating".equalsIgnoreCase(sort)) {
            return Comparator.comparingLong(this::favoriteCount).reversed()
                    .thenComparingLong(this::viewCount).reversed()
                    .thenComparing(GameAggregate::getReleaseDate, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        return Comparator.comparingLong(this::viewCount).reversed()
                .thenComparingLong(this::favoriteCount).reversed()
                .thenComparing(GameAggregate::getContentUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private Map<Long, List<String>> buildTagNames(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyMap();
        }
        List<ContentTag> contentTags = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, GAME_TYPE)
                .in(ContentTag::getContentId, contentIds));
        if (CollectionUtils.isEmpty(contentTags)) {
            return Collections.emptyMap();
        }
        Set<Long> tagIds = contentTags.stream().map(ContentTag::getTagId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> tagNameMap = tagMapper.selectBatchIds(tagIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        for (ContentTag contentTag : contentTags) {
            String tagName = tagNameMap.get(contentTag.getTagId());
            if (!StringUtils.hasText(tagName)) {
                continue;
            }
            result.computeIfAbsent(contentTag.getContentId(), key -> new ArrayList<>()).add(tagName);
        }
        result.replaceAll((key, value) -> value.stream().distinct().collect(Collectors.toList()));
        return result;
    }

    private Map<Long, ContentStats> buildStatsMap(Collection<Long> contentIds, int contentType) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyMap();
        }
        return contentStatsMapper.selectList(new LambdaQueryWrapper<ContentStats>()
                        .eq(ContentStats::getContentType, contentType)
                        .in(ContentStats::getContentId, contentIds))
                .stream()
                .collect(Collectors.toMap(ContentStats::getContentId, Function.identity(), (a, b) -> a));
    }

    private GameBriefVO toBrief(GameAggregate aggregate) {
        Game game = aggregate.getGame();
        Content content = aggregate.getContent();
        return new GameBriefVO()
                .setId(content.getId())
                .setTitle(content.getTitle())
                .setCoverUrl(content.getCoverUrl())
                .setCoverBannerUrl(game.getCoverBannerUrl())
                .setReleaseDate(game.getReleaseDate())
                .setDescrBrief(game.getDescrBrief())
                .setPlatforms(GamePlatformCatalog.resolve(game.getPlatformCodeList()))
                .setTags(aggregate.getTagNames())
                .setStats(toStats(aggregate.getStats(), game))
                .setFavorite(Boolean.FALSE);
    }

    private GameStatsVO toStats(ContentStats stats, Game game) {
        return new GameStatsVO()
                .setViewCount(stats == null ? 0L : nullSafeLong(stats.getViewCount()))
                .setLikeCount(stats == null ? 0L : nullSafeLong(stats.getLikeCount()))
                .setFavoriteCount(stats == null ? 0L : nullSafeLong(stats.getCollectCount()))
                .setPlayCount(game == null ? 0L : nullSafeLong(game.getDownloadCount()));
    }

    private List<ExternalLinkVO> buildLinks(Game game) {
        if (game == null || !StringUtils.hasText(game.getPublisher())) {
            return Collections.emptyList();
        }
        return Collections.singletonList(new ExternalLinkVO()
                .setLabel(game.getPublisher())
                .setUrl("")
                .setType("publisher"));
    }

    private String resolveReleaseStatus(LocalDate releaseDate) {
        if (releaseDate != null && releaseDate.isAfter(LocalDate.now())) {
            return "upcoming";
        }
        return "released";
    }

    private Set<String> splitCsvValues(String value) {
        if (!StringUtils.hasText(value)) {
            return Collections.emptySet();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private int safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int safePageSize(Integer pageSize, int defaultValue) {
        if (pageSize == null || pageSize < 1) {
            return defaultValue;
        }
        return Math.min(pageSize, 100);
    }

    private long viewCount(GameAggregate aggregate) {
        return aggregate.getStats() == null ? 0L : nullSafeLong(aggregate.getStats().getViewCount());
    }

    private long favoriteCount(GameAggregate aggregate) {
        return aggregate.getStats() == null ? 0L : nullSafeLong(aggregate.getStats().getCollectCount());
    }

    private long nullSafeLong(Long value) {
        return value == null ? 0L : value;
    }

    private static final class GameAggregate {
        private Content content;
        private Game game;
        private List<String> tagNames = Collections.emptyList();
        private ContentStats stats;

        public Content getContent() {
            return content;
        }

        public void setContent(Content content) {
            this.content = content;
        }

        public Game getGame() {
            return game;
        }

        public void setGame(Game game) {
            this.game = game;
        }

        public List<String> getTagNames() {
            return tagNames;
        }

        public void setTagNames(List<String> tagNames) {
            this.tagNames = tagNames;
        }

        public ContentStats getStats() {
            return stats;
        }

        public void setStats(ContentStats stats) {
            this.stats = stats;
        }

        public LocalDate getReleaseDate() {
            return game == null ? null : game.getReleaseDate();
        }

        public java.time.LocalDateTime getContentUpdatedAt() {
            return content == null ? null : content.getUpdateTime();
        }
    }
}
