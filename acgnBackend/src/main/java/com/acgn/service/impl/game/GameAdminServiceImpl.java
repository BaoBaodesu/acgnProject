package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.dto.game.GameBannerItemVO;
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
import com.acgn.util.FileUploadUtil;
import com.acgn.service.game.GameAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
public class GameAdminServiceImpl implements GameAdminService {

    private static final int CONTENT_TYPE_GAME = ContentType.GAME.getCode();

    private final ContentMapper contentMapper;
    private final GameMapper gameMapper;
    private final TagMapper tagMapper;
    private final ContentTagMapper contentTagMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final FileUploadUtil fileUploadUtil;
    private final GamePlatformPersistenceSupport gamePlatformPersistenceSupport;

    @Override
    public IPage<GameAdminVO> pageGames(GameAdminQuery query) {
        GameAdminQuery safeQuery = query == null ? new GameAdminQuery() : query;
        long pageNo = safeQuery.getPageNo() == null ? 1 : safeQuery.getPageNo();
        long pageSize = safeQuery.getPageSize() == null ? 20 : safeQuery.getPageSize();
        Page<Content> page = new Page<>(pageNo, pageSize);

        LambdaQueryWrapper<Content> wrapper = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, CONTENT_TYPE_GAME)
                .eq(safeQuery.getStatus() != null, Content::getStatus, safeQuery.getStatus())
                .like(StringUtils.hasText(safeQuery.getKeyword()), Content::getTitle, safeQuery.getKeyword())
                .eq(Content::getIsDeleted, 0);

