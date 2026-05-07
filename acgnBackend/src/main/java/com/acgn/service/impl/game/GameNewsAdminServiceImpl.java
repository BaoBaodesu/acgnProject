package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.config.StorageProperties;
import com.acgn.dto.game.news.GameNewsAdminQueryRequest;
import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.dto.game.news.GameNewsContentUpdateRequest;
import com.acgn.entity.Content;
import com.acgn.entity.GameNewsContent;
import com.acgn.entity.game.GameNews;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.game.GameNewsAdminService;
import com.acgn.util.FileUploadUtil;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsAdminDetailVO;
import com.acgn.vo.game.news.GameNewsAdminListItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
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
    private final FileUploadUtil fileUploadUtil;
    private final StorageProperties storageProperties;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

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
        syncHtmlContent(content.getId(), req.getContentHtml());
        contentCacheInvalidationService.evictGameNews(content.getId());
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

        String oldCover = oldContent.getCoverUrl();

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

        cleanupOldImage(oldCover, req.getCoverUrl());
        syncHtmlContent(req.getId(), req.getContentHtml());
        contentCacheInvalidationService.evictGameNews(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateContent(Long id, GameNewsContentUpdateRequest req) {
        if (id == null || req == null) {
            throw new IllegalArgumentException("新闻ID与正文内容不能为空");
        }
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"news-content-pre\",\"hypothesisId\":\"N1\",\"location\":\"GameNewsAdminServiceImpl.java:223\",\"message\":\"update_content_enter\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) 
                + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        fetchGameNewsContent(id);
        GameNews news = gameNewsMapper.selectById(id);
        if (news == null || Integer.valueOf(1).equals(news.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }
        GameNews newsUpdate = new GameNews();
        newsUpdate.setId(id);
        newsUpdate.setContentText(req.getContentText() != null ? req.getContentText() : "");
        gameNewsMapper.updateById(newsUpdate);
        syncHtmlContent(id, req.getContentHtml());
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"news-content-pre\",\"hypothesisId\":\"N1\",\"location\":\"GameNewsAdminServiceImpl.java:236\",\"message\":\"update_content_done\",\"data\":{\"id\":" 
                + String.valueOf(id) + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        contentCacheInvalidationService.evictGameNews(id);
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
        contentCacheInvalidationService.evictGameNews(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        Content existing = fetchGameNewsContent(id);
        String oldCover = existing.getCoverUrl();

        // 使用 MyBatis-Plus 逻辑删除，避免生成非法 SQL
        contentMapper.deleteById(id);
        gameNewsMapper.deleteById(id);

        // 清理封面单文件
        cleanupOldImage(oldCover, null);

        // 额外清理该新闻下的所有图片目录：FileData/cover/game-news/{id}
        deleteGameNewsFolder(id);
        contentCacheInvalidationService.evictGameNews(id);
    }

    /**
     * 删除游戏新闻关联的封面与正文图片目录：FileData/cover/game-news/{newsId}
     */
    private void deleteGameNewsFolder(Long newsId) {
        if (newsId == null) {
            return;
        }
        try {
            String root = storageProperties.getLocalRoot();
            if (!org.springframework.util.StringUtils.hasText(root)) {
                return;
            }
            java.nio.file.Path base = java.nio.file.Paths.get(root).toAbsolutePath().normalize();
            java.nio.file.Path dir = base.resolve(java.nio.file.Paths.get("cover", "game-news", String.valueOf(newsId))).normalize();
            if (!dir.startsWith(base)) {
                return;
            }
            if (!java.nio.file.Files.exists(dir)) {
                return;
            }
            try (java.util.stream.Stream<java.nio.file.Path> walk = java.nio.file.Files.walk(dir)) {
                walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try {
                        java.nio.file.Files.deleteIfExists(path);
                    } catch (java.io.IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        } catch (java.io.IOException ex) {
            // ignore IO errors during cleanup
            return;
        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof java.io.IOException) {
                // ignore IO errors during cleanup
                return;
            }
        }
    }

    private Content fetchGameNewsContent(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少新闻ID");
        }
        Content content = contentMapper.selectById(id);
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"news-content-pre\",\"hypothesisId\":\"N2\",\"location\":\"GameNewsAdminServiceImpl.java:283\",\"message\":\"fetch_game_news_content\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) 
                + ",\"exists\":" + (content != null) 
                + ",\"contentType\":" + (content == null ? "null" : String.valueOf(content.getContentType())) 
                + ",\"isDeleted\":" + (content == null ? "null" : String.valueOf(content.getIsDeleted())) 
                + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        if (content == null
                || !Integer.valueOf(CONTENT_TYPE_GAME_NEWS).equals(content.getContentType())
                || Integer.valueOf(1).equals(content.getIsDeleted())) {
            throw new IllegalArgumentException("新闻不存在");
        }
        return content;
    }

    private void syncHtmlContent(Long id, String contentHtml) {
        GameNewsContent existing = gameNewsContentMapper.selectById(id);
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"news-content-pre\",\"hypothesisId\":\"N3\",\"location\":\"GameNewsAdminServiceImpl.java:293\",\"message\":\"sync_html_before\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) 
                + ",\"hasExisting\":" + (existing != null) 
                + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        if (!StringUtils.hasText(contentHtml)) {
            if (existing != null) {
                gameNewsContentMapper.deleteById(id);
            }
            return;
        }
        GameNewsContent html = new GameNewsContent();
        html.setId(id);
        html.setContentHtml(contentHtml);
        if (existing == null) {
            gameNewsContentMapper.insert(html);
        } else {
            gameNewsContentMapper.updateById(html);
        }
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"news-content-pre\",\"hypothesisId\":\"N3\",\"location\":\"GameNewsAdminServiceImpl.java:305\",\"message\":\"sync_html_after\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) 
                + "},\"timestamp\":" + System.currentTimeMillis() + "}");
    }

    private void cleanupOldImage(String oldUrl, String newUrl) {
        if (!StringUtils.hasText(oldUrl)) {
            return;
        }
        if (StringUtils.hasText(newUrl) && java.util.Objects.equals(oldUrl, newUrl)) {
            return;
        }
        if (fileUploadUtil.isManagedUrl(oldUrl)) {
            fileUploadUtil.deleteFile(oldUrl);
        }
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
            throw new IllegalArgumentException("状态不能为空");
        }
        if (status != STATUS_DRAFT && status != STATUS_PUBLISHED && status != STATUS_OFFLINE) {
            throw new IllegalArgumentException("状态只支持 0/1/2");
        }
    }

    private void logJson(String json) {
        // #region agent log
        try {
            Files.write(
                    Paths.get("e:/springBootProject/acgnProject/debug-875ada.log"),
                    (json + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
        // #endregion
    }
}
