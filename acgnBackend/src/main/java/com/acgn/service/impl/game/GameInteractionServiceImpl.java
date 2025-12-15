package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameInteractionStateDTO;
import com.acgn.dto.game.MyGameItemDTO;
import com.acgn.entity.Content;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Game;
import com.acgn.entity.GamePlatform;
import com.acgn.entity.GamePlatformMap;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.FavoriteFolderType;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.GamePlatformMapMapper;
import com.acgn.mapper.GamePlatformMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.game.GameInteractionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GameInteractionServiceImpl implements GameInteractionService {

    private final UserActionMapper userActionMapper;
    private final FavoriteItemMapper favoriteItemMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final GameMapper gameMapper;
    private final GamePlatformMapMapper gamePlatformMapMapper;
    private final GamePlatformMapper gamePlatformMapper;
    private final ContentMapper contentMapper;

    @Override
    public boolean toggleLike(long uid, long contentId) {
        boolean liked = toggleUserAction(uid, contentId, UserActionType.LIKE);
        if (liked) {
            removeAction(uid, contentId, UserActionType.DISLIKE);
            contentStatsMapper.increaseLikeCount(contentId, 1);
        } else {
            contentStatsMapper.increaseLikeCount(contentId, -1);
        }
        return liked;
    }

    @Override
    public boolean toggleDislike(long uid, long contentId) {
        boolean disliked = toggleUserAction(uid, contentId, UserActionType.DISLIKE);
        if (disliked) {
            UserAction likeRecord = userActionMapper.selectOneByUidAndContent(
                    uid, contentId, gameType(), UserActionType.LIKE.getCode());
            if (likeRecord != null) {
                userActionMapper.deleteById(likeRecord.getId());
                contentStatsMapper.increaseLikeCount(contentId, -1);
            }
        }
        return disliked;
    }

    @Override
    public boolean toggleLibrary(long uid, long contentId) {
        boolean inLibrary = toggleUserAction(uid, contentId, UserActionType.FAVORITE);
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY);
        if (inLibrary) {
            addFavoriteItem(favoriteId, contentId);
            contentStatsMapper.increaseCollectCount(contentId, 1);
        } else {
            removeFavoriteItem(favoriteId, contentId);
            contentStatsMapper.increaseCollectCount(contentId, -1);
        }
        return inLibrary;
    }

    @Override
    public boolean toggleWishlist(long uid, long contentId) {
        boolean inWishlist = toggleUserAction(uid, contentId, UserActionType.SUBSCRIBE);
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_WISHLIST);
        if (inWishlist) {
            addFavoriteItem(favoriteId, contentId);
        } else {
            removeFavoriteItem(favoriteId, contentId);
        }
        return inWishlist;
    }

    @Override
    public GameInteractionStateDTO getInteractionState(long uid, long contentId) {
        List<UserAction> actions = userActionMapper.listByUidAndActions(
                uid,
                contentId,
                gameType(),
                Arrays.asList(
                        UserActionType.LIKE.getCode(),
                        UserActionType.DISLIKE.getCode(),
                        UserActionType.FAVORITE.getCode(),
                        UserActionType.SUBSCRIBE.getCode()
                )
        );

        GameInteractionStateDTO dto = new GameInteractionStateDTO();
        for (UserAction action : actions) {
            if (action == null || action.getAction() == null) {
                continue;
            }
            int code = action.getAction();
            if (code == UserActionType.LIKE.getCode()) {
                dto.setLiked(true);
            } else if (code == UserActionType.DISLIKE.getCode()) {
                dto.setDisliked(true);
            } else if (code == UserActionType.FAVORITE.getCode()) {
                dto.setInLibrary(true);
            } else if (code == UserActionType.SUBSCRIBE.getCode()) {
                dto.setInWishlist(true);
            }
        }
        return dto;
    }

    @Override
    public PageResult<MyGameItemDTO> pageMyLibrary(long uid, int pageNo, int pageSize) {
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY);
        Page<FavoriteItem> page = favoriteItemMapper.selectPageByFavoriteId(
                new Page<>(pageNo, pageSize), favoriteId, gameType());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }
        return buildGamePageResult(uid, page, true);
    }

    @Override
    public PageResult<MyGameItemDTO> pageMyWishlist(long uid, int pageNo, int pageSize) {
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_WISHLIST);
        Page<FavoriteItem> page = favoriteItemMapper.selectPageByFavoriteId(
                new Page<>(pageNo, pageSize), favoriteId, gameType());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }
        return buildGamePageResult(uid, page, false);
    }

    private PageResult<MyGameItemDTO> buildGamePageResult(long uid, Page<FavoriteItem> page, boolean inLibraryPage) {
        List<Long> contentIds = page.getRecords().stream()
                .map(FavoriteItem::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(contentIds)) {
            return PageResult.empty((int) page.getCurrent(), (int) page.getSize());
        }

        Map<Long, Content> contentMap = contentMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Content::getId, c -> c, (a, b) -> a));
        Map<Long, Game> gameMap = gameMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Game::getId, g -> g, (a, b) -> a));

        Map<Long, List<String>> platformNames = loadPlatformNames(contentIds);
        Map<Long, Boolean> inLibraryMap = new HashMap<>();
        Map<Long, Boolean> inWishlistMap = new HashMap<>();

        List<UserAction> actions = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUid, uid)
                .eq(UserAction::getContentType, gameType())
                .in(UserAction::getContentId, contentIds)
                .in(UserAction::getAction, Arrays.asList(
                        UserActionType.FAVORITE.getCode(),
                        UserActionType.SUBSCRIBE.getCode()
                ))
        );
        for (UserAction action : actions) {
            if (action == null || action.getAction() == null) {
                continue;
            }
            if (action.getAction() == UserActionType.FAVORITE.getCode()) {
                inLibraryMap.put(action.getContentId(), true);
            } else if (action.getAction() == UserActionType.SUBSCRIBE.getCode()) {
                inWishlistMap.put(action.getContentId(), true);
            }
        }

        List<MyGameItemDTO> items = contentIds.stream().map(id -> {
            Content content = contentMap.get(id);
            Game game = gameMap.get(id);
            MyGameItemDTO dto = new MyGameItemDTO();
            dto.setContentId(id);
            dto.setGameId(id);
            dto.setTitle(content != null ? content.getTitle() : null);
            dto.setCoverUrl(content != null ? content.getCoverUrl() : null);
            if (game != null) {
                dto.setReleaseDate(toDate(game.getReleaseDate()));
            }
            dto.setPlatformText(String.join(" / ", platformNames.getOrDefault(id, Collections.emptyList())));
            dto.setInLibrary(inLibraryPage || inLibraryMap.getOrDefault(id, false));
            dto.setInWishlist(inWishlistMap.getOrDefault(id, false));
            return dto;
        }).collect(Collectors.toList());

        return new PageResult<MyGameItemDTO>()
                .setTotal(page.getTotal())
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setItems(items);
    }

    private Map<Long, List<String>> loadPlatformNames(List<Long> gameIds) {
        if (CollectionUtils.isEmpty(gameIds)) {
            return Collections.emptyMap();
        }
        List<GamePlatformMap> mappings = gamePlatformMapMapper.selectList(new LambdaQueryWrapper<GamePlatformMap>()
                .in(GamePlatformMap::getGameId, gameIds)
        );
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }

        List<Long> platformIds = mappings.stream()
                .map(GamePlatformMap::getPlatformId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> platformNameMap = CollectionUtils.isEmpty(platformIds)
                ? Collections.emptyMap()
                : gamePlatformMapper.selectBatchIds(platformIds).stream()
                .collect(Collectors.toMap(GamePlatform::getId, GamePlatform::getName, (a, b) -> a));

        Map<Long, List<String>> result = new HashMap<>();
        for (GamePlatformMap map : mappings) {
            if (map.getGameId() == null) {
                continue;
            }
            String name = platformNameMap.get(map.getPlatformId());
            if (name == null) {
                continue;
            }
            result.computeIfAbsent(map.getGameId(), k -> new ArrayList<>()).add(name);
        }
        return result;
    }

    private boolean toggleUserAction(long uid, long contentId, UserActionType actionType) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(
                uid, contentId, gameType(), actionType.getCode());
        if (existing == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(gameType());
            record.setAction(actionType.getCode());
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            return true;
        }
        userActionMapper.deleteById(existing.getId());
        return false;
    }

    private void removeAction(long uid, long contentId, UserActionType actionType) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(
                uid, contentId, gameType(), actionType.getCode());
        if (existing != null) {
            userActionMapper.deleteById(existing.getId());
        }
    }

    private void addFavoriteItem(long favoriteId, long contentId) {
        FavoriteItem item = new FavoriteItem();
        item.setFavoriteId(favoriteId);
        item.setTargetType(gameType());
        item.setTargetId(contentId);
        item.setCreatedAt(LocalDateTime.now());
        item.setIsRemoved(0);
        favoriteItemMapper.insert(item);
    }

    private void removeFavoriteItem(long favoriteId, long contentId) {
        favoriteItemMapper.delete(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, gameType())
                .eq(FavoriteItem::getTargetId, contentId)
        );
    }

    private int gameType() {
        return ContentType.GAME.getCode();
    }

    private long calcFavoriteId(long uid, FavoriteFolderType folderType) {
        return uid * 100L + folderType.getCode();
    }

    private Date toDate(LocalDate localDate) {
        if (localDate == null) {
            return null;
        }
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
