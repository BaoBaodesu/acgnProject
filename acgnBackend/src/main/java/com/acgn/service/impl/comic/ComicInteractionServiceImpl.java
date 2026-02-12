package com.acgn.service.impl.comic;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.comic.ComicInteractionStateDTO;
import com.acgn.dto.comic.MyFavoriteComicDTO;
import com.acgn.dto.comic.MyFollowComicDTO;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Content;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.FavoriteFolderType;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.ComicMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.comic.ComicInteractionService;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComicInteractionServiceImpl implements ComicInteractionService {

    private static final int COMIC_TYPE = ContentType.COMIC.getCode();
    private static final ZoneId DEFAULT_ZONE_ID = ZoneId.systemDefault();

    private final UserActionMapper userActionMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final ComicMapper comicMapper;
    private final ComicChapterMapper comicChapterMapper;
    private final ContentMapper contentMapper;
    private final FavoriteItemMapper favoriteItemMapper;
    private final ObjectMapper objectMapper;
    private final HistoryService historyService;

    @Override
    public boolean toggleLike(long uid, long contentId) {
        boolean liked = toggleAction(uid, contentId, COMIC_TYPE, UserActionType.LIKE);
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
        boolean disliked = toggleAction(uid, contentId, COMIC_TYPE, UserActionType.DISLIKE);
        if (disliked) {
            UserAction likeRecord = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, UserActionType.LIKE.getCode());
            if (likeRecord != null) {
                userActionMapper.deleteById(likeRecord.getId());
                contentStatsMapper.increaseLikeCount(contentId, -1);
            }
        }
        return disliked;
    }

    @Override
    public boolean toggleFavoriteSeries(long uid, long contentId) {
        boolean favorited = toggleAction(uid, contentId, COMIC_TYPE, UserActionType.FAVORITE);
        long favoriteId = buildFavoriteId(uid, FavoriteFolderType.COMIC);
        if (favorited) {
            contentStatsMapper.increaseCollectCount(contentId, 1);
            addFavoriteItem(favoriteId, contentId);
        } else {
            contentStatsMapper.increaseCollectCount(contentId, -1);
            removeFavoriteItem(favoriteId, contentId);
        }
        return favorited;
    }

    @Override
    public boolean toggleFollow(long uid, long contentId) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, UserActionType.SUBSCRIBE.getCode());
        if (existing == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(COMIC_TYPE);
            record.setAction(UserActionType.SUBSCRIBE.getCode());
            record.setValue(0L);
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            return true;
        }
        userActionMapper.deleteById(existing.getId());
        return false;
    }

    @Override
    public boolean toggleFavoriteChapter(long uid, long contentId, long chapterId, int chapterIndex) {
        validateComicContent(contentId);
        validateChapterBelongsToContent(chapterId, contentId, chapterIndex);

        List<UserAction> favorites = userActionMapper.listByUidAndContentActions(uid, contentId, COMIC_TYPE, Collections.singletonList(UserActionType.FAVORITE.getCode()));
        UserAction existing = favorites.stream().filter(action -> hasChapter(action, chapterId)).findFirst().orElse(null);
        if (existing != null) {
            userActionMapper.deleteById(existing.getId());
            contentStatsMapper.increaseCollectCount(contentId, -1);
            return false;
        }

        UserAction record = new UserAction();
        record.setUid(uid);
        record.setContentId(contentId);
        record.setContentType(COMIC_TYPE);
        record.setAction(UserActionType.FAVORITE.getCode());
        record.setExtra(buildChapterExtra(chapterId, chapterIndex));
        record.setCreatedAt(LocalDateTime.now());
        userActionMapper.insert(record);
        contentStatsMapper.increaseCollectCount(contentId, 1);
        return true;
    }

    @Override
    public void saveChapterProgress(long uid, long contentId, long chapterId, int chapterIndex) {
        if (historyService.isPaused(uid)) {
            return;
        }
        validateComicContent(contentId);
        validateChapterBelongsToContent(chapterId, contentId, chapterIndex);

        UserAction progress = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, UserActionType.PROGRESS.getCode());
        if (progress == null) {
            progress = new UserAction();
            progress.setUid(uid);
            progress.setContentId(contentId);
            progress.setContentType(COMIC_TYPE);
            progress.setAction(UserActionType.PROGRESS.getCode());
        }
        progress.setCreatedAt(LocalDateTime.now());
        progress.setValue((long) chapterIndex);
        progress.setExtra(buildChapterExtra(chapterId, chapterIndex));
        if (progress.getId() == null) {
            userActionMapper.insert(progress);
        } else {
            userActionMapper.updateById(progress);
        }
        updateFollowProgress(uid, contentId, chapterIndex);
    }

    @Override
    public ComicInteractionStateDTO getInteractionState(long uid, long contentId) {
        List<UserAction> actions = userActionMapper.listByUidAndContentActions(
                uid,
                contentId,
                COMIC_TYPE,
                Arrays.asList(
                        UserActionType.LIKE.getCode(),
                        UserActionType.DISLIKE.getCode(),
                        UserActionType.FAVORITE.getCode(),
                        UserActionType.SUBSCRIBE.getCode(),
                        UserActionType.PROGRESS.getCode()
                )
        );

        ComicInteractionStateDTO dto = new ComicInteractionStateDTO();
        int lastReadIndex = 0;
        boolean hasFavorite = false;
        List<Long> favoriteChapterIds = actions.stream()
                .filter(action -> action != null && Objects.equals(action.getAction(), UserActionType.FAVORITE.getCode()))
                .map(this::parseChapterInfo)
                .map(ChapterInfo::getChapterId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        for (UserAction action : actions) {
            if (action == null || action.getAction() == null) {
                continue;
            }
            int actionCode = action.getAction();
            if (actionCode == UserActionType.LIKE.getCode()) {
                dto.setLiked(true);
            } else if (actionCode == UserActionType.DISLIKE.getCode()) {
                dto.setDisliked(true);
            } else if (actionCode == UserActionType.FAVORITE.getCode()) {
                hasFavorite = true;
            } else if (actionCode == UserActionType.SUBSCRIBE.getCode()) {
                dto.setFollowed(true);
                if (action.getValue() != null) {
                    lastReadIndex = Math.max(lastReadIndex, action.getValue().intValue());
                }
            } else if (actionCode == UserActionType.PROGRESS.getCode()) {
                Integer chapterIndex = extractChapterIndex(action);
                if (chapterIndex != null) {
                    lastReadIndex = Math.max(lastReadIndex, chapterIndex);
                }
            }
        }

        dto.setLastReadChapterIndex(lastReadIndex == 0 ? null : lastReadIndex);
        dto.setFavoriteChapterIds(favoriteChapterIds);
        dto.setFavorited(hasFavorite);
        return dto;
    }

    @Override
    public PageResult<MyFollowComicDTO> pageMyFollowComic(long uid, int pageNo, int pageSize) {
        Page<UserAction> page = userActionMapper.selectPage(
                new Page<>(pageNo, pageSize),
                new QueryWrapper<UserAction>()
                        .eq("uid", uid)
                        .eq("content_type", COMIC_TYPE)
                        .eq("action", UserActionType.SUBSCRIBE.getCode())
                        .apply("EXISTS (SELECT 1 FROM content c WHERE c.id = content_id AND c.content_type = {0} AND c.is_deleted = 0)", COMIC_TYPE)
                        .orderByDesc("id")
        );

        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<MyFollowComicDTO> items = page.getRecords().stream()
                .map(record -> buildFollowDto(uid, record))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageResult<MyFollowComicDTO>()
                .setTotal(page.getTotal())
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setItems(items);
    }

    @Override
    public PageResult<MyFavoriteComicDTO> pageMyFavoriteComic(long uid, int pageNo, int pageSize) {
        Page<UserAction> page = userActionMapper.selectPage(
                new Page<>(pageNo, pageSize),
                new QueryWrapper<UserAction>()
                        .eq("uid", uid)
                        .eq("content_type", COMIC_TYPE)
                        .eq("action", UserActionType.FAVORITE.getCode())
                        .apply("EXISTS (SELECT 1 FROM content c WHERE c.id = content_id AND c.content_type = {0} AND c.is_deleted = 0)", COMIC_TYPE)
                        .orderByDesc("id")
        );

        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<UserAction> records = page.getRecords();
        Set<Long> contentIds = records.stream()
                .map(UserAction::getContentId)
                .collect(Collectors.toSet());
        Set<Long> chapterIds = records.stream()
                .map(this::parseChapterInfo)
                .map(ChapterInfo::getChapterId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Content> contentMap = contentIds.isEmpty()
                ? Collections.emptyMap()
                : contentMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Content::getId, content -> content));
        Map<Long, ComicChapter> chapterMap = chapterIds.isEmpty()
                ? Collections.emptyMap()
                : comicChapterMapper.selectBatchIds(chapterIds).stream()
                .collect(Collectors.toMap(ComicChapter::getId, chapter -> chapter));

        List<MyFavoriteComicDTO> items = records.stream()
                .map(record -> buildFavoriteDto(record, contentMap, chapterMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageResult<MyFavoriteComicDTO>()
                .setTotal(page.getTotal())
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setItems(items);
    }

    private boolean toggleAction(long uid, long contentId, int contentType, UserActionType actionType) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, contentId, contentType, actionType.getCode());
        if (existing == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(contentType);
            record.setAction(actionType.getCode());
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            return true;
        }
        userActionMapper.deleteById(existing.getId());
        return false;
    }

    private void removeAction(long uid, long contentId, UserActionType actionType) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, actionType.getCode());
        if (existing != null) {
            userActionMapper.deleteById(existing.getId());
        }
    }

    private void validateComicContent(long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null || !Objects.equals(content.getContentType(), COMIC_TYPE)) {
            throw new IllegalArgumentException("内容不存在或类型错误");
        }
    }

    private void validateChapterBelongsToContent(long chapterId, long contentId, int chapterIndex) {
        ComicChapter chapter = comicChapterMapper.selectById(chapterId);
        if (chapter == null || !Objects.equals(chapter.getContentId(), contentId)) {
            throw new IllegalArgumentException("章节不存在或不属于该漫画");
        }
        if (chapter.getChapterNo() != null && chapter.getChapterNo() != chapterIndex) {
            throw new IllegalArgumentException("章节编号不匹配");
        }
    }

    private String buildChapterExtra(long chapterId, int chapterIndex) {
        try {
            return objectMapper.writeValueAsString(new ChapterInfo(chapterId, chapterIndex));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化章节信息失败", e);
        }
    }

    private boolean hasChapter(UserAction action, long chapterId) {
        ChapterInfo info = parseChapterInfo(action);
        return info.getChapterId() != null && Objects.equals(info.getChapterId(), chapterId);
    }

    private MyFavoriteComicDTO buildFavoriteDto(UserAction record,
                                                Map<Long, Content> contentMap,
                                                Map<Long, ComicChapter> chapterMap) {
        ChapterInfo info = parseChapterInfo(record);
        Long chapterId = info.getChapterId();
        if (chapterId == null) {
            return null;
        }

        Content content = contentMap.get(record.getContentId());
        if (content == null) {
            return null;
        }
        ComicChapter chapter = chapterMap.get(chapterId);

        MyFavoriteComicDTO dto = new MyFavoriteComicDTO();
        dto.setContentId(record.getContentId());
        if (content != null) {
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
        }
        dto.setChapterId(chapterId);
        dto.setChapterIndex(info.getChapterIndex() != null
                ? info.getChapterIndex()
                : Optional.ofNullable(chapter).map(ComicChapter::getChapterNo).orElse(null));
        dto.setChapterTitle(Optional.ofNullable(chapter).map(ComicChapter::getTitle).orElse(null));
        if (record.getCreatedAt() != null) {
            dto.setFavoriteTime(Date.from(record.getCreatedAt().atZone(DEFAULT_ZONE_ID).toInstant()));
        }
        return dto;
    }

    private ChapterInfo parseChapterInfo(UserAction action) {
        if (action == null || !StringUtils.hasText(action.getExtra())) {
            return new ChapterInfo();
        }
        try {
            JsonNode node = objectMapper.readTree(action.getExtra());
            ChapterInfo info = new ChapterInfo();
            if (node.has("chapterId")) {
                info.setChapterId(node.get("chapterId").asLong());
            }
            if (node.has("chapterIndex")) {
                info.setChapterIndex(node.get("chapterIndex").asInt());
            }
            return info;
        } catch (Exception e) {
            return new ChapterInfo();
        }
    }

    private Integer extractChapterIndex(UserAction action) {
        ChapterInfo info = parseChapterInfo(action);
        return info.getChapterIndex();
    }

    private void updateFollowProgress(long uid, long contentId, int chapterIndex) {
        UserAction follow = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, UserActionType.SUBSCRIBE.getCode());
        if (follow != null) {
            int current = Optional.ofNullable(follow.getValue()).map(Long::intValue).orElse(0);
            if (chapterIndex > current) {
                follow.setValue((long) chapterIndex);
                userActionMapper.updateById(follow);
            }
        }
    }

    private void addFavoriteItem(long favoriteId, long contentId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, COMIC_TYPE)
                .eq(FavoriteItem::getTargetId, contentId)
                .last("LIMIT 1"));
        if (existing == null) {
            FavoriteItem item = new FavoriteItem();
            item.setFavoriteId(favoriteId);
            item.setTargetType(COMIC_TYPE);
            item.setTargetId(contentId);
            item.setIsRemoved(0);
            item.setCreatedAt(LocalDateTime.now());
            favoriteItemMapper.insert(item);
        } else if (existing.getIsRemoved() != null && existing.getIsRemoved() != 0) {
            existing.setIsRemoved(0);
            favoriteItemMapper.updateById(existing);
        }
    }

    private void removeFavoriteItem(long favoriteId, long contentId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, COMIC_TYPE)
                .eq(FavoriteItem::getTargetId, contentId)
                .last("LIMIT 1"));
        if (existing != null) {
            existing.setIsRemoved(1);
            favoriteItemMapper.updateById(existing);
        }
    }

    private long buildFavoriteId(long uid, FavoriteFolderType folderType) {
        return uid * 100 + folderType.getCode();
    }

    private MyFollowComicDTO buildFollowDto(long uid, UserAction record) {
        long contentId = record.getContentId();
        Content content = contentMapper.selectById(contentId);
        Comic comic = comicMapper.selectById(contentId);
        ComicChapter latest = comicChapterMapper.selectOne(new LambdaQueryWrapper<ComicChapter>()
                .eq(ComicChapter::getContentId, contentId)
                .orderByDesc(ComicChapter::getChapterNo)
                .last("LIMIT 1"));

        int lastRead = Optional.ofNullable(record.getValue()).map(Long::intValue).orElse(0);
        UserAction progress = userActionMapper.selectOneByUidAndContent(uid, contentId, COMIC_TYPE, UserActionType.PROGRESS.getCode());
        if (progress != null) {
            Integer idx = extractChapterIndex(progress);
            if (idx != null) {
                lastRead = Math.max(lastRead, idx);
            }
        }

        int latestIndex = Optional.ofNullable(latest).map(ch -> Optional.ofNullable(ch.getChapterNo()).orElse(0)).orElse(0);
        boolean hasUpdate = latestIndex > lastRead;

        if (content == null) {
            return null;
        }

        MyFollowComicDTO dto = new MyFollowComicDTO();
        dto.setContentId(contentId);
        dto.setComicId(Optional.ofNullable(comic).map(Comic::getId).orElse(contentId));
        dto.setTitle(content.getTitle());
        dto.setCoverUrl(content.getCoverUrl());
        dto.setLatestChapterIndex(latestIndex);
        dto.setLastReadChapterIndex(lastRead);
        dto.setHasUpdate(hasUpdate);
        if (latest != null && latest.getPublishTime() != null) {
            dto.setLastUpdateTime(Date.from(latest.getPublishTime().atZone(DEFAULT_ZONE_ID).toInstant()));
        }
        return dto;
    }

    private static class ChapterInfo {
        private Long chapterId;
        private Integer chapterIndex;

        ChapterInfo() {
        }

        ChapterInfo(long chapterId, int chapterIndex) {
            this.chapterId = chapterId;
            this.chapterIndex = chapterIndex;
        }

        public Long getChapterId() {
            return chapterId;
        }

        public void setChapterId(Long chapterId) {
            this.chapterId = chapterId;
        }

        public Integer getChapterIndex() {
            return chapterIndex;
        }

        public void setChapterIndex(Integer chapterIndex) {
            this.chapterIndex = chapterIndex;
        }
    }
}
