package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.game.news.GameNewsAdminQueryRequest;
import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.dto.game.news.GameNewsContentUpdateRequest;
import com.acgn.entity.Content;
import com.acgn.entity.game.GameNews;
import com.acgn.entity.GameNewsContent;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.service.game.GameNewsAdminService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsAdminDetailVO;
import com.acgn.vo.game.news.GameNewsAdminListItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameNewsAdminServiceImpl implements GameNewsAdminService {

    private static final int CONTENT_TYPE_GAME_NEWS = ContentType.GAME_NEWS.getCode();
    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_OFFLINE = 2;

    private final ContentMapper contentMapper;
    private final GameNewsMapper gameNewsMapper;
    private final GameNewsContentMapper gameNewsContentMapper;

    @Override
    public PageResponse<GameNewsAdminListItemVO> page(GameNewsAdminQueryRequest req) {
        GameNewsAdminQueryRequest query = req == null ? new GameNewsAdminQueryRequest() : req;
        long pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        long pageSize = query.getSize() == null || query.getSize() < 1 ? 10 : query.getSize();

        LambdaQueryWrapper<GameNews> newsWrapper = new LambdaQueryWrapper<GameNews>().eq(GameNews::getIsDeleted, 0);
        boolean needQueryNews = query.getGameId() != null || StringUtils.hasText(query.getKeyword());
        if (query.getGameId() != null) {
            newsWrapper.eq(GameNews::getGameId, query.getGameId());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            newsWrapper.like(GameNews::getSummary, query.getKeyword());
        }
        List<GameNews> matchedNews = needQueryNews ? gameNewsMapper.selectList(newsWrapper) : Collections.emptyList();
        Set<Long> matchedNewsIds = matchedNews.stream().map(GameNews::getId).collect(Collectors.toSet());

        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, CONTENT_TYPE_GAME_NEWS)
                .eq(Content::getIsDeleted, 0)
                .eq(query.getStatus() != null, Content::getStatus, query.getStatus());
        if (query.getGameId() != null && CollectionUtils.isEmpty(matchedNewsIds)) {
            return PageResponse.of(Collections.emptyList(), 0, pageNo, pageSize);
        }
        if (query.getGameId() != null) {
            contentWrapper.in(Content::getId, matchedNewsIds);
        }
        if (StringUtils.hasText(query.getKeyword())) {
            contentWrapper.and(w -> w.like(Content::getTitle, query.getKeyword())
                    .or(!CollectionUtils.isEmpty(matchedNewsIds), ow -> ow.in(Content::getId, matchedNewsIds)));
        }

        String orderBy = query.getOrderBy() == null ? "update_time" : query.getOrderBy().toLowerCase();
        boolean asc = "asc".equalsIgnoreCase(query.getOrderDir());
        String dir = asc ? "ASC" : "DESC";
        if ("create_time".equals(orderBy)) {
            contentWrapper.orderBy(true, asc, Content::getCreateTime);
        } else if ("publish_time".equals(orderBy)) {
            contentWrapper.last("ORDER BY (SELECT gn.publish_time FROM game_news gn WHERE gn.id = id) "
                    + dir + ", update_time " + dir);
        } else {
            contentWrapper.orderBy(true, asc, Content::getUpdateTime);
        }

        Page<Content> contentPage = contentMapper.selectPage(new Page<>(pageNo, pageSize), contentWrapper);
        List<Content> contentRecords = contentPage.getRecords();
        if (CollectionUtils.isEmpty(contentRecords)) {
            return PageResponse.of(Collections.emptyList(), contentPage.getTotal(), pageNo, pageSize);
        }

        List<Long> ids = contentRecords.stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, GameNews> newsMap = gameNewsMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(GameNews::getId, Function.identity(), (a, b) -> a));

        Set<Long> gameIds = newsMap.values().stream().map(GameNews::getGameId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        Map<Long, String> gameTitleMap = gameIds.isEmpty() ? Collections.emptyMap() : contentMapper.selectBatchIds(gameIds)
                .stream()
                .collect(Collectors.toMap(Content::getId, Content::getTitle, (a, b) -> a));

        List<GameNewsAdminListItemVO> records = contentRecords.stream().map(content -> {
            GameNews news = newsMap.get(content.getId());
            GameNewsAdminListItemVO vo = new GameNewsAdminListItemVO();
            vo.setId(content.getId());
            vo.setTitle(content.getTitle());
            vo.setCoverUrl(content.getCoverUrl());
            vo.setStatus(content.getStatus());
            vo.setUpdateTime(content.getUpdateTime());
            if (news != null) {
                vo.setGameId(news.getGameId());
                vo.setSummary(news.getSummary());
                vo.setPublishTime(news.getPublishTime());
                vo.setGameTitle(gameTitleMap.get(news.getGameId()));
            }
            return vo;
        }).collect(Collectors.toList());

        return PageResponse.of(records, contentPage.getTotal(), pageNo, pageSize);
    }

    @Override
    public GameNewsAdminDetailVO detail(Long id) {
        Content content = fetchGameNewsContent(id);
        GameNews news = gameNewsMapper.selectById(id);
        if (news == null || Integer.valueOf(1).equals(news.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }
        GameNewsContent html = gameNewsContentMapper.selectById(id);
        GameNewsAdminDetailVO vo = new GameNewsAdminDetailVO();
        vo.setId(id);
        vo.setTitle(content.getTitle());
        vo.setCoverUrl(content.getCoverUrl());
        vo.setStatus(content.getStatus());
        vo.setGameId(news.getGameId());
        vo.setSummary(news.getSummary());
        vo.setContentText(news.getContentText());
        if (html != null) {
            vo.setContentHtml(html.getContentHtml());
        }
        vo.setSourceName(news.getSourceName());
        vo.setSourceUrl(news.getSourceUrl());
        vo.setAuthor(news.getAuthor());
        vo.setPublishTime(news.getPublishTime());
        vo.setCreateTime(content.getCreateTime());
        vo.setUpdateTime(content.getUpdateTime());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(GameNewsAdminSaveRequest req) {
        validateRequest(req, false);
        Content content = new Content();
        content.setContentType(CONTENT_TYPE_GAME_NEWS);
        content.setTitle(req.getTitle());
        content.setCoverUrl(req.getCoverUrl());
        content.setStatus(req.getStatus());
        contentMapper.insert(content);

        GameNews news = new GameNews();
        news.setId(content.getId());
        news.setGameId(req.getGameId());
        news.setSummary(req.getSummary());
        news.setContentText(req.getContentText() != null ? req.getContentText() : "");
        news.setSourceName(req.getSourceName());
        news.setSourceUrl(req.getSourceUrl());
        news.setAuthor(req.getAuthor());
        if (Integer.valueOf(STATUS_PUBLISHED).equals(req.getStatus())) {
            news.setPublishTime(LocalDateTime.now());
        }
        gameNewsMapper.insert(news);
        if (org.springframework.util.StringUtils.hasText(req.getContentHtml())) {
            GameNewsContent html = new GameNewsContent();
            html.setId(content.getId());
            html.setContentHtml(req.getContentHtml());
            GameNewsContent existing = gameNewsContentMapper.selectById(content.getId());
            if (existing == null) {
                gameNewsContentMapper.insert(html);
            } else {
                gameNewsContentMapper.updateById(html);
            }
        }
        return content.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(GameNewsAdminSaveRequest req) {
        validateRequest(req, true);
        Content oldContent = fetchGameNewsContent(req.getId());
        GameNews oldNews = gameNewsMapper.selectById(req.getId());
        if (oldNews == null || Integer.valueOf(1).equals(oldNews.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }

        Content content = new Content();
        content.setId(req.getId());
        content.setTitle(req.getTitle());
        content.setCoverUrl(req.getCoverUrl());
        content.setStatus(req.getStatus());
        contentMapper.updateById(content);

        GameNews news = new GameNews();
        news.setId(req.getId());
        news.setGameId(req.getGameId());
        news.setSummary(req.getSummary());
        news.setContentText(req.getContentText() != null ? req.getContentText() : "");
        news.setSourceName(req.getSourceName());
        news.setSourceUrl(req.getSourceUrl());
        news.setAuthor(req.getAuthor());
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(oldContent.getStatus())
                && Integer.valueOf(STATUS_PUBLISHED).equals(req.getStatus())
                && oldNews.getPublishTime() == null) {
            news.setPublishTime(LocalDateTime.now());
        }
        gameNewsMapper.updateById(news);

        GameNewsContent existing = gameNewsContentMapper.selectById(req.getId());
        if (org.springframework.util.StringUtils.hasText(req.getContentHtml())) {
            GameNewsContent html = new GameNewsContent();
            html.setId(req.getId());
            html.setContentHtml(req.getContentHtml());
            if (existing == null) {
                gameNewsContentMapper.insert(html);
            } else {
                gameNewsContentMapper.updateById(html);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateContent(Long id, GameNewsContentUpdateRequest req) {
        if (id == null || req == null) {
            throw new IllegalArgumentException("新闻ID与正文内容不能为空");
        }
        fetchGameNewsContent(id);
        GameNews news = gameNewsMapper.selectById(id);
        if (news == null || Integer.valueOf(1).equals(news.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }
        GameNews newsUpdate = new GameNews();
        newsUpdate.setId(id);
        newsUpdate.setContentText(req.getContentText() != null ? req.getContentText() : "");
        gameNewsMapper.updateById(newsUpdate);

        GameNewsContent existing = gameNewsContentMapper.selectById(id);
        String html = req.getContentHtml() != null ? req.getContentHtml() : "";
        if (StringUtils.hasText(html) || existing != null) {
            GameNewsContent htmlEntity = new GameNewsContent();
            htmlEntity.setId(id);
            htmlEntity.setContentHtml(html);
            if (existing == null) {
                gameNewsContentMapper.insert(htmlEntity);
            } else {
                gameNewsContentMapper.updateById(htmlEntity);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        fetchGameNewsContent(id);
        validateStatus(status);
        Content content = new Content();
        content.setId(id);
        content.setStatus(status);
        contentMapper.updateById(content);

        if (Integer.valueOf(STATUS_PUBLISHED).equals(status)) {
            GameNews news = gameNewsMapper.selectById(id);
            if (news != null && news.getPublishTime() == null) {
                GameNews update = new GameNews();
                update.setId(id);
                update.setPublishTime(LocalDateTime.now());
                gameNewsMapper.updateById(update);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        fetchGameNewsContent(id);
        Content content = new Content();
        content.setId(id);
        content.setIsDeleted(1);
        contentMapper.updateById(content);

        GameNews news = new GameNews();
        news.setId(id);
        news.setIsDeleted(1);
        gameNewsMapper.updateById(news);
    }

    private Content fetchGameNewsContent(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少新闻ID");
        }
        Content content = contentMapper.selectById(id);
        if (content == null
                || !Integer.valueOf(CONTENT_TYPE_GAME_NEWS).equals(content.getContentType())
                || Integer.valueOf(1).equals(content.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }
        return content;
    }

    private void validateRequest(GameNewsAdminSaveRequest req, boolean needId) {
        if (req == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }
        if (needId && req.getId() == null) {
            throw new IllegalArgumentException("缺少新闻ID");
        }
        if (!StringUtils.hasText(req.getTitle())) {
            throw new IllegalArgumentException("标题不能为空");
        }
        if (req.getStatus() == null) {
            req.setStatus(STATUS_DRAFT);
        }
        validateStatus(req.getStatus());
    }

    private void validateStatus(Integer status) {
        if (status == null) {
            throw new IllegalArgumentException("鐘舵€佷笉鑳戒负绌?");
        }
        if (status != STATUS_DRAFT && status != STATUS_PUBLISHED && status != STATUS_OFFLINE) {
            throw new IllegalArgumentException("鐘舵€佸€间笉鍚堟硶锛屽彧鑳芥槸 0/1/2");
        }
    }
}
