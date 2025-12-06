package com.acgn.modules.game.admin.service.impl;

import com.acgn.common.ContentType;
import com.acgn.dto.game.PageResult;
import com.acgn.entity.Content;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.mapper.TagMapper;
import com.acgn.modules.game.admin.dto.GameAdminQueryDTO;
import com.acgn.modules.game.admin.dto.GameAdminSaveDTO;
import com.acgn.modules.game.admin.mapper.GameMapper;
import com.acgn.modules.game.admin.mapper.GamePlatformMapMapper;
import com.acgn.modules.game.admin.mapper.GamePlatformMapper;
import com.acgn.modules.game.admin.service.GameAdminService;
import com.acgn.modules.game.admin.vo.GameAdminDetailVO;
import com.acgn.modules.game.admin.vo.GameAdminListVO;
import com.acgn.modules.game.admin.vo.PlatformBindVO;
import com.acgn.modules.game.entity.Game;
import com.acgn.modules.game.entity.GamePlatform;
import com.acgn.modules.game.entity.GamePlatformMap;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameAdminServiceImpl implements GameAdminService {

    private static final Set<Integer> ALLOWED_STATUS = new HashSet<>(Arrays.asList(0, 1, 2, 3));

    private final GameMapper gameMapper;
    private final GamePlatformMapper gamePlatformMapper;
    private final GamePlatformMapMapper gamePlatformMapMapper;
    private final ContentMapper contentMapper;
    private final ContentTagMapper contentTagMapper;
    private final TagMapper tagMapper;

    @Override
    public PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO) {
        int pageNo = queryDTO.getPageNo() == null ? 1 : queryDTO.getPageNo();
        int pageSize = queryDTO.getPageSize() == null ? 20 : queryDTO.getPageSize();

        QueryWrapper<Content> contentWrapper = new QueryWrapper<>();
        contentWrapper.eq("content_type", ContentType.GAME.getCode())
                .eq("is_deleted", 0);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword().trim();
            contentWrapper.like("title", keyword);
        }
        if (queryDTO.getStatus() != null) {
            contentWrapper.eq("status", queryDTO.getStatus());
        }
        contentWrapper.orderByDesc("update_time");

        Page<Content> page = new Page<>(pageNo, pageSize);
        Page<Content> result = contentMapper.selectPage(page, contentWrapper);

        if (result.getTotal() == 0 || CollectionUtils.isEmpty(result.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<Long> contentIds = result.getRecords().stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, Game> gameMap = gameMapper.selectBatchIds(contentIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Game::getId, g -> g));

        Set<Long> filteredIds = null;
        if (StringUtils.hasText(queryDTO.getPlatformCode())) {
            GamePlatform platform = gamePlatformMapper.selectOne(
                    new LambdaQueryWrapper<GamePlatform>().eq(GamePlatform::getCode, queryDTO.getPlatformCode()));
            if (platform != null) {
                List<Long> gameIds = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                                .eq(GamePlatformMap::getPlatformId, platform.getId()))
                        .stream()
                        .map(GamePlatformMap::getGameId)
                        .collect(Collectors.toList());
                filteredIds = new HashSet<>(gameIds);
            } else {
                return PageResult.empty(pageNo, pageSize);
            }
        }
        if (queryDTO.getTagId() != null) {
            List<Long> gameIdsByTag = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                            .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                            .eq(ContentTag::getTagId, queryDTO.getTagId()))
                    .stream()
                    .map(ContentTag::getContentId)
                    .collect(Collectors.toList());
            if (filteredIds == null) {
                filteredIds = new HashSet<>(gameIdsByTag);
            } else {
                filteredIds.retainAll(gameIdsByTag);
            }
        }
        if (filteredIds != null) {
            if (filteredIds.isEmpty()) {
                return PageResult.empty(pageNo, pageSize);
            }
            result.setRecords(result.getRecords().stream()
                    .filter(content -> filteredIds.contains(content.getId()))
                    .collect(Collectors.toList()));
            result.setTotal(result.getRecords().size());
        }

        List<Long> gameIds = result.getRecords().stream()
                .map(Content::getId)
                .collect(Collectors.toList());

        Map<Long, List<String>> platformNamesMap = loadPlatformNames(gameIds);
        Map<Long, List<String>> tagNamesMap = loadTagNames(gameIds);

        List<GameAdminListVO> items = result.getRecords().stream()
                .map(content -> {
                    Game game = gameMap.get(content.getId());
                    GameAdminListVO vo = new GameAdminListVO();
                    vo.setId(content.getId());
                    vo.setTitle(content.getTitle());
                    vo.setCoverImageUrl(content.getCoverUrl());
                    vo.setDeveloper(game == null ? null : game.getDeveloper());
                    vo.setPublisher(game == null ? null : game.getPublisher());
                    vo.setReleaseDate(game == null ? null : game.getReleaseDate());
                    vo.setStatus(content.getStatus());
                    vo.setPlatformNames(platformNamesMap.getOrDefault(content.getId(), Collections.emptyList()));
                    vo.setTagNames(tagNamesMap.getOrDefault(content.getId(), Collections.emptyList()));
                    vo.setUpdateTime(game == null ? null : game.getUpdateTime());
                    return vo;
                })
                .collect(Collectors.toList());

        return new PageResult<GameAdminListVO>()
                .setTotal(result.getTotal())
                .setPage(pageNo)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public GameAdminDetailVO getDetail(Long id) {
        Content content = contentMapper.selectById(id);
        if (content == null || Objects.equals(content.getIsDeleted(), 1)) {
            return null;
        }
        Game game = gameMapper.selectById(id);
        if (game == null || Boolean.TRUE.equals(game.getIsDeleted())) {
            return null;
        }

        List<GamePlatformMap> mappings = gamePlatformMapMapper.selectList(
                new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, id));
        final Map<Long, GamePlatform> platformMap = fetchPlatformMap(mappings);
        List<PlatformBindVO> platformVos = mappings.stream().map(map -> {
            PlatformBindVO vo = new PlatformBindVO();
            GamePlatform platform = platformMap.get(map.getPlatformId());
            if (platform != null) {
                vo.setPlatformId(platform.getId());
                vo.setPlatformCode(platform.getCode());
                vo.setPlatformName(platform.getName());
            }
            vo.setNote(map.getNote());
            return vo;
        }).collect(Collectors.toList());

        List<Long> tagIds = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                        .eq(ContentTag::getContentId, id)
                        .eq(ContentTag::getContentType, ContentType.GAME.getCode()))
                .stream()
                .map(ContentTag::getTagId)
                .collect(Collectors.toList());

        GameAdminDetailVO vo = new GameAdminDetailVO();
        vo.setId(content.getId());
        vo.setTitle(content.getTitle());
        vo.setCoverImageUrl(content.getCoverUrl());
        vo.setCoverBannerUrl(game.getCoverBannerUrl());
        vo.setDescrBrief(game.getDescrBrief());
        vo.setDeveloper(game.getDeveloper());
        vo.setPublisher(game.getPublisher());
        vo.setReleaseDate(game.getReleaseDate());
        vo.setStatus(content.getStatus());
        vo.setPlatforms(platformVos);
        vo.setTagIds(tagIds);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGame(GameAdminSaveDTO dto) {
        validate(dto);
        Date now = new Date();
        Integer status = dto.getStatus() == null ? 0 : dto.getStatus();
        Assert.isTrue(ALLOWED_STATUS.contains(status), "非法的状态值");

        Content content = new Content();
        content.setContentType(ContentType.GAME.getCode());
        content.setTitle(dto.getTitle());
        content.setCoverUrl(dto.getCoverImageUrl());
        content.setStatus(status);
        contentMapper.insert(content);

        Game game = Game.builder()
                .id(content.getId())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .releaseDate(dto.getReleaseDate())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .status(status)
                .downloadCount(0L)
                .uploadTime(now)
                .updateTime(now)
                .isDeleted(Boolean.FALSE)
                .build();
        gameMapper.insert(game);

        savePlatformMappings(content.getId(), dto.getPlatforms());
        saveTags(content.getId(), dto.getTagIds());
        return content.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGame(GameAdminSaveDTO dto) {
        Assert.notNull(dto.getId(), "游戏ID不能为空");
        validate(dto);
        Content content = contentMapper.selectById(dto.getId());
        Assert.notNull(content, "游戏不存在");
        Assert.isTrue(!Objects.equals(content.getIsDeleted(), 1), "游戏已被删除");
        Integer status = dto.getStatus() == null ? content.getStatus() : dto.getStatus();
        Assert.isTrue(ALLOWED_STATUS.contains(status), "非法的状态值");

        content.setTitle(dto.getTitle());
        content.setCoverUrl(dto.getCoverImageUrl());
        content.setStatus(status);
        contentMapper.updateById(content);

        Game existing = gameMapper.selectById(dto.getId());
        if (existing == null) {
            existing = new Game();
            existing.setId(dto.getId());
        }
        existing.setDeveloper(dto.getDeveloper());
        existing.setPublisher(dto.getPublisher());
        existing.setReleaseDate(dto.getReleaseDate());
        existing.setCoverBannerUrl(dto.getCoverBannerUrl());
        existing.setDescrBrief(dto.getDescrBrief());
        existing.setStatus(status);
        existing.setUpdateTime(new Date());
        if (gameMapper.selectById(dto.getId()) == null) {
            gameMapper.insert(existing);
        } else {
            gameMapper.updateById(existing);
        }

        gamePlatformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, dto.getId()));
        savePlatformMappings(dto.getId(), dto.getPlatforms());

        contentTagMapper.delete(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, dto.getId())
                .eq(ContentTag::getContentType, ContentType.GAME.getCode()));
        saveTags(dto.getId(), dto.getTagIds());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Assert.notNull(id, "游戏ID不能为空");
        Assert.isTrue(ALLOWED_STATUS.contains(status), "非法的状态值");
        Content content = contentMapper.selectById(id);
        Assert.notNull(content, "游戏不存在");
        Assert.isTrue(!Objects.equals(content.getIsDeleted(), 1), "游戏已被删除");
        content.setStatus(status);
        contentMapper.updateById(content);

        Game game = gameMapper.selectById(id);
        if (game != null) {
            game.setStatus(status);
            game.setUpdateTime(new Date());
            gameMapper.updateById(game);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLogic(Long id) {
        Assert.notNull(id, "游戏ID不能为空");
        Content content = contentMapper.selectById(id);
        if (content != null && !Objects.equals(content.getIsDeleted(), 1)) {
            content.setIsDeleted(1);
            content.setStatus(3);
            contentMapper.updateById(content);
        }
        Game game = gameMapper.selectById(id);
        if (game != null && !Boolean.TRUE.equals(game.getIsDeleted())) {
            game.setIsDeleted(Boolean.TRUE);
            game.setStatus(3);
            game.setUpdateTime(new Date());
            gameMapper.updateById(game);
        }

        gamePlatformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, id));
        contentTagMapper.delete(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, id)
                .eq(ContentTag::getContentType, ContentType.GAME.getCode()));
    }

    private void validate(GameAdminSaveDTO dto) {
        Assert.isTrue(!CollectionUtils.isEmpty(dto.getPlatforms()), "请至少绑定一个平台");
        Assert.hasText(dto.getTitle(), "标题不能为空");
        Assert.hasText(dto.getDeveloper(), "开发商不能为空");
    }

    private void savePlatformMappings(Long gameId, List<PlatformBindVO> platforms) {
        if (CollectionUtils.isEmpty(platforms)) {
            return;
        }
        for (PlatformBindVO platform : platforms) {
            Long platformId = resolvePlatformId(platform);
            GamePlatformMap mapping = GamePlatformMap.builder()
                    .gameId(gameId)
                    .platformId(platformId)
                    .note(platform.getNote())
                    .build();
            gamePlatformMapMapper.insert(mapping);
        }
    }

    private Long resolvePlatformId(PlatformBindVO platform) {
        if (platform.getPlatformId() != null) {
            return platform.getPlatformId();
        }
        if (StringUtils.hasText(platform.getPlatformCode())) {
            GamePlatform entity = gamePlatformMapper.selectOne(new LambdaQueryWrapper<GamePlatform>()
                    .eq(GamePlatform::getCode, platform.getPlatformCode()));
            Assert.notNull(entity, "平台不存在: " + platform.getPlatformCode());
            return entity.getId();
        }
        throw new IllegalArgumentException("平台信息不完整");
    }

    private void saveTags(Long gameId, List<Long> tagIds) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        for (Long tagId : tagIds) {
            ContentTag contentTag = new ContentTag();
            contentTag.setContentId(gameId);
            contentTag.setTagId(tagId);
            contentTag.setContentType(ContentType.GAME.getCode());
            contentTagMapper.insert(contentTag);
        }
    }

    private Map<Long, List<String>> loadPlatformNames(List<Long> gameIds) {
        if (CollectionUtils.isEmpty(gameIds)) {
            return Collections.emptyMap();
        }
        List<GamePlatformMap> mappings = gamePlatformMapMapper.selectList(
                new LambdaQueryWrapper<GamePlatformMap>().in(GamePlatformMap::getGameId, gameIds));
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }
        Map<Long, GamePlatform> platforms = fetchPlatformMap(mappings);
        Map<Long, List<String>> result = new HashMap<>();
        for (GamePlatformMap map : mappings) {
            GamePlatform platform = platforms.get(map.getPlatformId());
            if (platform == null) {
                continue;
            }
            result.computeIfAbsent(map.getGameId(), k -> new ArrayList<>()).add(platform.getName());
        }
        return result;
    }

    private Map<Long, GamePlatform> fetchPlatformMap(List<GamePlatformMap> mappings) {
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }
        Set<Long> ids = mappings.stream()
                .map(GamePlatformMap::getPlatformId)
                .collect(Collectors.toSet());
        return gamePlatformMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(GamePlatform::getId, p -> p, (a, b) -> a));
    }

    private Map<Long, List<String>> loadTagNames(List<Long> gameIds) {
        if (CollectionUtils.isEmpty(gameIds)) {
            return Collections.emptyMap();
        }
        List<ContentTag> contentTags = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                .in(ContentTag::getContentId, gameIds));
        if (CollectionUtils.isEmpty(contentTags)) {
            return Collections.emptyMap();
        }
        Set<Long> tagIds = contentTags.stream()
                .map(ContentTag::getTagId)
                .collect(Collectors.toSet());
        Map<Long, String> tagNameMap = tagMapper.selectBatchIds(tagIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        for (ContentTag tag : contentTags) {
            String name = tagNameMap.get(tag.getTagId());
            if (!StringUtils.hasText(name)) {
                continue;
            }
            result.computeIfAbsent(tag.getContentId(), k -> new ArrayList<>()).add(name);
        }
        return result;
    }
}
