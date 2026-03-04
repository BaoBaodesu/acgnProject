package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameInteractionStateDTO;
import com.acgn.dto.game.MyGameItemDTO;
import com.acgn.entity.Content;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Game;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.FavoriteFolderType;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.game.GameInteractionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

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
    private final ContentMapper contentMapper;
    private final ObjectMapper objectMapper;
    private final GamePlatformPersistenceSupport gamePlatformPersistenceSupport;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(long uid, long contentId) {
        ensureGameExists(contentId);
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
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleDislike(long uid, long contentId) {
        ensureGameExists(contentId);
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
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLibrary(long uid, long contentId) {
        ensureGameExists(contentId);
        boolean inLibrary = toggleUserAction(uid, contentId, UserActionType.FAVORITE);
        long favoriteId = calcFavoriteId(uid, FavoriteFolderType.GAME_LIBRARY);
        if (inLibrary) {
            if (addFavoriteItem(favoriteId, contentId)) {
                contentStatsMapper.increaseCollectCount(contentId, 1);
            }
        } else {
            if (removeFavoriteItem(favoriteId, contentId)) {
                contentStatsMapper.increaseCollectCount(contentId, -1);
            }
        }
        return inLibrary;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleWishlist(long uid, long contentId) {
        ensureGameExists(contentId);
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
                        UserActionType.SUBSCRIBE.getCode(),
                        UserActionType.PROGRESS.getCode()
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
            } else if (code == UserActionType.PROGRESS.getCode()) {
                dto.setUserStatus(extractStatus(action));
            }
        }
        if (!StringUtils.hasText(dto.getUserStatus())) {
            dto.setUserStatus("not_started");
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
        Map<Long, Game> gameMap = gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(contentIds)).stream()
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
                        UserActionType.SUBSCRIBE.getCode(),
                        UserActionType.PROGRESS.getCode()
                ))
        );
        Map<Long, String> statusMap = new HashMap<>();
        for (UserAction action : actions) {
            if (action == null || action.getAction() == null) {
                continue;
            }
            if (action.getAction() == UserActionType.FAVORITE.getCode()) {
                inLibraryMap.put(action.getContentId(), true);
            } else if (action.getAction() == UserActionType.SUBSCRIBE.getCode()) {
                inWishlistMap.put(action.getContentId(), true);
            } else if (action.getAction() == UserActionType.PROGRESS.getCode()) {
                statusMap.put(action.getContentId(), extractStatus(action));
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
        return gamePlatformPersistenceSupport.populatePlatformCodes(gameMapper.selectBatchIds(gameIds)).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Game::getId,
                        game -> GamePlatformCatalog.resolve(game.getPlatformCodeList()).stream()
                                .map(com.acgn.dto.game.GamePlatformVO::getName)
                                .collect(Collectors.toList()),
                        (a, b) -> a));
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

    private boolean addFavoriteItem(long favoriteId, long contentId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, gameType())
                .eq(FavoriteItem::getTargetId, contentId)
                .last("LIMIT 1"));
        if (existing != null) {
            if (Objects.equals(existing.getIsRemoved(), 1)) {
                existing.setIsRemoved(0);
                existing.setCreatedAt(LocalDateTime.now());
                favoriteItemMapper.updateById(existing);
                return true;
            }
            return false;
        }
        FavoriteItem item = new FavoriteItem();
        item.setFavoriteId(favoriteId);
        item.setTargetType(gameType());
        item.setTargetId(contentId);
        item.setCreatedAt(LocalDateTime.now());
        item.setIsRemoved(0);
        favoriteItemMapper.insert(item);
        return true;
    }

    private boolean removeFavoriteItem(long favoriteId, long contentId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, gameType())
                .eq(FavoriteItem::getTargetId, contentId)
                .last("LIMIT 1"));
        if (existing == null || Objects.equals(existing.getIsRemoved(), 1)) {
            return false;
        }
        existing.setIsRemoved(1);
        favoriteItemMapper.updateById(existing);
        return true;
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

    private void ensureGameExists(long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null
                || !Objects.equals(content.getContentType(), gameType())
                || Objects.equals(content.getIsDeleted(), 1)) {
            throw new IllegalArgumentException("游戏不存在");
        }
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
}