        if (safeQuery.getTagId() != null) {
            List<Long> taggedIds = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                            .eq(ContentTag::getTagId, safeQuery.getTagId())
                            .eq(ContentTag::getContentType, CONTENT_TYPE_GAME))
                    .stream()
                    .map(ContentTag::getContentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(taggedIds)) {
                return new Page<>(pageNo, pageSize);
            }
            wrapper.in(Content::getId, taggedIds);
        }

        wrapper.orderByDesc(Content::getCreateTime);
        IPage<Content> contentPage = contentMapper.selectPage(page, wrapper);
        List<Content> records = contentPage.getRecords();
        if (CollectionUtils.isEmpty(records)) {
            return new Page<>(pageNo, pageSize);
        }

        List<Long> contentIds = records.stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, Game> gameMap = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(contentIds)).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Game::getId, Function.identity(), (a, b) -> a));
        Map<Long, List<String>> tagNamesMap = buildTagNames(contentIds);
        Map<Long, ContentStats> statsMap = contentStatsMapper.selectList(new LambdaQueryWrapper<ContentStats>()
                        .eq(ContentStats::getContentType, CONTENT_TYPE_GAME)
                        .in(ContentStats::getContentId, contentIds))
                .stream()
                .collect(Collectors.toMap(ContentStats::getContentId, Function.identity(), (a, b) -> a));

        return contentPage.convert(content -> {
            GameAdminVO vo = new GameAdminVO();
            vo.setId(content.getId());
            vo.setTitle(content.getTitle());
            vo.setCoverUrl(content.getCoverUrl());
            vo.setStatus(content.getStatus());

            Game game = gameMap.get(content.getId());
            if (game != null) {
                vo.setDeveloper(game.getDeveloper());
                vo.setPublisher(game.getPublisher());
                LocalDate releaseDate = game.getReleaseDate();
                vo.setReleaseDate(releaseDate == null ? null : releaseDate.toString());
                vo.setPlatformNames(GamePlatformCatalog.resolve(game.getPlatformCodeList()).stream()
                        .map(com.acgn.dto.game.GamePlatformVO::getName)
                        .collect(Collectors.toList()));
                vo.setUploadTime(game.getUploadTime());
                vo.setUpdateTime(game.getUpdateTime());
            }

            vo.setTagNames(tagNamesMap.getOrDefault(content.getId(), Collections.emptyList()));
            ContentStats stats = statsMap.get(content.getId());
            vo.setViewCount(stats == null ? 0L : stats.getViewCount());
            vo.setCollectCount(stats == null ? 0L : stats.getCollectCount());
            vo.setCommentCount(stats == null ? 0L : stats.getCommentCount());
            return vo;
        });
    }

    @Override
    public GameAdminDetailVO getDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        Content content = requireGameContent(id);
        Game game = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectById(id));

        GameAdminDetailVO vo = new GameAdminDetailVO();
        vo.setId(content.getId());
        vo.setTitle(content.getTitle());
        vo.setCoverUrl(content.getCoverUrl());
        vo.setStatus(content.getStatus());

        if (game != null) {
            vo.setCoverBannerUrl(game.getCoverBannerUrl());
            vo.setShowBanner(StringUtils.hasText(game.getCoverBannerUrl()));
            vo.setOfficialUrl(game.getOfficialUrl());
            vo.setDescription(game.getDescription());
            vo.setDeveloper(game.getDeveloper());
            vo.setPublisher(game.getPublisher());
            vo.setReleaseDate(game.getReleaseDate());
            vo.setDescrBrief(game.getDescrBrief());
            vo.setPlatformCodes(GamePlatformCatalog.normalizeCodes(game.getPlatformCodeList()));
        }

        List<Long> tagIds = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                        .eq(ContentTag::getContentId, id)
                        .eq(ContentTag::getContentType, CONTENT_TYPE_GAME))
                .stream()
                .map(ContentTag::getTagId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        vo.setTagIds(tagIds);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGame(GameAdminFormDTO form) {
        if (form == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }
        Content content = new Content();
        content.setContentType(CONTENT_TYPE_GAME);
        content.setTitle(form.getTitle());
        content.setCoverUrl(form.getCoverUrl());
        content.setStatus(form.getStatus());
        contentMapper.insert(content);

        Game game = new Game();
        game.setId(content.getId());
        game.setDeveloper(form.getDeveloper());
        game.setPublisher(form.getPublisher());
        game.setReleaseDate(form.getReleaseDate());
        game.setCoverBannerUrl(Boolean.TRUE.equals(form.getShowBanner()) ? form.getCoverBannerUrl() : null);
        game.setDescrBrief(form.getDescrBrief());
        game.setOfficialUrl(form.getOfficialUrl());
        game.setDescription(form.getDescription());
        game.setStatus(form.getStatus());
        gameMapper.insert(game);
        gamePlatformPersistenceSupport.savePlatformCodes(content.getId(), form.getPlatformCodes());
        bindTags(content.getId(), form.getTagIds());

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(CONTENT_TYPE_GAME);
        stats.setViewCount(0L);
        stats.setLikeCount(0L);
        stats.setCollectCount(0L);
        stats.setCommentCount(0L);
        contentStatsMapper.insert(stats);
        return content.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGame(GameAdminFormDTO form) {
        if (form == null || form.getId() == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        Content existingContent = requireGameContent(form.getId());
        Game existingGame = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectById(form.getId()));
        String oldCover = existingContent != null ? existingContent.getCoverUrl() : null;
        String oldBanner = existingGame != null ? existingGame.getCoverBannerUrl() : null;

        Content content = new Content();
        content.setId(form.getId());
        content.setTitle(form.getTitle());
        content.setCoverUrl(form.getCoverUrl());
        content.setStatus(form.getStatus());
        contentMapper.updateById(content);

        String newBannerUrl = Boolean.TRUE.equals(form.getShowBanner()) ? form.getCoverBannerUrl() : null;

        Game game = new Game();
        game.setId(form.getId());
        game.setDeveloper(form.getDeveloper());
        game.setPublisher(form.getPublisher());
        game.setReleaseDate(form.getReleaseDate());
        game.setCoverBannerUrl(newBannerUrl);
        game.setDescrBrief(form.getDescrBrief());
        game.setOfficialUrl(form.getOfficialUrl());
        game.setDescription(form.getDescription());
        game.setStatus(form.getStatus());
        gameMapper.updateById(game);
        gamePlatformPersistenceSupport.savePlatformCodes(form.getId(), form.getPlatformCodes());

        cleanupOldImage(oldCover, form.getCoverUrl());
        cleanupOldImage(oldBanner, newBannerUrl);

        contentTagMapper.delete(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, form.getId())
                .eq(ContentTag::getContentType, CONTENT_TYPE_GAME));
        bindTags(form.getId(), form.getTagIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (id == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        requireGameContent(id);

        Content content = new Content();
        content.setId(id);
        content.setStatus(status);
        contentMapper.updateById(content);

        Game game = new Game();
        game.setId(id);
        game.setStatus(status);
        gameMapper.updateById(game);
    }

    @Override
    public List<GameBannerItemVO> listBannerGamesForAdmin() {
        List<Long> publishedIds = contentMapper.selectList(
                        new LambdaQueryWrapper<Content>()
                                .eq(Content::getContentType, CONTENT_TYPE_GAME)
                                .eq(Content::getStatus, 1)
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
                        .orderByAsc(Game::getUpdateTime));
        if (CollectionUtils.isEmpty(games)) {
            return Collections.emptyList();
        }
        List<Long> ids = games.stream().map(Game::getId).collect(Collectors.toList());
        Map<Long, Content> contentMap = contentMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        List<GameBannerItemVO> result = new ArrayList<>();
        for (Game g : games) {
            GameBannerItemVO vo = new GameBannerItemVO();
            vo.setId(g.getId());
            Content c = contentMap.get(g.getId());
            vo.setTitle(c != null ? c.getTitle() : "");
            vo.setUpdateTime(g.getUpdateTime());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearBanner(Long gameId) {
        if (gameId == null) {
            return;
        }
        Game game = gameMapper.selectById(gameId);
        if (game == null || !StringUtils.hasText(game.getCoverBannerUrl())) {
            return;
        }
        String oldBanner = game.getCoverBannerUrl();
        game.setCoverBannerUrl(null);
        gameMapper.updateById(game);
        cleanupOldImage(oldBanner, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGame(Long id) {
        if (id == null) {
            return;
        }
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"game-delete-pre\",\"hypothesisId\":\"G1\",\"location\":\"GameAdminServiceImpl.java:254\",\"message\":\"delete_game_enter\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        Content content = requireGameContent(id);
        Game game = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectById(id));
        String oldCover = content.getCoverUrl();
        String oldBanner = game != null ? game.getCoverBannerUrl() : null;

        // 使用逻辑删除，确保与 @TableLogic 配置一致
        contentMapper.deleteById(id);
        if (game != null) {
            gameMapper.deleteById(id);
        }

        cleanupOldImage(oldCover, null);
        cleanupOldImage(oldBanner, null);
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"game-delete-pre\",\"hypothesisId\":\"G1\",\"location\":\"GameAdminServiceImpl.java:271\",\"message\":\"delete_game_done\",\"data\":{\"id\":" 
                + String.valueOf(id) + "},\"timestamp\":" + System.currentTimeMillis() + "}");
    }

    private Map<Long, List<String>> buildTagNames(List<Long> contentIds) {
        List<ContentTag> contentTags = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, CONTENT_TYPE_GAME)
                .in(ContentTag::getContentId, contentIds));
        if (CollectionUtils.isEmpty(contentTags)) {
            return Collections.emptyMap();
        }
        Set<Long> tagIds = contentTags.stream().map(ContentTag::getTagId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> tagNameMap = tagMapper.selectBatchIds(tagIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        contentTags.forEach(ct -> {
            String name = tagNameMap.get(ct.getTagId());
            if (!StringUtils.hasText(name)) {
                return;
            }
            result.computeIfAbsent(ct.getContentId(), k -> new java.util.ArrayList<>()).add(name);
        });
        result.replaceAll((k, v) -> v.stream().distinct().collect(Collectors.toList()));
        return result;
    }

    private void cleanupOldImage(String oldUrl, String newUrl) {
        if (!StringUtils.hasText(oldUrl)) {
            return;
        }
        if (StringUtils.hasText(newUrl) && Objects.equals(oldUrl, newUrl)) {
            return;
        }
        if (fileUploadUtil.isManagedUrl(oldUrl)) {
            fileUploadUtil.deleteFile(oldUrl);
        }
    }

    private void bindTags(Long contentId, List<Long> tagIds) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        tagIds.stream().filter(Objects::nonNull).distinct().forEach(tagId -> {
            ContentTag ct = new ContentTag();
            ct.setContentId(contentId);
            ct.setTagId(tagId);
            ct.setContentType(CONTENT_TYPE_GAME);
            contentTagMapper.insert(ct);
        });
    }

    private Content requireGameContent(Long id) {
        Content content = contentMapper.selectById(id);
        logJson("{\"sessionId\":\"875ada\",\"runId\":\"game-delete-pre\",\"hypothesisId\":\"G2\",\"location\":\"GameAdminServiceImpl.java:323\",\"message\":\"require_game_content\",\"data\":{\"id\":" 
                + (id == null ? "null" : String.valueOf(id)) 
                + ",\"exists\":" + (content != null) 
                + ",\"contentType\":" + (content == null ? "null" : String.valueOf(content.getContentType())) 
                + ",\"isDeleted\":" + (content == null ? "null" : String.valueOf(content.getIsDeleted())) 
                + "},\"timestamp\":" + System.currentTimeMillis() + "}");
        if (content == null
                || !Objects.equals(content.getContentType(), CONTENT_TYPE_GAME)
                || Objects.equals(content.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("游戏不存在");
        }
        return content;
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
