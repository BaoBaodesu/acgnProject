package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.common.UnauthorizedException;
import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.MyGameQuery;
import com.acgn.dto.PageResult;
import com.acgn.entity.Content;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Game;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.FavoriteFolderType;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.game.GameLibraryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GameLibraryServiceImpl implements GameLibraryService {

    private static final int GAME_TYPE = ContentType.GAME.getCode();

    private final FavoriteItemMapper favoriteItemMapper;
    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;
    private final GameMapper gameMapper;
    private final ObjectMapper objectMapper;
    private final GamePlatformPersistenceSupport gamePlatformPersistenceSupport;

    @Override
    public PageResult<MyGameItemVO> pageMyGames(Long userId, MyGameQuery query) {
        long uid = requireUserId(userId);
        MyGameQuery safeQuery = query == null ? new MyGameQuery() : query;
        int page = safePage(safeQuery.getPage());
        int pageSize = safePageSize(safeQuery.getPageSize());

        List<FavoriteItem> favoriteItems = favoriteItemMapper.selectList(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY))
                .eq(FavoriteItem::getTargetType, GAME_TYPE)
                .and(wrapper -> wrapper.isNull(FavoriteItem::getIsRemoved).or().eq(FavoriteItem::getIsRemoved, 0))
                .orderByDesc(FavoriteItem::getCreatedAt));
        if (CollectionUtils.isEmpty(favoriteItems)) {
            return PageResult.empty(page, pageSize);
        }

        List<Long> contentIds = favoriteItems.stream()
                .map(FavoriteItem::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Content> contentMap = contentMapper.selectBatchIds(contentIds).stream()
                .filter(Objects::nonNull)
                .filter(content -> Objects.equals(content.getContentType(), GAME_TYPE))
                .filter(content -> !Objects.equals(content.getIsDeleted(), 1))
                .collect(Collectors.toMap(Content::getId, content -> content, (a, b) -> a));
        Map<Long, Game> gameMap = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(contentIds)).stream()
                .filter(Objects::nonNull)
                .filter(game -> !Objects.equals(game.getIsDeleted(), 1))
                .collect(Collectors.toMap(Game::getId, game -> game, (a, b) -> a));
        Map<Long, UserAction> statusMap = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                        .eq(UserAction::getUid, uid)
                        .eq(UserAction::getContentType, GAME_TYPE)
                        .eq(UserAction::getAction, UserActionType.PROGRESS.getCode())
                        .in(UserAction::getContentId, contentIds))
                .stream()
                .collect(Collectors.toMap(UserAction::getContentId, action -> action, (a, b) ->
                        a.getCreatedAt() != null && b.getCreatedAt() != null && a.getCreatedAt().isAfter(b.getCreatedAt()) ? a : b));

        List<MyGameItemVO> filteredItems = favoriteItems.stream()
                .map(item -> toLibraryItem(item, contentMap.get(item.getTargetId()), gameMap.get(item.getTargetId()), statusMap.get(item.getTargetId())))
                .filter(Objects::nonNull)
                .filter(item -> matchesQuery(item, safeQuery))
                .collect(Collectors.toList());

        int fromIndex = Math.min((page - 1) * pageSize, filteredItems.size());
        int toIndex = Math.min(fromIndex + pageSize, filteredItems.size());
        List<MyGameItemVO> items = filteredItems.subList(fromIndex, toIndex);

        return new PageResult<MyGameItemVO>()
                .setTotal((long) filteredItems.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGameStatus(Long userId, Long gameId, String status) {
        long uid = requireUserId(userId);
        requireGameId(gameId);
        String normalizedStatus = normalizeStatus(status);
        ensureGameExists(gameId);

        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, gameId, GAME_TYPE, UserActionType.PROGRESS.getCode());
        String extra = buildStatusExtra(normalizedStatus);
        if (existing == null) {
            UserAction progress = new UserAction();
            progress.setUid(uid);
            progress.setContentId(gameId);
            progress.setContentType(GAME_TYPE);
            progress.setAction(UserActionType.PROGRESS.getCode());
            progress.setCreatedAt(LocalDateTime.now());
            progress.setExtra(extra);
            userActionMapper.insert(progress);
            return;
        }
        existing.setExtra(extra);
        existing.setCreatedAt(LocalDateTime.now());
        userActionMapper.updateById(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleFavorite(Long userId, Long gameId, boolean favorite) {
        long uid = requireUserId(userId);
        requireGameId(gameId);
        ensureGameExists(gameId);
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY);
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, GAME_TYPE)
                .eq(FavoriteItem::getTargetId, gameId)
                .last("LIMIT 1"));
        if (favorite) {
            if (existing == null) {
                FavoriteItem item = new FavoriteItem();
                item.setFavoriteId(favoriteId);
                item.setTargetType(GAME_TYPE);
                item.setTargetId(gameId);
                item.setCreatedAt(LocalDateTime.now());
                item.setIsRemoved(0);
                favoriteItemMapper.insert(item);
            } else if (Objects.equals(existing.getIsRemoved(), 1)) {
                existing.setIsRemoved(0);
                existing.setCreatedAt(LocalDateTime.now());
                favoriteItemMapper.updateById(existing);
            }
            upsertFavoriteAction(uid, gameId, true);
            return;
        }

        if (existing != null && !Objects.equals(existing.getIsRemoved(), 1)) {
            existing.setIsRemoved(1);
            favoriteItemMapper.updateById(existing);
        }
        userActionMapper.deleteOnce(uid, gameId, GAME_TYPE, UserActionType.FAVORITE.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeFromLibrary(Long userId, Long gameId) {
        toggleFavorite(userId, gameId, false);
    }

    @Override
    public List<com.acgn.dto.game.GamePlatformVO> listUserPlatforms(Long userId) {
        long uid = requireUserId(userId);
        List<FavoriteItem> favoriteItems = favoriteItemMapper.selectList(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY))
                .eq(FavoriteItem::getTargetType, GAME_TYPE)
                .and(wrapper -> wrapper.isNull(FavoriteItem::getIsRemoved).or().eq(FavoriteItem::getIsRemoved, 0)));
        if (CollectionUtils.isEmpty(favoriteItems)) {
            return java.util.Collections.emptyList();
        }
        List<Long> gameIds = favoriteItems.stream()
                .map(FavoriteItem::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Set<String> codes = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(gameIds)).stream()
                .filter(Objects::nonNull)
                .flatMap(game -> game.getPlatformCodeList().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return GamePlatformCatalog.resolve(new java.util.ArrayList<>(codes));
    }

    private MyGameItemVO toLibraryItem(FavoriteItem favoriteItem, Content content, Game game, UserAction statusAction) {
        if (content == null || game == null) {
            return null;
        }
        MyGameItemVO item = new MyGameItemVO();
        item.setId(content.getId());
        item.setTitle(content.getTitle());
        item.setCoverUrl(content.getCoverUrl());
        item.setReleaseDate(game.getReleaseDate());
        item.setAddedDate(favoriteItem == null ? null : favoriteItem.getCreatedAt());
        item.setLastPlayed(statusAction == null ? null : statusAction.getCreatedAt());
        item.setUserStatus(extractStatus(statusAction));
        item.setIsFavorited(Boolean.TRUE);
        item.setPlatforms(GamePlatformCatalog.resolve(game.getPlatformCodeList()));
        return item;
    }

    private boolean matchesQuery(MyGameItemVO item, MyGameQuery query) {
        if (item == null) {
            return false;
        }
        String status = StringUtils.hasText(query.getStatus()) ? query.getStatus().trim() : null;
        if (StringUtils.hasText(status)
                && !"all".equalsIgnoreCase(status)
                && !Objects.equals(status, item.getUserStatus())) {
            return false;
        }
        if (StringUtils.hasText(query.getKeyword()) && (item.getTitle() == null || !item.getTitle().contains(query.getKeyword().trim()))) {
            return false;
        }
        if (StringUtils.hasText(query.getPlatform())
                && !"all".equalsIgnoreCase(query.getPlatform())
                && item.getPlatforms().stream().noneMatch(platform -> query.getPlatform().equalsIgnoreCase(platform.getCode()))) {
            return false;
        }
        return true;
    }

    private String extractStatus(UserAction action) {
        if (action == null || !StringUtils.hasText(action.getExtra())) {
            return "not_started";
        }
        try {
            JsonNode node = objectMapper.readTree(action.getExtra());
            String status = node.path("gameStatus").asText();
            return StringUtils.hasText(status) ? status : "not_started";
        } catch (Exception ex) {
            return "not_started";
        }
    }

    private String buildStatusExtra(String status) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("gameStatus", status);
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("序列化游戏状态失败", ex);
        }
    }

    private void upsertFavoriteAction(long uid, long gameId, boolean active) {
        if (!active) {
            userActionMapper.deleteOnce(uid, gameId, GAME_TYPE, UserActionType.FAVORITE.getCode());
            return;
        }
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, gameId, GAME_TYPE, UserActionType.FAVORITE.getCode());
        if (existing != null) {
            return;
        }
        UserAction action = new UserAction();
        action.setUid(uid);
        action.setContentId(gameId);
        action.setContentType(GAME_TYPE);
        action.setAction(UserActionType.FAVORITE.getCode());
        action.setCreatedAt(LocalDateTime.now());
        userActionMapper.insert(action);
    }

    private void ensureGameExists(Long gameId) {
        Content content = contentMapper.selectById(gameId);
        if (content == null
                || !Objects.equals(content.getContentType(), GAME_TYPE)
                || Objects.equals(content.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("游戏不存在");
        }
    }

    private long requireUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new UnauthorizedException();
        }
        return userId;
    }

    private void requireGameId(Long gameId) {
        if (gameId == null || gameId <= 0) {
            throw new IllegalArgumentException("缺少游戏ID");
        }
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            throw new IllegalArgumentException("缺少游戏状态");
        }
        String normalized = status.trim().toLowerCase();
        if (!java.util.Arrays.asList("not_started", "playing", "beaten", "dropped", "backlog", "completed", "not-started").contains(normalized)) {
            throw new IllegalArgumentException("不支持的游戏状态");
        }
        if ("not-started".equals(normalized)) {
            return "not_started";
        }
        if ("completed".equals(normalized)) {
            return "beaten";
        }
        return normalized;
    }

    private int safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int safePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }

    private long calcFavoriteId(long uid, FavoriteFolderType folderType) {
        return uid * 100L + folderType.getCode();
    }
}
