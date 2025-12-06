package com.acgn.modules.game.admin.service;

import com.acgn.common.ContentType;
import com.acgn.dto.game.PageResult;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
import com.acgn.modules.game.admin.dto.GameAdminQueryDTO;
import com.acgn.modules.game.admin.dto.GameAdminSaveDTO;
import com.acgn.modules.game.admin.entity.Game;
import com.acgn.modules.game.admin.entity.GamePlatform;
import com.acgn.modules.game.admin.entity.GamePlatformMap;
import com.acgn.modules.game.admin.mapper.GameMapper;
import com.acgn.modules.game.admin.mapper.GamePlatformMapMapper;
import com.acgn.modules.game.admin.mapper.GamePlatformMapper;
import com.acgn.modules.game.admin.vo.GameAdminDetailVO;
import com.acgn.modules.game.admin.vo.GameAdminListVO;
import com.acgn.modules.game.admin.vo.PlatformBindVO;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GameAdminServiceImpl implements GameAdminService {

    private final GameMapper gameMapper;
    private final GamePlatformMapper platformMapper;
    private final GamePlatformMapMapper platformMapMapper;
    private final TagService tagService;
    private final ContentTagService contentTagService;

    @Override
    public PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO) {
        if (queryDTO == null) {
            queryDTO = new GameAdminQueryDTO();
        }
        int pageNo = queryDTO.getPageNo() == null ? 1 : queryDTO.getPageNo();
        int pageSize = queryDTO.getPageSize() == null ? 20 : queryDTO.getPageSize();

        Page<Game> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<Game> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(Game::getIsDeleted, Boolean.TRUE);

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
        if (StringUtils.hasText(queryDTO.getPlatformCode())) {
            List<Long> platformGameIds = platformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                            .eq(GamePlatformMap::getPlatformCode, queryDTO.getPlatformCode()))
                    .stream()
                    .map(GamePlatformMap::getGameId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(platformGameIds)) {
                return PageResult.empty(pageNo, pageSize);
            }
            wrapper.in(Game::getId, platformGameIds);
        }
        if (queryDTO.getTagId() != null) {
            wrapper.apply("exists (select 1 from content_tag ct where ct.content_id = id and ct.content_type = {0} and ct.tag_id = {1})",
                    ContentType.GAME.getCode(), queryDTO.getTagId());
        }
        wrapper.orderByDesc(Game::getUpdateTime);

        Page<Game> resultPage = gameMapper.selectPage(page, wrapper);
        List<Game> records = resultPage.getRecords();
        if (CollectionUtils.isEmpty(records)) {
            return PageResult.empty(pageNo, pageSize);
        }
        List<Long> gameIds = records.stream().map(Game::getId).filter(Objects::nonNull).collect(Collectors.toList());

        Map<Long, List<String>> platformNamesMap = queryPlatformNames(gameIds);
        Map<Long, List<String>> tagNamesMap = queryTagNames(gameIds);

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
            vo.setPlatformNames(platformNamesMap.getOrDefault(game.getId(), Collections.emptyList()));
            vo.setTagNames(tagNamesMap.getOrDefault(game.getId(), Collections.emptyList()));
            vo.setUpdateTime(game.getUpdateTime());
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<GameAdminListVO>()
                .setTotal(resultPage.getTotal())
                .setPage((int) resultPage.getCurrent())
                .setPageSize((int) resultPage.getSize())
                .setItems(items);
    }

    @Override
    public GameAdminDetailVO getDetail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        Game game = gameMapper.selectById(id);
        if (game == null || Boolean.TRUE.equals(game.getIsDeleted())) {
            throw new IllegalArgumentException("游戏不存在");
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

        List<GamePlatformMap> platformMaps = platformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .eq(GamePlatformMap::getGameId, id));
        Set<String> platformCodes = platformMaps.stream()
                .map(GamePlatformMap::getPlatformCode)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        Map<String, String> platformNameMap = platformCodes.isEmpty() ? Collections.emptyMap() : platformMapper.selectList(
                        new LambdaQueryWrapper<GamePlatform>()
                                .in(GamePlatform::getCode, platformCodes))
                .stream()
                .collect(Collectors.toMap(GamePlatform::getCode, GamePlatform::getName, (a, b) -> a));
        List<PlatformBindVO> platformVOs = platformMaps.stream().map(map -> {
            PlatformBindVO platformVO = new PlatformBindVO();
            platformVO.setPlatformCode(map.getPlatformCode());
            platformVO.setPlatformName(platformNameMap.get(map.getPlatformCode()));
            platformVO.setReleaseDate(map.getReleaseDate());
            platformVO.setEdition(map.getEdition());
            platformVO.setStoreUrl(map.getStoreUrl());
            return platformVO;
        }).collect(Collectors.toList());
        vo.setPlatforms(platformVOs);

        List<Long> tagIds = contentTagService.list(new LambdaQueryWrapper<ContentTag>()
                        .eq(ContentTag::getContentId, id)
                        .eq(ContentTag::getContentType, ContentType.GAME.getCode()))
                .stream()
                .map(ContentTag::getTagId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        vo.setTagIds(tagIds);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGame(GameAdminSaveDTO dto) {
        validateSaveDto(dto, false);
        Date now = new Date();
        Game game = Game.builder()
                .title(dto.getTitle())
                .originalTitle(dto.getOriginalTitle())
                .alias(dto.getAlias())
                .coverImageUrl(dto.getCoverImageUrl())
                .coverBannerUrl(dto.getCoverBannerUrl())
                .descrBrief(dto.getDescrBrief())
                .description(dto.getDescription())
                .releaseDate(dto.getReleaseDate())
                .region(dto.getRegion())
                .developer(dto.getDeveloper())
                .publisher(dto.getPublisher())
                .genres(dto.getGenres())
                .languageSupport(dto.getLanguageSupport())
                .playerMin(dto.getPlayerMin())
                .playerMax(dto.getPlayerMax())
                .coOpSupport(dto.getCoOpSupport())
                .status(dto.getStatus() == null ? 0 : dto.getStatus())
                .createTime(now)
                .updateTime(now)
                .isDeleted(Boolean.FALSE)
                .build();
        gameMapper.insert(game);
        Long gameId = game.getId();
        savePlatforms(gameId, dto.getPlatforms());
        replaceTags(gameId, dto.getTagIds());
        return gameId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGame(GameAdminSaveDTO dto) {
        validateSaveDto(dto, true);
        Game existing = gameMapper.selectById(dto.getId());
        if (existing == null || Boolean.TRUE.equals(existing.getIsDeleted())) {
            throw new IllegalArgumentException("游戏不存在");
        }
        existing.setTitle(dto.getTitle());
        existing.setOriginalTitle(dto.getOriginalTitle());
        existing.setAlias(dto.getAlias());
        existing.setCoverImageUrl(dto.getCoverImageUrl());
        existing.setCoverBannerUrl(dto.getCoverBannerUrl());
        existing.setDescrBrief(dto.getDescrBrief());
        existing.setDescription(dto.getDescription());
        existing.setReleaseDate(dto.getReleaseDate());
        existing.setRegion(dto.getRegion());
        existing.setDeveloper(dto.getDeveloper());
        existing.setPublisher(dto.getPublisher());
        existing.setGenres(dto.getGenres());
        existing.setLanguageSupport(dto.getLanguageSupport());
        existing.setPlayerMin(dto.getPlayerMin());
        existing.setPlayerMax(dto.getPlayerMax());
        existing.setCoOpSupport(dto.getCoOpSupport());
        existing.setStatus(dto.getStatus());
        existing.setUpdateTime(new Date());
        gameMapper.updateById(existing);

        platformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>()
                .eq(GamePlatformMap::getGameId, dto.getId()));
        savePlatforms(dto.getId(), dto.getPlatforms());

        replaceTags(dto.getId(), dto.getTagIds());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (id == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        if (status == null || !new HashSet<>(java.util.Arrays.asList(0, 1, 2, 3)).contains(status)) {
            throw new IllegalArgumentException("非法的状态值");
        }
        Game game = gameMapper.selectById(id);
        if (game == null || Boolean.TRUE.equals(game.getIsDeleted())) {
            throw new IllegalArgumentException("游戏不存在");
        }
        Game update = new Game();
        update.setId(id);
        update.setStatus(status);
        update.setUpdateTime(new Date());
        gameMapper.updateById(update);
    }

    @Override
    public void deleteLogic(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        Game game = gameMapper.selectById(id);
        if (game == null) {
            return;
        }
        Game update = new Game();
        update.setId(id);
        update.setIsDeleted(Boolean.TRUE);
        update.setStatus(3);
        update.setUpdateTime(new Date());
        gameMapper.updateById(update);

        platformMapMapper.delete(new LambdaQueryWrapper<GamePlatformMap>()
                .eq(GamePlatformMap::getGameId, id));
        contentTagService.remove(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, id)
                .eq(ContentTag::getContentType, ContentType.GAME.getCode()));
    }

    private void validateSaveDto(GameAdminSaveDTO dto, boolean isUpdate) {
        if (dto == null) {
            throw new IllegalArgumentException("参数不能为空");
        }
        if (isUpdate && dto.getId() == null) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
        if (!StringUtils.hasText(dto.getTitle())) {
            throw new IllegalArgumentException("游戏标题不能为空");
        }
        if (!StringUtils.hasText(dto.getDeveloper())) {
            throw new IllegalArgumentException("开发商不能为空");
        }
        if (CollectionUtils.isEmpty(dto.getPlatforms())) {
            throw new IllegalArgumentException("至少选择一个平台");
        }
    }

    private void savePlatforms(Long gameId, List<PlatformBindVO> platforms) {
        if (CollectionUtils.isEmpty(platforms)) {
            throw new IllegalArgumentException("至少选择一个平台");
        }
        for (PlatformBindVO platform : platforms) {
            if (!StringUtils.hasText(platform.getPlatformCode())) {
                throw new IllegalArgumentException("平台编码不能为空");
            }
            GamePlatformMap entity = GamePlatformMap.builder()
                    .gameId(gameId)
                    .platformCode(platform.getPlatformCode())
                    .releaseDate(platform.getReleaseDate())
                    .edition(platform.getEdition())
                    .storeUrl(platform.getStoreUrl())
                    .build();
            platformMapMapper.insert(entity);
        }
    }

    private Map<Long, List<String>> queryPlatformNames(List<Long> gameIds) {
        if (CollectionUtils.isEmpty(gameIds)) {
            return Collections.emptyMap();
        }
        List<GamePlatformMap> platformMaps = platformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .in(GamePlatformMap::getGameId, gameIds));
        if (platformMaps.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<String> codes = platformMaps.stream()
                .map(GamePlatformMap::getPlatformCode)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        Map<String, String> platformNameMap = codes.isEmpty() ? Collections.emptyMap() : platformMapper.selectList(
                        new LambdaQueryWrapper<GamePlatform>().in(GamePlatform::getCode, codes))
                .stream()
                .collect(Collectors.toMap(GamePlatform::getCode, GamePlatform::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        for (GamePlatformMap map : platformMaps) {
            String name = platformNameMap.get(map.getPlatformCode());
            if (!StringUtils.hasText(name)) {
                continue;
            }
            result.computeIfAbsent(map.getGameId(), k -> new ArrayList<>()).add(name);
        }
        return result;
    }

    private Map<Long, List<String>> queryTagNames(List<Long> gameIds) {
        if (CollectionUtils.isEmpty(gameIds)) {
            return Collections.emptyMap();
        }
        List<ContentTag> relations = contentTagService.list(new LambdaQueryWrapper<ContentTag>()
                .in(ContentTag::getContentId, gameIds)
                .eq(ContentTag::getContentType, ContentType.GAME.getCode()));
        if (relations.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> tagIds = relations.stream()
                .map(ContentTag::getTagId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (tagIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> tagNameMap = tagService.listByIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        Map<Long, List<String>> result = new HashMap<>();
        for (ContentTag relation : relations) {
            String tagName = tagNameMap.get(relation.getTagId());
            if (tagName != null) {
                result.computeIfAbsent(relation.getContentId(), k -> new ArrayList<>()).add(tagName);
            }
        }
        return result;
    }

    private void replaceTags(Long gameId, List<Long> tagIds) {
        contentTagService.remove(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, gameId)
                .eq(ContentTag::getContentType, ContentType.GAME.getCode()));
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        List<ContentTag> relations = tagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(tagId -> {
                    ContentTag relation = new ContentTag();
                    relation.setContentId(gameId);
                    relation.setTagId(tagId);
                    relation.setContentType(ContentType.GAME.getCode());
                    return relation;
                })
                .collect(Collectors.toList());
        if (!relations.isEmpty()) {
            contentTagService.saveBatch(relations);
        }
    }
}
