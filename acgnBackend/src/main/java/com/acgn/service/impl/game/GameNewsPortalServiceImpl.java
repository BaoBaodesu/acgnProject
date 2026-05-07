package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.game.GameNews;
import com.acgn.entity.GameNewsContent;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.game.GameNewsPortalService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsPortalDetailVO;
import com.acgn.vo.game.news.GameNewsPortalListItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameNewsPortalServiceImpl implements GameNewsPortalService {

    private static final Duration GAME_NEWS_DETAIL_CACHE_TTL = Duration.ofSeconds(300);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);

    private final ContentMapper contentMapper;
    private final GameNewsMapper gameNewsMapper;
    private final GameNewsContentMapper gameNewsContentMapper;
    private final PortalCacheService portalCacheService;

    @Override
    public PageResponse<GameNewsPortalListItemVO> page(int page, int size, String keyword) {
        int current = page <= 0 ? 1 : page;
        int pageSize = size <= 0 ? 20 : size;

        Page<Content> mpPage = new Page<>(current, pageSize);
        LambdaQueryWrapper<Content> query = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, ContentType.GAME_NEWS.getCode())
                .eq(Content::getIsDeleted, 0)
                .eq(Content::getStatus, 1)
                .orderByDesc(Content::getCreateTime);

        if (StringUtils.hasText(keyword)) {
            query.like(Content::getTitle, keyword.trim());
        }

        Page<Content> contentPage = contentMapper.selectPage(mpPage, query);
        List<GameNewsPortalListItemVO> records = buildListItems(contentPage.getRecords());
        return PageResponse.of(records, contentPage.getTotal(), contentPage.getCurrent(), contentPage.getSize());
    }

    @Override
    public GameNewsPortalDetailVO detail(Long id) {
        return portalCacheService.getOrLoad(
                PortalCacheKey.gameNewsDetail(id),
                GAME_NEWS_DETAIL_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                GameNewsPortalDetailVO.class,
                () -> loadGameNewsDetail(id)
        );
    }

    private GameNewsPortalDetailVO loadGameNewsDetail(Long id) {
        if (id == null) {
            return null;
        }
        Content content = contentMapper.selectById(id);
        if (content == null
                || Objects.equals(content.getIsDeleted(), 1)
                || !Objects.equals(content.getStatus(), 1)
                || !Objects.equals(content.getContentType(), ContentType.GAME_NEWS.getCode())) {
            return null;
        }

        GameNews gameNews = gameNewsMapper.selectById(id);
        if (gameNews == null || Objects.equals(gameNews.getIsDeleted(), 1)) {
            return null;
        }
        GameNewsContent html = gameNewsContentMapper.selectById(id);

        GameNewsPortalDetailVO detail = new GameNewsPortalDetailVO();
        detail.setId(content.getId());
        detail.setTitle(content.getTitle());
        detail.setCoverUrl(content.getCoverUrl());
        detail.setSummary(gameNews.getSummary());
        detail.setContentText(gameNews.getContentText());
        if (html != null) {
            detail.setContentHtml(html.getContentHtml());
        }
        detail.setSourceName(gameNews.getSourceName());
        detail.setSourceUrl(gameNews.getSourceUrl());
        detail.setAuthor(gameNews.getAuthor());
        detail.setPublishTime(gameNews.getPublishTime());
        return detail;
    }

    @Override
    public List<GameNewsPortalListItemVO> topN(int limit) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        Page<Content> mpPage = new Page<>(1, limit);
        LambdaQueryWrapper<Content> query = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, ContentType.GAME_NEWS.getCode())
                .eq(Content::getIsDeleted, 0)
                .eq(Content::getStatus, 1)
                .orderByDesc(Content::getCreateTime);
        List<Content> contents = contentMapper.selectPage(mpPage, query).getRecords();
        return buildListItems(contents);
    }

    private List<GameNewsPortalListItemVO> buildListItems(List<Content> contents) {
        if (contents == null || contents.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = contents.stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, GameNews> gameNewsMap = gameNewsMapper.selectBatchIds(ids)
                .stream()
                .filter(news -> !Objects.equals(news.getIsDeleted(), 1))
                .collect(Collectors.toMap(GameNews::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        List<GameNewsPortalListItemVO> result = new ArrayList<>(contents.size());
        for (Content content : contents) {
            GameNewsPortalListItemVO item = new GameNewsPortalListItemVO();
            item.setId(content.getId());
            item.setTitle(content.getTitle());
            item.setCoverUrl(content.getCoverUrl());
            GameNews news = gameNewsMap.get(content.getId());
            if (news != null) {
                item.setSummary(news.getSummary());
                item.setPublishTime(news.getPublishTime());
            }
            result.add(item);
        }
        return result;
    }
}
