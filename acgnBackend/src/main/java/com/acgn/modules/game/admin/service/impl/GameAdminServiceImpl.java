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
    private final ContentTagMapper contentTagMapper;
    private final TagMapper tagMapper;

    @Override
    public PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO) {
        int pageNo = queryDTO.getPageNo() == null ? 1 : queryDTO.getPageNo();
        int pageSize = queryDTO.getPageSize() == null ? 20 : queryDTO.getPageSize();

        LambdaQueryWrapper<Game> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(Game::getStatus, 3).eq(Game::getIsDeleted, Boolean.FALSE);

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword().trim();
            wrapper.and(w -> w.like(Game::getTitle, keyword)
                    .or().like(Game::getOriginalTitle, keyword)
                    .or().like(Game::getAlias, keyword));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Game::getStatus, queryDTO.getStatus());
        }
        if (queryDTO.getReleaseStart() != null) {
            wrapper.ge(Game::getReleaseDate, queryDTO.getReleaseStart());
        }
        if (queryDTO.getReleaseEnd() != null) {
            wrapper.le(Game::getReleaseDate, queryDTO.getReleaseEnd());
        }

        Set<Long> filteredIds = null;
        if (StringUtils.hasText(queryDTO.getPlatformCode())) {
            List<Long> gameIds = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                            .eq(GamePlatformMap::getPlatformCode, queryDTO.getPlatformCode()))
                    .stream()
                    .map(GamePlatformMap::getGameId)
                    .collect(Collectors.toList());
            filteredIds = new HashSet<>(gameIds);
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
            wrapper.in(Game::getId, filteredIds);
        }
        wrapper.orderByDesc(Game::getUpdateTime);

        Page<Game> page = new Page<>(pageNo, pageSize);
        Page<Game> result = gameMapper.selectPage(page, wrapper);

        if (result.getTotal() == 0 || CollectionUtils.isEmpty(result.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<Long> gameIds = result.getRecords().stream()
                .map(Game::getId)
                .collect(Collectors.toList());

        Map<Long, List<String>> platformNamesMap = loadPlatformNames(gameIds);
        Map<Long, List<String>> tagNamesMap = loadTagNames(gameIds);

        List<GameAdminListVO> items = result.getRecords().stream()
                .map(game -> {
                    GameAdminListVO vo = new GameAdminListVO();
                    vo.setId(game.getId());
                    vo.setTitle(game.getTitle());
                    vo.setOriginalTitle(game.getOriginalTitle());
                    vo.setCoverImageUrl(game.getCoverImageUrl());
                    vo.setDeveloper(game.getDeveloper());
                    vo.setPublisher(game.getPublisher());
                    vo.setReleaseDate(game.getReleaseDate());
                    vo.setStatus(game.getStatus());
                    vo.setPlatformNames(platformNamesMap.getOrDefault(game.getId(), Collections.emptyList()));
                    vo.setTagNames(tagNamesMap.getOrDefault(game.getId(), Collections.emptyList()));
                    vo.setUpdateTime(game.getUpdateTime());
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
        Game game = gameMapper.selectById(id);
        if (game == null || Boolean.TRUE.equals(game.getIsDeleted())) {
            return null;
        }

        List<GamePlatformMap> mappings = gamePlatformMapMapper.selectList(
                new LambdaQueryWrapper<GamePlatformMap>().eq(GamePlatformMap::getGameId, id));
        final Map<String, String> platformNames = fetchPlatformNameMap(mappings);
        List<PlatformBindVO> platformVos = mappings.stream().map(map -> {
            PlatformBindVO vo = new PlatformBindVO();
            vo.setPlatformCode(map.getPlatformCode());
            vo.setPlatformName(platformNames.getOrDefault(map.getPlatformCode(), map.getPlatformCode()));
            vo.setReleaseDate(map.getReleaseDate());
            vo.setEdition(map.getEdition());
            vo.setStoreUrl(map.getStoreUrl());
            return vo;
        }).collect(Collectors.toList());

        List<Long> tagIds = contentTagMapper.selectList(new LambdaQueryWrapper<ContentTag>()
                        .eq(ContentTag::getContentId, id)
                        .eq(ContentTag::getContentType, ContentType.GAME.getCode()))
                .stream()
                .map(ContentTag::getTagId)
                .collect(Collectors.toList());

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
                .status(status)
                .createTime(now)
                .updateTime(now)
                .isDeleted(Boolean.FALSE)
                .build();
        gameMapper.insert(game);

        savePlatformMappings(game.getId(), dto.getPlatforms());
        saveTags(game.getId(), dto.getTagIds());
        return game.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGame(GameAdminSaveDTO dto) {
        Assert.notNull(dto.getId(), "游戏ID不能为空");
        validate(dto);
        Game existing = gameMapper.selectById(dto.getId());
        Assert.notNull(existing, "游戏不存在");
        Assert.isTrue(!Boolean.TRUE.equals(existing.getIsDeleted()), "游戏已被删除");
        Integer status = dto.getStatus() == null ? existing.getStatus() : dto.getStatus();
        Assert.isTrue(ALLOWED_STATUS.contains(status), "非法的状态值");

        existing.setTitle(dto.getTitle());
        existing.setOriginalTitle(dto.getOriginalTitle());
        existing.setAlias(dto.getAlias());
        existing.setCoverImageUrl(dto.getCoverImageUrl());
        existing.setCoverBannerUrl(dto.getCoverBannerUrl());
        existing.setDescrBrief(dto.getDescrBrief());
        existing.setDescription(dto.getDescription());
        existing.setDeveloper(dto.getDeveloper());
        existing.setPublisher(dto.getPublisher());
        existing.setReleaseDate(dto.getReleaseDate());
        existing.setRegion(dto.getRegion());
        existing.setGenres(dto.getGenres());
        existing.setLanguageSupport(dto.getLanguageSupport());
        existing.setPlayerMin(dto.getPlayerMin());
        existing.setPlayerMax(dto.getPlayerMax());
        existing.setCoOpSupport(dto.getCoOpSupport());
        existing.setStatus(status);
        existing.setUpdateTime(new Date());
        gameMapper.updateById(existing);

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
        Game game = gameMapper.selectById(id);
        Assert.notNull(game, "游戏不存在");
        Assert.isTrue(!Boolean.TRUE.equals(game.getIsDeleted()), "游戏已被删除");
        game.setStatus(status);
        game.setUpdateTime(new Date());
        gameMapper.updateById(game);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLogic(Long id) {
        Assert.notNull(id, "游戏ID不能为空");
        Game game = gameMapper.selectById(id);
        if (game == null) {
            return;
        }
        if (Boolean.TRUE.equals(game.getIsDeleted())) {
            return;
        }
        game.setIsDeleted(Boolean.TRUE);
        game.setStatus(3);
        game.setUpdateTime(new Date());
        gameMapper.updateById(game);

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
            GamePlatformMap mapping = GamePlatformMap.builder()
                    .gameId(gameId)
                    .platformCode(platform.getPlatformCode())
                    .releaseDate(platform.getReleaseDate())
                    .edition(platform.getEdition())
                    .storeUrl(platform.getStoreUrl())
                    .build();
            gamePlatformMapMapper.insert(mapping);
        }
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
        Map<String, String> platformNames = fetchPlatformNameMap(mappings);
        Map<Long, List<String>> result = new HashMap<>();
        for (GamePlatformMap map : mappings) {
            String name = platformNames.getOrDefault(map.getPlatformCode(), map.getPlatformCode());
            result.computeIfAbsent(map.getGameId(), k -> new ArrayList<>()).add(name);
        }
        return result;
    }

    private Map<String, String> fetchPlatformNameMap(List<GamePlatformMap> mappings) {
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }
        Set<String> codes = mappings.stream()
                .map(GamePlatformMap::getPlatformCode)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(codes)) {
            return Collections.emptyMap();
        }
        return gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>().in(GamePlatform::getCode, codes)).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(GamePlatform::getCode, GamePlatform::getName, (a, b) -> a));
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
