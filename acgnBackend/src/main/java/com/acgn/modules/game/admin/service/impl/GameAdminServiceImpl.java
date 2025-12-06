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

    @Override
    public PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO) {
        int pageNo = queryDTO.getPageNo() == null ? 1 : queryDTO.getPageNo();
        int pageSize = queryDTO.getPageSize() == null ? 20 : queryDTO.getPageSize();
        Page<Game> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<Game> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Game::getIsDeleted, Boolean.FALSE);

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword();
            wrapper.and(w -> w.like(Game::getTitle, keyword)
                    .or().like(Game::getOriginalTitle, keyword)
                    .or().like(Game::getAlias, keyword));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Game::getStatus, queryDTO.getStatus());
        }
        if (StringUtils.hasText(queryDTO.getPlatformCode())) {
            wrapper.inSql(Game::getId, "select game_id from game_platform_map where platform_code = '" + queryDTO.getPlatformCode() + "'");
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

        Map<Long, List<GamePlatformMap>> platformMapByGame = Collections.emptyMap();
        if (!CollectionUtils.isEmpty(gameIds)) {
            List<GamePlatformMap> platformMaps = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                    .in(GamePlatformMap::getGameId, gameIds));
            platformMapByGame = platformMaps.stream().collect(Collectors.groupingBy(GamePlatformMap::getGameId));
        }

        Set<String> platformCodes = platformMapByGame.values().stream()
                .flatMap(List::stream)
                .map(GamePlatformMap::getPlatformCode)
                .collect(Collectors.toSet());
        Map<String, GamePlatform> platformByCode = platformCodes.isEmpty()
                ? Collections.emptyMap()
                : gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>().in(GamePlatform::getCode, platformCodes))
                .stream().collect(Collectors.toMap(GamePlatform::getCode, Function.identity()));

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
            GameAdminListVO vo = new GameAdminListVO();
            vo.setId(game.getId());
            vo.setTitle(game.getTitle());
            vo.setOriginalTitle(game.getOriginalTitle());
            vo.setCoverImageUrl(game.getCoverImageUrl());
            vo.setDeveloper(game.getDeveloper());
            vo.setPublisher(game.getPublisher());
            vo.setReleaseDate(game.getReleaseDate());
            vo.setStatus(game.getStatus());
            vo.setUpdateTime(game.getUpdateTime());

            List<GamePlatformMap> maps = platformMapByGame.getOrDefault(game.getId(), Collections.emptyList());
            List<String> platformNames = maps.stream()
                    .map(GamePlatformMap::getPlatformCode)
                    .map(platformByCode::get)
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
        vo.setTitle(game.getTitle());
        vo.setOriginalTitle(game.getOriginalTitle());
        vo.setAlias(game.getAlias());
        vo.setCoverImageUrl(game.getCoverImageUrl());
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
        Set<String> platformCodes = platformMaps.stream().map(GamePlatformMap::getPlatformCode).collect(Collectors.toSet());
        Map<String, GamePlatform> platformByCode = platformCodes.isEmpty()
                ? Collections.emptyMap()
                : gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>().in(GamePlatform::getCode, platformCodes))
                .stream().collect(Collectors.toMap(GamePlatform::getCode, Function.identity()));

        List<PlatformBindVO> bindVOS = platformMaps.stream().map(map -> {
            PlatformBindVO bindVO = new PlatformBindVO();
            bindVO.setPlatformCode(map.getPlatformCode());
            GamePlatform platform = platformByCode.get(map.getPlatformCode());
            bindVO.setPlatformName(platform == null ? null : platform.getName());
            bindVO.setReleaseDate(map.getReleaseDate());
            bindVO.setEdition(map.getEdition());
            bindVO.setStoreUrl(map.getStoreUrl());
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
        Game game = Game.builder()
                .title(dto.getTitle())
                .originalTitle(dto.getOriginalTitle())
                .alias(dto.getAlias())
                .coverImageUrl(dto.getCoverImageUrl())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .description(dto.getDescription())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .releaseDate(dto.getReleaseDate())
                .region(dto.getRegion())
                .genres(dto.getGenres())
                .languageSupport(dto.getLanguageSupport())
                .playerMin(dto.getPlayerMin())
                .playerMax(dto.getPlayerMax())
                .coOpSupport(dto.getCoOpSupport())
                .status(dto.getStatus())
                .createTime(now)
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
        Game game = Game.builder()
                .id(dto.getId())
                .title(dto.getTitle())
                .originalTitle(dto.getOriginalTitle())
                .alias(dto.getAlias())
                .coverImageUrl(dto.getCoverImageUrl())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .description(dto.getDescription())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .releaseDate(dto.getReleaseDate())
                .region(dto.getRegion())
                .genres(dto.getGenres())
                .languageSupport(dto.getLanguageSupport())
                .playerMin(dto.getPlayerMin())
                .playerMax(dto.getPlayerMax())
                .coOpSupport(dto.getCoOpSupport())
                .status(dto.getStatus())
                .createTime(existing.getCreateTime())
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
        List<GamePlatformMap> entities = platforms.stream().map(p -> GamePlatformMap.builder()
                        .gameId(gameId)
                        .platformCode(p.getPlatformCode())
                        .releaseDate(p.getReleaseDate())
                        .edition(p.getEdition())
                        .storeUrl(p.getStoreUrl())
                        .build())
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
