package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.IdNameVO;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameNewsDetailVO;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.dto.game.GameNewsQuery;
import com.acgn.dto.game.GameNewsSearchQuery;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.GameNewsContent;
import com.acgn.entity.game.GameNews;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.service.game.GameNewsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameNewsServiceImpl implements GameNewsService {

    private static final int GAME_NEWS_TYPE = ContentType.GAME_NEWS.getCode();
    private static final int GAME_TYPE = ContentType.GAME.getCode();
    private static final int PUBLISHED_STATUS = 1;

    private final ContentMapper contentMapper;
    private final GameNewsMapper gameNewsMapper;
    private final GameNewsContentMapper gameNewsContentMapper;
    private final ContentStatsMapper contentStatsMapper;

    @Override
    public PageResult<GameNewsItemVO> pageNews(GameNewsQuery query) {
        GameNewsQuery safeQuery = query == null ? new GameNewsQuery() : query;
        List<NewsAggregate> all = loadNewsAggregates(trimToNull(safeQuery.getKeyword()), safeQuery.getDateStart(), safeQuery.getDateEnd());
        int page = safePage(safeQuery.getPage());
        int pageSize = safePageSize(safeQuery.getPageSize());
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, all.size());
        List<GameNewsItemVO> items = from >= all.size()
                ? Collections.emptyList()
                : all.subList(from, to).stream().map(this::toItem).collect(Collectors.toList());
        return new PageResult<GameNewsItemVO>()
                .setTotal(all.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GameNewsItemVO> listTopNews(String category) {
        return loadNewsAggregates(null, null, null).stream()
                .filter(aggregate -> matchesCategory(aggregate.getNews(), category))
                .limit(3)
                .map(this::toItem)
                .collect(Collectors.toList());
    }

    @Override
    public List<GameNewsItemVO> listHotNews(GameNewsQuery query) {
        return loadNewsAggregates(trimToNull(query == null ? null : query.getKeyword()),
                        query == null ? null : query.getDateStart(),
                        query == null ? null : query.getDateEnd())
                .stream()
                .sorted(Comparator.comparingLong(this::viewCount).reversed()
                        .thenComparing(NewsAggregate::getPublishTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .map(this::toItem)
                .collect(Collectors.toList());
    }

    @Override
    public GameNewsDetailVO getNewsDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少资讯ID");
        }
        NewsAggregate aggregate = loadNewsAggregate(id);
        if (aggregate == null) {
            throw new NoSuchElementException("资讯不存在");
        }
        GameNewsContent html = gameNewsContentMapper.selectById(id);
        return new GameNewsDetailVO()
                .setId(id)
                .setTitle(aggregate.getContent().getTitle())
                .setSummary(aggregate.getNews().getSummary())
                .setCoverUrl(aggregate.getContent().getCoverUrl())
                .setCategory(resolveCategory(aggregate.getNews()))
                .setSource(aggregate.getNews().getSourceName())
                .setSourceUrl(aggregate.getNews().getSourceUrl())
                .setPublishDate(aggregate.getPublishDate())
                .setViewCount(viewCount(aggregate))
                .setContentHtml(html == null ? aggregate.getNews().getContentText() : html.getContentHtml())
                .setAssociatedGames(aggregate.getAssociatedGames());
    }

    @Override
    public PageResult<GameNewsItemVO> searchNews(GameNewsSearchQuery query) {
        GameNewsQuery pageQuery = new GameNewsQuery();
        if (query != null) {
            pageQuery.setKeyword(query.getKeyword());
            pageQuery.setPage(query.getPage());
            pageQuery.setPageSize(query.getPageSize());
        }
        return pageNews(pageQuery);
    }

    @Override
    public List<GameNewsItemVO> listGameNews(Long gameId) {
        if (gameId == null) {
            return Collections.emptyList();
        }
        return loadNewsAggregates(null, null, null).stream()
                .filter(aggregate -> Objects.equals(aggregate.getNews().getGameId(), gameId))
                .limit(10)
                .map(this::toItem)
                .collect(Collectors.toList());
    }

    private List<NewsAggregate> loadNewsAggregates(String keyword, LocalDate dateStart, LocalDate dateEnd) {
        List<Content> contents = contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, GAME_NEWS_TYPE)
                .eq(Content::getIsDeleted, 0)
                .eq(Content::getStatus, PUBLISHED_STATUS)
                .like(StringUtils.hasText(keyword), Content::getTitle, keyword));
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }
        List<Long> ids = contents.stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, GameNews> newsMap = gameNewsMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .filter(news -> !Objects.equals(news.getIsDeleted(), 1))
                .collect(Collectors.toMap(GameNews::getId, Function.identity(), (a, b) -> a));
        Map<Long, ContentStats> statsMap = buildStatsMap(ids, GAME_NEWS_TYPE);

        List<Long> gameIds = newsMap.values().stream()
                .map(GameNews::getGameId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Content> gameTitleMap = gameIds.isEmpty()
                ? Collections.emptyMap()
                : contentMapper.selectBatchIds(gameIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));

        return contents.stream()
                .map(content -> toAggregate(content, newsMap.get(content.getId()), statsMap, gameTitleMap))
                .filter(Objects::nonNull)
                .filter(aggregate -> matchesDate(aggregate, dateStart, dateEnd))
                .sorted(Comparator.comparing(NewsAggregate::getPublishTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(aggregate -> aggregate.getContent().getUpdateTime(), Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    private NewsAggregate loadNewsAggregate(Long id) {
        Content content = contentMapper.selectById(id);
        if (content == null
                || !Objects.equals(content.getContentType(), GAME_NEWS_TYPE)
                || Objects.equals(content.getIsDeleted(), 1)
                || !Objects.equals(content.getStatus(), PUBLISHED_STATUS)) {
            return null;
        }
        GameNews news = gameNewsMapper.selectById(id);
        if (news == null || Objects.equals(news.getIsDeleted(), 1)) {
            return null;
        }
        Map<Long, ContentStats> statsMap = buildStatsMap(Collections.singletonList(id), GAME_NEWS_TYPE);
        Map<Long, Content> gameMap = Collections.emptyMap();
        if (news.getGameId() != null && news.getGameId() > 0) {
            Content gameContent = contentMapper.selectById(news.getGameId());
            if (gameContent != null && Objects.equals(gameContent.getContentType(), GAME_TYPE) && !Objects.equals(gameContent.getIsDeleted(), 1)) {
                gameMap = Collections.singletonMap(news.getGameId(), gameContent);
            }
        }
        return toAggregate(content, news, statsMap, gameMap);
    }

    private NewsAggregate toAggregate(Content content,
                                      GameNews news,
                                      Map<Long, ContentStats> statsMap,
                                      Map<Long, Content> gameTitleMap) {
        if (content == null || news == null) {
            return null;
        }
        NewsAggregate aggregate = new NewsAggregate();
        aggregate.setContent(content);
        aggregate.setNews(news);
        aggregate.setStats(statsMap.get(content.getId()));
        if (news.getGameId() != null && news.getGameId() > 0) {
            Content gameContent = gameTitleMap.get(news.getGameId());
            if (gameContent != null) {
                aggregate.setAssociatedGames(Collections.singletonList(
                        new IdNameVO().setId(gameContent.getId()).setName(gameContent.getTitle())
                ));
            }
        }
        return aggregate;
    }

    private boolean matchesDate(NewsAggregate aggregate, LocalDate dateStart, LocalDate dateEnd) {
        LocalDate publishDate = aggregate.getPublishDate();
        if (dateStart != null && (publishDate == null || publishDate.isBefore(dateStart))) {
            return false;
        }
        if (dateEnd != null && (publishDate == null || publishDate.isAfter(dateEnd))) {
            return false;
        }
        return true;
    }

    private boolean matchesCategory(GameNews news, String category) {
        String normalized = trimToNull(category);
        if (!StringUtils.hasText(normalized) || "all".equalsIgnoreCase(normalized)) {
            return true;
        }
        return normalized.equalsIgnoreCase(resolveCategory(news));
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

    private GameNewsItemVO toItem(NewsAggregate aggregate) {
        return new GameNewsItemVO()
                .setId(aggregate.getContent().getId())
                .setTitle(aggregate.getContent().getTitle())
                .setSummary(aggregate.getNews().getSummary())
                .setCoverUrl(aggregate.getContent().getCoverUrl())
                .setCategory(resolveCategory(aggregate.getNews()))
                .setSource(aggregate.getNews().getSourceName())
                .setPublishDate(aggregate.getPublishDate())
                .setViewCount(viewCount(aggregate))
                .setAssociatedGames(aggregate.getAssociatedGames());
    }

    private String resolveCategory(GameNews news) {
        if (news == null || !StringUtils.hasText(news.getSourceName())) {
            return "news";
        }
        return news.getSourceName();
    }

    private long viewCount(NewsAggregate aggregate) {
        return aggregate.getStats() == null || aggregate.getStats().getViewCount() == null
                ? 0L
                : aggregate.getStats().getViewCount();
    }

    private int safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int safePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private static final class NewsAggregate {
        private Content content;
        private GameNews news;
        private ContentStats stats;
        private List<IdNameVO> associatedGames = Collections.emptyList();

        public Content getContent() {
            return content;
        }

        public void setContent(Content content) {
            this.content = content;
        }

        public GameNews getNews() {
            return news;
        }

        public void setNews(GameNews news) {
            this.news = news;
        }

        public ContentStats getStats() {
            return stats;
        }

        public void setStats(ContentStats stats) {
            this.stats = stats;
        }

        public List<IdNameVO> getAssociatedGames() {
            return associatedGames;
        }

        public void setAssociatedGames(List<IdNameVO> associatedGames) {
            this.associatedGames = associatedGames;
        }

        public java.time.LocalDateTime getPublishTime() {
            return news == null ? null : news.getPublishTime();
        }

        public LocalDate getPublishDate() {
            return news == null || news.getPublishTime() == null ? null : news.getPublishTime().toLocalDate();
        }
    }
}
