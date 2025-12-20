package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Game;
import com.acgn.entity.GamePlatformMap;
import com.acgn.entity.Tag;
import com.acgn.entity.GamePlatform;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.GamePlatformMapMapper;
import com.acgn.mapper.GamePlatformMapper;
import com.acgn.mapper.TagMapper;
import com.acgn.service.game.GameAdminService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDate;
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

    private final ContentMapper contentMapper;
    private final GameMapper gameMapper;
    private final GamePlatformMapper gamePlatformMapper;
    private final GamePlatformMapMapper gamePlatformMapMapper;
    private final TagMapper tagMapper;
    private final ContentTagMapper contentTagMapper;
    private final ContentStatsMapper contentStatsMapper;

    private static final int CONTENT_TYPE_GAME = ContentType.GAME.getCode();

    @Override
    public IPage<GameAdminVO> pageGames(GameAdminQuery query) {
        GameAdminQuery safeQuery = query == null ? new GameAdminQuery() : query;
        long pageNo = safeQuery.getPageNo() == null ? 1 : safeQuery.getPageNo();
        long pageSize = safeQuery.getPageSize() == null ? 20 : safeQuery.getPageSize();
        Page<Content> page = new Page<>(pageNo, pageSize);

        LambdaQueryWrapper<Content> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Content::getContentType, CONTENT_TYPE_GAME)
                .eq(safeQuery.getStatus() != null, Content::getStatus, safeQuery.getStatus())
                .like(StringUtils.hasText(safeQuery.getKeyword()), Content::getTitle, safeQuery.getKeyword())
                .eq(Content::getIsDeleted, 0);

        // filter by platform
        if (StringUtils.hasText(safeQuery.getPlatformCode())) {
            GamePlatform platform = gamePlatformMapper.selectOne(new LambdaQueryWrapper<GamePlatform>()
                    .eq(GamePlatform::getCode, safeQuery.getPlatformCode()));
            if (platform == null) {
                return new Page<>(pageNo, pageSize);
            }
            List<Long> gameIds = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                            .eq(GamePlatformMap::getPlatformId, platform.getId()))
                    .stream()
                    .map(GamePlatformMap::getGameId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(gameIds)) {
                return new Page<>(pageNo, pageSize);
            }
            wrapper.in(Content::getId, gameIds);
        }

        // filter by tag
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

        Map<Long, Game> gameMap = gameMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Game::getId, Function.identity(), (a, b) -> a));

        Map<Long, List<String>> platformNamesMap = buildPlatformNames(contentIds);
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
                vo.setUploadTime(game.getUploadTime());
                vo.setUpdateTime(game.getUpdateTime());
            }

            vo.setPlatformNames(platformNamesMap.getOrDefault(content.getId(), Collections.emptyList()));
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
        Content content = contentMapper.selectById(id);
        if (content == null || !Objects.equals(content.getContentType(), CONTENT_TYPE_GAME) || Objects.equals(content.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("游戏不存在");
        }
        Game game = gameMapper.selectById(id);

        GameAdminDetailVO vo = new GameAdminDetailVO();
        vo.setId(content.getId());
        vo.setTitle(content.getTitle());
        vo.setCoverUrl(content.getCoverUrl());
        vo.setStatus(content.getStatus());

        if (game != null) {
            vo.setCoverBannerUrl(game.getCoverBannerUrl());
            vo.setDeveloper(game.getDeveloper());
            vo.setPublisher(game.getPublisher());
            vo.setReleaseDate(game.getReleaseDate());
            vo.setDescrBrief(game.getDescrBrief());
        }

        List<GamePlatformMap> platformMaps = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .eq(GamePlatformMap::getGameId, id));
        List<Long> platformIds = platformMaps.stream().map(GamePlatformMap::getPlatformId).filter(Objects::nonNull).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(platformIds)) {
            Map<Long, String> codeMap = gamePlatformMapper.selectBatchIds(platformIds).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(GamePlatform::getId, GamePlatform::getCode, (a, b) -> a));
            List<String> codes = platformIds.stream()
                    .map(codeMap::get)
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(Collectors.toList());
            vo.setPlatformCodes(codes);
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
        content.setVipOnly(0);
        content.setPricePoints(0);
        contentMapper.insert(content);

        Game game = new Game();
        game.setId(content.getId());
        game.setDeveloper(form.getDeveloper());
        game.setPublisher(form.getPublisher());
        game.setReleaseDate(form.getReleaseDate());
        game.setCoverBannerUrl(form.getCoverBannerUrl());
        game.setDescrBrief(form.getDescrBrief());
        game.setStatus(form.getStatus());
        gameMapper.insert(game);

        bindPlatforms(content.getId(), form.getPlatformCodes());
        bindTags(content.getId(), form.getTagIds());

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(CONTENT_TYPE_GAME);
        stats.setViewCount(0L);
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
        Content content = new Content();
        content.setId(form.getId());
        content.setTitle(form.getTitle());
        content.setCoverUrl(form.getCoverUrl());
        content.setStatus(form.getStatus());
        contentMapper.updateById(content);

        Game game = new Game();
        game.setId(form.getId());
        game.setDeveloper(form.getDeveloper());
        game.setPublisher(form.getPublisher());
        game.setReleaseDate(form.getReleaseDate());
        game.setCoverBannerUrl(form.getCoverBannerUrl());
        game.setDescrBrief(form.getDescrBrief());
        game.setStatus(form.getStatus());
        gameMapper.updateById(game);

        gamePlatformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, form.getId()));
        bindPlatforms(form.getId(), form.getPlatformCodes());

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
    @Transactional(rollbackFor = Exception.class)
    public void deleteGame(Long id) {
        if (id == null) {
            return;
        }
        Content content = contentMapper.selectById(id);
        if (content != null) {
            content.setIsDeleted(1);
            contentMapper.updateById(content);
        }
        Game game = gameMapper.selectById(id);
        if (game != null) {
            game.setIsDeleted(1);
            gameMapper.updateById(game);
        }
    }

    @Override
    public List<GamePlatform> listPlatforms() {
        return gamePlatformMapper.selectList(null);
    }

    private Map<Long, List<String>> buildPlatformNames(List<Long> contentIds) {
        List<GamePlatformMap> mappings = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .in(GamePlatformMap::getGameId, contentIds));
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }
        Set<Long> platformIds = mappings.stream().map(GamePlatformMap::getPlatformId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(platformIds)) {
            return Collections.emptyMap();
        }
        Map<Long, String> platformNameMap = gamePlatformMapper.selectBatchIds(platformIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(GamePlatform::getId, GamePlatform::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        mappings.forEach(map -> {
            String name = platformNameMap.get(map.getPlatformId());
            if (!StringUtils.hasText(name)) {
                return;
            }
            result.computeIfAbsent(map.getGameId(), k -> new java.util.ArrayList<>()).add(name);
        });
        result.replaceAll((k, v) -> v.stream().distinct().collect(Collectors.toList()));
        return result;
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

    private void bindPlatforms(Long gameId, List<String> platformCodes) {
        if (CollectionUtils.isEmpty(platformCodes)) {
            return;
        }
        List<GamePlatform> platforms = gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>()
                .in(GamePlatform::getCode, platformCodes));
        Map<String, Long> platformIdMap = platforms.stream()
                .collect(Collectors.toMap(GamePlatform::getCode, GamePlatform::getId, (a, b) -> a));
        platformCodes.stream()
                .map(code -> platformIdMap.get(code))
                .filter(Objects::nonNull)
                .distinct()
                .forEach(platformId -> {
                    GamePlatformMap map = new GamePlatformMap();
                    map.setGameId(gameId);
                    map.setPlatformId(platformId);
                    gamePlatformMapMapper.insert(map);
                });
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
}
