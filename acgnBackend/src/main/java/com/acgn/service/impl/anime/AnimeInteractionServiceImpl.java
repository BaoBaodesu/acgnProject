package com.acgn.service.impl.anime;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.anime.AnimeInteractionStateDTO;
import com.acgn.dto.anime.MyFavoriteAnimeDTO;
import com.acgn.dto.anime.MyFollowAnimeDTO;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.anime.AnimeInteractionService;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AnimeInteractionServiceImpl implements AnimeInteractionService {

    private static final ZoneId DEFAULT_ZONE_ID = ZoneId.systemDefault();
    private static final int ANIME_TYPE = ContentType.ANIME.getCode();

    private final UserActionMapper userActionMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ContentMapper contentMapper;
    private final ObjectMapper objectMapper;
    private final HistoryService historyService;

    @Override
    @Transactional
    public boolean toggleLike(long uid, long contentId) {
        validateAnimeContent(contentId);
        boolean liked = toggleAction(uid, contentId, ANIME_TYPE, UserActionType.LIKE);
        if (liked) {
            ensureContentStatsExists(contentId);
            removeAction(uid, contentId, UserActionType.DISLIKE);
            contentStatsMapper.increaseLikeCount(contentId, 1);
        } else {
            contentStatsMapper.increaseLikeCount(contentId, -1);
        }
        return liked;
    }

    @Override
    @Transactional
    public boolean toggleDislike(long uid, long contentId) {
        validateAnimeContent(contentId);
        boolean disliked = toggleAction(uid, contentId, ANIME_TYPE, UserActionType.DISLIKE);
        if (disliked) {
            UserAction likeRecord = userActionMapper.selectOneByUidAndContent(
                    uid, contentId, ANIME_TYPE, UserActionType.LIKE.getCode());
            if (likeRecord != null) {
                userActionMapper.deleteById(likeRecord.getId());
                contentStatsMapper.increaseLikeCount(contentId, -1);
            }
        }
        return disliked;
    }

    @Override
    @Transactional
    public boolean toggleFavoriteSeries(long uid, long contentId) {
        // Anime has no series-level favorite. Keep this endpoint aligned with follow
        // so it cannot collide with episode favorites that also use FAVORITE.
        return toggleFollow(uid, contentId);
    }

    @Override
    @Transactional
    public boolean toggleFollow(long uid, long contentId) {
        validateAnimeContent(contentId);
        UserAction existing = userActionMapper.selectOneByUidAndContent(
                uid, contentId, ANIME_TYPE, UserActionType.SUBSCRIBE.getCode());
        if (existing == null) {
            UserAction record = buildFollowRecord(uid, contentId);
            userActionMapper.insert(record);
            return true;
        }
        userActionMapper.deleteById(existing.getId());
        return false;
    }

    @Override
    @Transactional
    public boolean toggleFavoriteEpisode(long uid, long contentId, long episodeId, int epNo) {
        validateAnimeContent(contentId);
        validateEpisodeBelongsToContent(episodeId, contentId, epNo);

        int action = UserActionType.FAVORITE.getCode();
        int deleted = userActionMapper.deleteOnce(uid, contentId, ANIME_TYPE, action);
        if (deleted > 0) {
            contentStatsMapper.increaseCollectCount(contentId, -1);
            return false;
        }

        UserAction record = new UserAction();
        record.setId(IdWorker.getId());
        record.setUid(uid);
        record.setContentId(contentId);
        record.setContentType(ANIME_TYPE);
        record.setAction(action);
        record.setExtra(buildEpisodeExtra(episodeId, epNo));
        record.setCreatedAt(LocalDateTime.now());
        int inserted = userActionMapper.insertIgnoreOnce(record);
        if (inserted > 0) {
            ensureContentStatsExists(contentId);
            contentStatsMapper.increaseCollectCount(contentId, 1);
        }
        return true;
    }

    @Override
    @Transactional
    public void saveEpisodeProgress(long uid, long contentId, long episodeId, int epNo, long positionSeconds) {
        if (historyService.isPaused(uid)) {
            return;
        }
        validateAnimeContent(contentId);
        validateEpisodeBelongsToContent(episodeId, contentId, epNo);

        UserAction progress = userActionMapper.selectOneByUidAndContent(
                uid, contentId, ANIME_TYPE, UserActionType.PROGRESS.getCode());

        if (progress == null) {
            progress = new UserAction();
            progress.setUid(uid);
            progress.setContentId(contentId);
            progress.setContentType(ANIME_TYPE);
            progress.setAction(UserActionType.PROGRESS.getCode());
        }
        progress.setCreatedAt(LocalDateTime.now());
        progress.setValue(positionSeconds);
        progress.setExtra(buildEpisodeExtra(episodeId, epNo));
        if (progress.getId() == null) {
            userActionMapper.insert(progress);
        } else {
            userActionMapper.updateById(progress);
        }

        updateFollowProgress(uid, contentId, epNo);
    }

    @Override
    public AnimeInteractionStateDTO getInteractionState(long uid, long contentId) {
        ContentStats stats = contentStatsMapper.selectById(contentId);
        List<UserAction> actions = userActionMapper.listByUidAndContentActions(
                uid,
                contentId,
                ANIME_TYPE,
                Arrays.asList(
                        UserActionType.LIKE.getCode(),
                        UserActionType.DISLIKE.getCode(),
                        UserActionType.FAVORITE.getCode(),
                        UserActionType.SUBSCRIBE.getCode(),
                        UserActionType.PROGRESS.getCode()
                )
        );

        AnimeInteractionStateDTO dto = new AnimeInteractionStateDTO();
        dto.setLikeCount(Optional.ofNullable(stats).map(ContentStats::getLikeCount).orElse(0L));
        dto.setFavoriteCount(Optional.ofNullable(stats).map(ContentStats::getCollectCount).orElse(0L));
        dto.setCommentCount(Optional.ofNullable(stats).map(ContentStats::getCommentCount).orElse(0L));
        long dislikeCount = userActionMapper.selectCount(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentId, contentId)
                .eq(UserAction::getContentType, ANIME_TYPE)
                .eq(UserAction::getAction, UserActionType.DISLIKE.getCode()));
        dto.setDislikeCount(dislikeCount);
        int watchedEpNo = 0;
        UserAction latestProgress = null;
        boolean hasFavorite = false;
        List<Long> favoriteEpisodeIds = actions.stream()
                .filter(action -> action != null && Objects.equals(action.getAction(), UserActionType.FAVORITE.getCode()))
                .map(this::parseEpisodeInfo)
                .map(EpisodeInfo::getEpisodeId)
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
                if (parseEpisodeInfo(action).getEpisodeId() != null) {
                    hasFavorite = true;
                }
            } else if (actionCode == UserActionType.SUBSCRIBE.getCode()) {
                dto.setFollowed(true);
                if (action.getValue() != null) {
                    watchedEpNo = Math.max(watchedEpNo, action.getValue().intValue());
                }
            } else if (actionCode == UserActionType.PROGRESS.getCode()) {
                if (latestProgress == null || latestProgress.getId() < action.getId()) {
                    latestProgress = action;
                }
            }
        }

        if (latestProgress != null) {
            EpisodeInfo info = parseEpisodeInfo(latestProgress);
            if (info.getEpNo() != null) {
                watchedEpNo = Math.max(watchedEpNo, info.getEpNo());
            }
            dto.setWatchedEpisodeId(info.getEpisodeId());
            dto.setProgressSeconds(latestProgress.getValue());
        }

        dto.setWatchedEpNo(watchedEpNo);
        dto.setFavoriteEpisodeIds(favoriteEpisodeIds);
        dto.setFavorited(hasFavorite);
        return dto;
    }

    @Override
    public PageResult<MyFollowAnimeDTO> pageMyFollowAnime(long uid, int pageNo, int pageSize) {
        Page<UserAction> page = userActionMapper.selectPage(
                new Page<>(pageNo, pageSize),
                new QueryWrapper<UserAction>()
                        .eq("uid", uid)
                        .eq("content_type", ANIME_TYPE)
                        .eq("action", UserActionType.SUBSCRIBE.getCode())
                        .apply("EXISTS (SELECT 1 FROM content c WHERE c.id = content_id AND c.content_type = {0} AND c.is_deleted = 0)", ANIME_TYPE)
                        .orderByDesc("id")
        );

        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<MyFollowAnimeDTO> items = buildFollowDtos(uid, page.getRecords())
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageResult<MyFollowAnimeDTO>()
                .setTotal(page.getTotal())
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setItems(items);
    }

    @Override
    public PageResult<MyFavoriteAnimeDTO> pageMyFavoriteAnime(long uid, int pageNo, int pageSize) {
        Page<UserAction> page = userActionMapper.selectPage(
                new Page<>(pageNo, pageSize),
                new QueryWrapper<UserAction>()
                        .eq("uid", uid)
                        .eq("content_type", ANIME_TYPE)
                        .eq("action", UserActionType.FAVORITE.getCode())
                        .apply("EXISTS (SELECT 1 FROM content c WHERE c.id = content_id AND c.content_type = {0} AND c.is_deleted = 0)", ANIME_TYPE)
                        .orderByDesc("id")
        );

        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }

        List<UserAction> records = page.getRecords();
        Set<Long> contentIds = records.stream()
                .map(UserAction::getContentId)
                .collect(Collectors.toSet());
        Set<Long> episodeIds = records.stream()
                .map(this::parseEpisodeInfo)
                .map(EpisodeInfo::getEpisodeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Content> contentMap = contentIds.isEmpty()
                ? Collections.emptyMap()
                : contentMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Content::getId, content -> content));
        Map<Long, VideoEpisode> episodeMap = episodeIds.isEmpty()
                ? Collections.emptyMap()
                : videoEpisodeMapper.selectBatchIds(episodeIds).stream()
                .collect(Collectors.toMap(VideoEpisode::getId, ep -> ep));

        List<MyFavoriteAnimeDTO> items = records.stream()
                .map(record -> buildFavoriteDto(record, contentMap, episodeMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageResult<MyFavoriteAnimeDTO>()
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
        } else {
            userActionMapper.deleteById(existing.getId());
            return false;
        }
    }

    private void removeAction(long uid, long contentId, UserActionType actionType) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(
                uid, contentId, ANIME_TYPE, actionType.getCode());
        if (existing != null) {
            userActionMapper.deleteById(existing.getId());
        }
    }

    private void validateAnimeContent(long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null || !Objects.equals(content.getContentType(), ANIME_TYPE)) {
            throw new IllegalArgumentException("内容不存在或类型错误");
        }
    }

    private void validateEpisodeBelongsToContent(long episodeId, long contentId, int epNo) {
        VideoEpisode episode = videoEpisodeMapper.selectById(episodeId);
        if (episode == null || !Objects.equals(episode.getContentId(), contentId)) {
            throw new IllegalArgumentException("剧集不存在或不属于该番剧");
        }
        if (episode.getEpNo() != null && episode.getEpNo() != epNo) {
            throw new IllegalArgumentException("剧集编号不匹配");
        }
    }

    private void updateFollowProgress(long uid, long contentId, int epNo) {
        UserAction follow = userActionMapper.selectOneByUidAndContent(
                uid, contentId, ANIME_TYPE, UserActionType.SUBSCRIBE.getCode());
        if (follow != null) {
            Integer current = Optional.ofNullable(follow.getValue()).map(Long::intValue).orElse(0);
            if (epNo > current) {
                follow.setValue((long) epNo);
                userActionMapper.updateById(follow);
            }
        }
    }

    private void ensureContentStatsExists(long contentId) {
        ContentStats existing = contentStatsMapper.selectById(contentId);
        if (existing != null) {
            return;
        }
        ContentStats stats = new ContentStats();
        stats.setContentId(contentId);
        stats.setContentType(ANIME_TYPE);
        stats.setViewCount(0L);
        stats.setLikeCount(0L);
        stats.setCollectCount(0L);
        stats.setShareCount(0L);
        stats.setCommentCount(0L);
        contentStatsMapper.insert(stats);
    }

    private String buildEpisodeExtra(long episodeId, int epNo) {
        Map<String, Object> map = new HashMap<>(2);
        map.put("episodeId", episodeId);
        map.put("epNo", epNo);
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化剧集信息失败", e);
        }
    }

    private UserAction buildFollowRecord(long uid, long contentId) {
        UserAction record = new UserAction();
        record.setUid(uid);
        record.setContentId(contentId);
        record.setContentType(ANIME_TYPE);
        record.setAction(UserActionType.SUBSCRIBE.getCode());
        record.setValue(0L);
        record.setExtra(buildFollowExtra(0));
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private String buildFollowExtra(int lastNotifiedEpNo) {
        Map<String, Object> map = new LinkedHashMap<>(2);
        map.put("notifyEnabled", true);
        map.put("lastNotifiedEpNo", Math.max(lastNotifiedEpNo, 0));
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return "{\"notifyEnabled\":true,\"lastNotifiedEpNo\":0}";
        }
    }

    private EpisodeInfo parseEpisodeInfo(UserAction action) {
        EpisodeInfo info = new EpisodeInfo();
        if (action == null || !StringUtils.hasText(action.getExtra())) {
            return info;
        }
        try {
            JsonNode node = objectMapper.readTree(action.getExtra());
            if (node.has("epNo")) {
                info.setEpNo(node.get("epNo").asInt());
            }
            if (node.has("episodeId")) {
                info.setEpisodeId(node.get("episodeId").asLong());
            }
        } catch (Exception ignored) {
        }
        return info;
    }

    private MyFavoriteAnimeDTO buildFavoriteDto(UserAction record,
                                                Map<Long, Content> contentMap,
                                                Map<Long, VideoEpisode> episodeMap) {
        EpisodeInfo info = parseEpisodeInfo(record);
        Long episodeId = info.getEpisodeId();
        if (episodeId == null) {
            return null;
        }

        Content content = contentMap.get(record.getContentId());
        if (content == null) {
            return null;
        }
        VideoEpisode episode = episodeMap.get(episodeId);

        MyFavoriteAnimeDTO dto = new MyFavoriteAnimeDTO();
        dto.setContentId(record.getContentId());
        if (content != null) {
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
        }
        dto.setEpisodeId(episodeId);
        dto.setEpisodeNo(info.getEpNo() != null ? info.getEpNo() : Optional.ofNullable(episode).map(VideoEpisode::getEpNo).orElse(null));
        dto.setEpisodeTitle(Optional.ofNullable(episode).map(VideoEpisode::getTitle).orElse(null));
        if (record.getCreatedAt() != null) {
            dto.setFavoriteTime(Date.from(record.getCreatedAt().atZone(DEFAULT_ZONE_ID).toInstant()));
        }
        return dto;
    }

    private List<MyFollowAnimeDTO> buildFollowDtos(long uid, List<UserAction> followRecords) {
        if (CollectionUtils.isEmpty(followRecords)) {
            return Collections.emptyList();
        }

        Set<Long> contentIds = followRecords.stream()
                .map(UserAction::getContentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Content> contentMap = contentIds.isEmpty()
                ? Collections.emptyMap()
                : contentMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Content::getId, content -> content));
        Map<Long, VideoEpisode> latestEpisodeMap = buildLatestEpisodeMap(contentIds);
        Map<Long, UserAction> progressMap = buildProgressMap(uid, contentIds);

        return followRecords.stream().map(record -> {
            long contentId = record.getContentId();
            Content content = contentMap.get(contentId);
            VideoEpisode latestEpisode = latestEpisodeMap.get(contentId);

            int watchedEpNo = Optional.ofNullable(record.getValue()).map(Long::intValue).orElse(0);
            Long watchedEpisodeId = null;
            UserAction progress = progressMap.get(contentId);
            if (progress != null) {
                EpisodeInfo info = parseEpisodeInfo(progress);
                if (info.getEpNo() != null) {
                    watchedEpNo = Math.max(watchedEpNo, info.getEpNo());
                }
                if (info.getEpisodeId() != null) {
                    watchedEpisodeId = info.getEpisodeId();
                }
            }

            int latestEpNo = Optional.ofNullable(latestEpisode).map(VideoEpisode::getEpNo).orElse(0);
            boolean hasUpdate = latestEpNo > watchedEpNo;

            if (content == null) {
                return null;
            }

            MyFollowAnimeDTO dto = new MyFollowAnimeDTO();
            dto.setContentId(contentId);
            dto.setAnimeId(contentId);
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setLatestEpNo(latestEpNo);
            dto.setWatchedEpNo(watchedEpNo);
            dto.setWatchedEpisodeId(watchedEpisodeId);
            dto.setHasUpdate(hasUpdate);
            if (latestEpisode != null && latestEpisode.getPublishTime() != null) {
                dto.setLastUpdateTime(Date.from(latestEpisode.getPublishTime().atZone(DEFAULT_ZONE_ID).toInstant()));
            }
            return dto;
        }).collect(Collectors.toList());
    }

    private Map<Long, VideoEpisode> buildLatestEpisodeMap(Set<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyMap();
        }
        List<VideoEpisode> episodes = videoEpisodeMapper.selectList(new QueryWrapper<VideoEpisode>()
                .in("content_id", contentIds)
                .orderByAsc("content_id")
                .orderByDesc("ep_no")
                .orderByDesc("id"));
        Map<Long, VideoEpisode> latestMap = new HashMap<>();
        for (VideoEpisode episode : episodes) {
            if (episode == null || episode.getContentId() == null || latestMap.containsKey(episode.getContentId())) {
                continue;
            }
            latestMap.put(episode.getContentId(), episode);
        }
        return latestMap;
    }

    private Map<Long, UserAction> buildProgressMap(long uid, Set<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyMap();
        }
        List<UserAction> progressActions = userActionMapper.selectList(new QueryWrapper<UserAction>()
                .eq("uid", uid)
                .eq("content_type", ANIME_TYPE)
                .eq("action", UserActionType.PROGRESS.getCode())
                .in("content_id", contentIds)
                .orderByDesc("id"));
        Map<Long, UserAction> progressMap = new HashMap<>();
        for (UserAction action : progressActions) {
            if (action == null || action.getContentId() == null || progressMap.containsKey(action.getContentId())) {
                continue;
            }
            progressMap.put(action.getContentId(), action);
        }
        return progressMap;
    }

    private static class EpisodeInfo {
        private Integer epNo;
        private Long episodeId;

        public Integer getEpNo() {
            return epNo;
        }

        public void setEpNo(Integer epNo) {
            this.epNo = epNo;
        }

        public Long getEpisodeId() {
            return episodeId;
        }

        public void setEpisodeId(Long episodeId) {
            this.episodeId = episodeId;
        }
    }
}
