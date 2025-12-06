package com.acgn.modules.game.admin.service.impl;

import com.acgn.common.ContentType;
import com.acgn.dto.game.PageResult;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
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
import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.modules.game.entity.Game;
import com.acgn.modules.game.entity.GamePlatform;
import com.acgn.modules.game.entity.GamePlatformMap;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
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

    private static final int STATUS_MIN = 0;
    private static final int STATUS_MAX = 3;

    private final GameMapper gameMapper;
    private final GamePlatformMapper gamePlatformMapper;
    private final GamePlatformMapMapper gamePlatformMapMapper;
    private final ContentTagMapper contentTagMapper;
    private final TagMapper tagMapper;
    private final ContentMapper contentMapper;

    @Override
    public PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO) {
        int pageNo = queryDTO.getPageNo() == null ? 1 : queryDTO.getPageNo();
        int pageSize = queryDTO.getPageSize() == null ? 20 : queryDTO.getPageSize();
        Page<Game> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<Game> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Game::getIsDeleted, Boolean.FALSE);

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword();
            List<Long> contentIds = contentMapper.selectList(new LambdaQueryWrapper<Content>()
                            .eq(Content::getContentType, ContentType.GAME.getCode())
                            .like(Content::getTitle, keyword))
                    .stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(contentIds)) {
                return PageResult.<GameAdminListVO>empty(pageNo, pageSize);
            }
            wrapper.in(Game::getId, contentIds);
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Game::getStatus, queryDTO.getStatus());
        }
        if (StringUtils.hasText(queryDTO.getPlatformCode())) {
            GamePlatform platform = gamePlatformMapper.selectOne(new LambdaQueryWrapper<GamePlatform>()
                    .eq(GamePlatform::getCode, queryDTO.getPlatformCode()));
            if (platform == null) {
                return PageResult.<GameAdminListVO>empty(pageNo, pageSize);
            }
            List<Long> gameIds = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                            .eq(GamePlatformMap::getPlatformId, platform.getId()))
                    .stream()
                    .map(GamePlatformMap::getGameId)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(gameIds)) {
                return PageResult.<GameAdminListVO>empty(pageNo, pageSize);
            }
            wrapper.in(Game::getId, gameIds);
        }
        if (queryDTO.getReleaseStart() != null) {
            wrapper.ge(Game::getReleaseDate, queryDTO.getReleaseStart());
        }
        if (queryDTO.getReleaseEnd() != null) {
            wrapper.le(Game::getReleaseDate, queryDTO.getReleaseEnd());
        }
        if (queryDTO.getTagId() != null) {
            wrapper.inSql(Game::getId, "select content_id from content_tag where content_type = " + ContentType.GAME.getCode() + " and tag_id = " + queryDTO.getTagId());
        }
        wrapper.orderByDesc(Game::getUpdateTime);
        IPage<Game> gamePage = gameMapper.selectPage(page, wrapper);
        if (CollectionUtils.isEmpty(gamePage.getRecords())) {
            return PageResult.<GameAdminListVO>empty(pageNo, pageSize);
        }

        List<Game> records = gamePage.getRecords();
        List<Long> gameIds = records.stream().map(Game::getId).collect(Collectors.toList());

        Map<Long, Content> contentById = gameIds.isEmpty() ? Collections.emptyMap() : contentMapper.selectBatchIds(gameIds)
                .stream()
                .collect(Collectors.toMap(Content::getId, Function.identity()));

        Map<Long, List<GamePlatformMap>> platformMapByGame = Collections.emptyMap();
        if (!CollectionUtils.isEmpty(gameIds)) {
            List<GamePlatformMap> platformMaps = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                    .in(GamePlatformMap::getGameId, gameIds));
            platformMapByGame = platformMaps.stream().collect(Collectors.groupingBy(GamePlatformMap::getGameId));
        }

        Set<Long> platformIds = platformMapByGame.values().stream()
                .flatMap(List::stream)
                .map(GamePlatformMap::getPlatformId)
                .collect(Collectors.toSet());
        Map<Long, GamePlatform> platformById = platformIds.isEmpty()
                ? Collections.emptyMap()
                : gamePlatformMapper.selectBatchIds(platformIds)
                .stream().collect(Collectors.toMap(GamePlatform::getId, Function.identity()));

        Map<Long, List<ContentTag>> contentTagsByGame = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                .in(ContentTag::getContentId, gameIds))
                .stream().collect(Collectors.groupingBy(ContentTag::getContentId));
        Set<Long> tagIds = contentTagsByGame.values().stream()
                .flatMap(List::stream)
                .map(ContentTag::getTagId)
                .collect(Collectors.toSet());
        Map<Long, Tag> tagById = tagIds.isEmpty() ? Collections.emptyMap() : tagMapper.selectBatchIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, Function.identity()));

        List<GameAdminListVO> items = records.stream().map(game -> {
            Content content = contentById.get(game.getId());
            GameAdminListVO vo = new GameAdminListVO();
            vo.setId(game.getId());
            vo.setTitle(content == null ? null : content.getTitle());
            vo.setOriginalTitle(game.getOriginalTitle());
            vo.setCoverImageUrl(content == null ? null : content.getCoverUrl());
            vo.setDeveloper(game.getDeveloper());
            vo.setPublisher(game.getPublisher());
            vo.setReleaseDate(game.getReleaseDate());
            vo.setStatus(game.getStatus());
            vo.setUpdateTime(game.getUpdateTime());

            List<GamePlatformMap> maps = platformMapByGame.getOrDefault(game.getId(), Collections.emptyList());
            List<String> platformNames = maps.stream()
                    .map(GamePlatformMap::getPlatformId)
                    .map(platformById::get)
                    .filter(Objects::nonNull)
                    .map(GamePlatform::getName)
                    .collect(Collectors.toList());
            vo.setPlatformNames(platformNames);

            List<String> tagNames = contentTagsByGame.getOrDefault(game.getId(), Collections.emptyList())
                    .stream()
                    .map(ContentTag::getTagId)
                    .map(tagById::get)
                    .filter(Objects::nonNull)
                    .map(Tag::getName)
                    .collect(Collectors.toList());
            vo.setTagNames(tagNames);
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<GameAdminListVO>()
                .setPage(pageNo)
                .setPageSize(pageSize)
                .setTotal(gamePage.getTotal())
                .setItems(items);
    }

    @Override
    public GameAdminDetailVO getDetail(Long id) {
        Game game = gameMapper.selectById(id);
        if (game == null || Boolean.TRUE.equals(game.getIsDeleted())) {
            return null;
        }
        GameAdminDetailVO vo = new GameAdminDetailVO();
        vo.setId(game.getId());
        Content content = contentMapper.selectById(id);
        vo.setTitle(content == null ? null : content.getTitle());
        vo.setOriginalTitle(game.getOriginalTitle());
        vo.setAlias(game.getAlias());
        vo.setCoverImageUrl(content == null ? null : content.getCoverUrl());
        vo.setCoverBannerUrl(game.getCoverBannerUrl());
        vo.setDescrBrief(game.getDescrBrief());
        vo.setDescription(game.getDescription());
        vo.setDeveloper(game.getDeveloper());
        vo.setPublisher(game.getPublisher());
        vo.setReleaseDate(game.getReleaseDate());
        vo.setRegion(game.getRegion());
        vo.setGenres(game.getGenres());
        vo.setLanguageSupport(game.getLanguageSupport());
        vo.setPlayerMin(game.getPlayerMin());
        vo.setPlayerMax(game.getPlayerMax());
        vo.setCoOpSupport(game.getCoOpSupport());
        vo.setStatus(game.getStatus());

        List<GamePlatformMap> platformMaps = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .eq(GamePlatformMap::getGameId, id));
        Set<Long> platformIds = platformMaps.stream().map(GamePlatformMap::getPlatformId).collect(Collectors.toSet());
        Map<Long, GamePlatform> platformById = platformIds.isEmpty()
                ? Collections.emptyMap()
                : gamePlatformMapper.selectBatchIds(platformIds)
                .stream().collect(Collectors.toMap(GamePlatform::getId, Function.identity()));

        List<PlatformBindVO> bindVOS = platformMaps.stream().map(map -> {
            PlatformBindVO bindVO = new PlatformBindVO();
            GamePlatform platform = platformById.get(map.getPlatformId());
            bindVO.setPlatformCode(platform == null ? null : platform.getCode());
            bindVO.setPlatformName(platform == null ? null : platform.getName());
            bindVO.setReleaseDate(null);
            bindVO.setEdition(map.getNote());
            bindVO.setStoreUrl(null);
            return bindVO;
        }).collect(Collectors.toList());
        vo.setPlatforms(bindVOS);

        List<Long> tagIds = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                        .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                        .eq(ContentTag::getContentId, id))
                .stream()
                .map(ContentTag::getTagId)
                .collect(Collectors.toList());
        vo.setTagIds(tagIds);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGame(GameAdminSaveDTO dto) {
        validateSaveDto(dto);
        Date now = new Date();
        Content content = new Content();
        content.setContentType(ContentType.GAME.getCode());
        content.setTitle(dto.getTitle());
        content.setCoverUrl(dto.getCoverImageUrl());
        content.setStatus(dto.getStatus());
        contentMapper.insert(content);
        Game game = Game.builder()
                .id(content.getId())
                .originalTitle(dto.getOriginalTitle())
                .alias(dto.getAlias())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .releaseDate(dto.getReleaseDate())
                .status(dto.getStatus())
                .uploadTime(now)
                .updateTime(now)
                .isDeleted(Boolean.FALSE)
                .build();
        gameMapper.insert(game);
        savePlatforms(game.getId(), dto.getPlatforms());
        saveTags(game.getId(), dto.getTagIds());
        return game.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGame(GameAdminSaveDTO dto) {
        if (dto.getId() == null) {
            throw new IllegalArgumentException("游戏ID不能为空");
        }
        validateSaveDto(dto);
        Game existing = gameMapper.selectById(dto.getId());
        if (existing == null || Boolean.TRUE.equals(existing.getIsDeleted())) {
            throw new IllegalArgumentException("游戏不存在");
        }
        Content content = contentMapper.selectById(dto.getId());
        if (content == null) {
            content = new Content();
            content.setId(dto.getId());
            content.setContentType(ContentType.GAME.getCode());
        }
        content.setTitle(dto.getTitle());
        content.setCoverUrl(dto.getCoverImageUrl());
        content.setStatus(dto.getStatus());
        if (content.getId() == null) {
            contentMapper.insert(content);
        } else {
            contentMapper.updateById(content);
        }
        Game game = Game.builder()
                .id(dto.getId())
                .originalTitle(dto.getOriginalTitle())
                .alias(dto.getAlias())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .releaseDate(dto.getReleaseDate())
                .status(dto.getStatus())
                .uploadTime(existing.getUploadTime())
                .updateTime(new Date())
                .isDeleted(existing.getIsDeleted())
                .build();
        gameMapper.updateById(game);

        gamePlatformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, dto.getId()));
        savePlatforms(dto.getId(), dto.getPlatforms());

        contentTagMapper.delete(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                .eq(ContentTag::getContentId, dto.getId()));
        saveTags(dto.getId(), dto.getTagIds());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (status == null || status < STATUS_MIN || status > STATUS_MAX) {
            throw new IllegalArgumentException("状态值不合法");
        }
        Game game = new Game();
        game.setId(id);
        game.setStatus(status);
        game.setUpdateTime(new Date());
        gameMapper.updateById(game);

        Content content = new Content();
        content.setId(id);
        content.setStatus(status);
        contentMapper.updateById(content);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLogic(Long id) {
        Game game = gameMapper.selectById(id);
        if (game == null) {
            return;
        }
        Game update = new Game();
        update.setId(id);
        update.setIsDeleted(Boolean.TRUE);
        update.setStatus(STATUS_MAX);
        update.setUpdateTime(new Date());
        gameMapper.updateById(update);

        gamePlatformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, id));
        contentTagMapper.delete(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentType, ContentType.GAME.getCode())
                .eq(ContentTag::getContentId, id));
    }

    private void validateSaveDto(GameAdminSaveDTO dto) {
        if (!StringUtils.hasText(dto.getTitle())) {
            throw new IllegalArgumentException("标题不能为空");
        }
        if (!StringUtils.hasText(dto.getDeveloper())) {
            throw new IllegalArgumentException("开发商不能为空");
        }
        if (CollectionUtils.isEmpty(dto.getPlatforms())) {
            throw new IllegalArgumentException("至少绑定一个平台");
        }
    }

    private void savePlatforms(Long gameId, List<PlatformBindVO> platforms) {
        if (CollectionUtils.isEmpty(platforms)) {
            return;
        }
        Set<String> codes = platforms.stream()
                .map(PlatformBindVO::getPlatformCode)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        if (codes.isEmpty()) {
            throw new IllegalArgumentException("平台编码不能为空");
        }
        Map<String, GamePlatform> platformByCode = gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>()
                        .in(GamePlatform::getCode, codes))
                .stream()
                .collect(Collectors.toMap(GamePlatform::getCode, Function.identity()));
        List<GamePlatformMap> entities = platforms.stream().map(p -> {
                    GamePlatform platform = platformByCode.get(p.getPlatformCode());
                    if (platform == null) {
                        throw new IllegalArgumentException("无效的平台编码: " + p.getPlatformCode());
                    }
                    return GamePlatformMap.builder()
                            .gameId(gameId)
                            .platformId(platform.getId())
                            .note(p.getEdition())
                            .build();
                })
                .collect(Collectors.toList());
        entities.forEach(gamePlatformMapMapper::insert);
    }

    private void saveTags(Long gameId, List<Long> tagIds) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        List<ContentTag> entities = new ArrayList<>();
        for (Long tagId : tagIds) {
            ContentTag ct = new ContentTag();
            ct.setContentId(gameId);
            ct.setTagId(tagId);
            ct.setContentType(ContentType.GAME.getCode());
            entities.add(ct);
        }
        entities.forEach(contentTagMapper::insert);
    }
}
