package com.acgn.service.impl.anime;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.anime.AnimeInteractionStateDTO;
import com.acgn.dto.anime.MyFollowAnimeDTO;
import com.acgn.entity.Content;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.anime.AnimeInteractionService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnimeInteractionServiceImpl implements AnimeInteractionService {

    private final UserActionMapper userActionMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ContentMapper contentMapper;
    private final ObjectMapper objectMapper;

    private int animeType() {
        return ContentType.ANIME.getCode();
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

    @Override
    public boolean toggleLike(long uid, long contentId) {
        boolean liked = toggleAction(uid, contentId, animeType(), UserActionType.LIKE);
        if (liked) {
            UserAction dislike = userActionMapper.selectOneByUidAndContent(uid, contentId, animeType(), UserActionType.DISLIKE.getCode());
            if (dislike != null) {
                userActionMapper.deleteById(dislike.getId());
            }
            contentStatsMapper.increaseLikeCount(contentId, 1);
        } else {
            contentStatsMapper.increaseLikeCount(contentId, -1);
        }
        return liked;
    }

    @Override
    public boolean toggleDislike(long uid, long contentId) {
        boolean disliked = toggleAction(uid, contentId, animeType(), UserActionType.DISLIKE);
        if (disliked) {
            UserAction like = userActionMapper.selectOneByUidAndContent(uid, contentId, animeType(), UserActionType.LIKE.getCode());
            if (like != null) {
                userActionMapper.deleteById(like.getId());
                contentStatsMapper.increaseLikeCount(contentId, -1);
            }
        }
        return disliked;
    }

    @Override
    public boolean toggleFavoriteSeries(long uid, long contentId) {
        List<UserAction> favorites = userActionMapper.listByUidAndContentActions(uid, contentId, animeType(),
                java.util.Collections.singletonList(UserActionType.FAVORITE.getCode()));
        UserAction seriesFavorite = favorites.stream()
                .filter(item -> item.getExtra() == null || item.getExtra().isBlank())
                .findFirst()
                .orElse(null);

        if (seriesFavorite == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(animeType());
            record.setAction(UserActionType.FAVORITE.getCode());
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            contentStatsMapper.increaseCollectCount(contentId, 1);
            return true;
        } else {
            userActionMapper.deleteById(seriesFavorite.getId());
            contentStatsMapper.increaseCollectCount(contentId, -1);
            return false;
        }
    }

    @Override
    public boolean toggleFollow(long uid, long contentId) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, contentId, animeType(), UserActionType.SUBSCRIBE.getCode());
        if (existing == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(animeType());
            record.setAction(UserActionType.SUBSCRIBE.getCode());
            record.setValue(0L);
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            return true;
        } else {
            userActionMapper.deleteById(existing.getId());
            return false;
        }
    }

    @Override
    public boolean toggleFavoriteEpisode(long uid, long contentId, long episodeId, int epNo) {
        VideoEpisode episode = videoEpisodeMapper.selectById(episodeId);
        if (episode == null || !Objects.equals(episode.getContentId(), contentId)) {
            return false;
        }
        List<UserAction> favorites = userActionMapper.listByUidAndContentActions(uid, contentId, animeType(),
                java.util.Collections.singletonList(UserActionType.FAVORITE.getCode()));
        UserAction target = favorites.stream()
                .filter(item -> episodeMatch(item, episodeId))
                .findFirst()
                .orElse(null);
        if (target == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(animeType());
            record.setAction(UserActionType.FAVORITE.getCode());
            record.setExtra(buildEpisodeExtra(episodeId, epNo));
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
            return true;
        } else {
            userActionMapper.deleteById(target.getId());
            return false;
        }
    }

    @Override
    public void saveEpisodeProgress(long uid, long contentId, long episodeId, int epNo, long positionSeconds) {
        UserAction existing = userActionMapper.selectOneByUidAndContent(uid, contentId, animeType(), UserActionType.PROGRESS.getCode());
        if (existing == null) {
            UserAction record = new UserAction();
            record.setUid(uid);
            record.setContentId(contentId);
            record.setContentType(animeType());
            record.setAction(UserActionType.PROGRESS.getCode());
            record.setValue(positionSeconds);
            record.setExtra(buildEpisodeExtra(episodeId, epNo));
            record.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(record);
        } else {
            existing.setValue(positionSeconds);
            existing.setExtra(buildEpisodeExtra(episodeId, epNo));
            userActionMapper.updateById(existing);
        }
    }

    @Override
    public AnimeInteractionStateDTO getInteractionState(long uid, long contentId) {
        List<Integer> actions = new ArrayList<>();
        actions.add(UserActionType.LIKE.getCode());
        actions.add(UserActionType.DISLIKE.getCode());
        actions.add(UserActionType.FAVORITE.getCode());
        actions.add(UserActionType.SUBSCRIBE.getCode());
        actions.add(UserActionType.PROGRESS.getCode());
        List<UserAction> records = userActionMapper.listByUidAndContentActions(uid, contentId, animeType(), actions);

        AnimeInteractionStateDTO dto = new AnimeInteractionStateDTO();
        for (UserAction record : records) {
            if (record.getAction() == UserActionType.LIKE.getCode()) {
                dto.setLiked(true);
            } else if (record.getAction() == UserActionType.DISLIKE.getCode()) {
                dto.setDisliked(true);
            } else if (record.getAction() == UserActionType.FAVORITE.getCode()) {
                dto.setFavorited(true);
            } else if (record.getAction() == UserActionType.SUBSCRIBE.getCode()) {
                dto.setFollowed(true);
            } else if (record.getAction() == UserActionType.PROGRESS.getCode()) {
                dto.setProgressPosition(record.getValue());
                dto.setWatchedEpNo(parseEpNo(record.getExtra()));
            }
        }
        return dto;
    }

    @Override
    public PageResult<MyFollowAnimeDTO> pageMyFollowAnime(long uid, int pageNo, int pageSize) {
        Page<UserAction> page = new Page<>(pageNo, pageSize);
        QueryWrapper<UserAction> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid)
                .eq("content_type", animeType())
                .eq("action", UserActionType.SUBSCRIBE.getCode())
                .orderByDesc("id");
        Page<UserAction> result = userActionMapper.selectPage(page, wrapper);
        if (CollectionUtils.isEmpty(result.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }
        List<Long> contentIds = result.getRecords().stream()
                .map(UserAction::getContentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Map<Long, Content> contentMap = contentMapper.selectBatchIds(contentIds).stream()
                .filter(item -> Objects.equals(item.getContentType(), animeType()))
                .collect(Collectors.toMap(Content::getId, item -> item));

        Map<Long, VideoEpisode> latestEpisodeMap = loadLatestEpisodes(contentIds);
        Map<Long, Integer> watchedEpMap = loadProgressMap(uid, contentIds);

        List<MyFollowAnimeDTO> items = new ArrayList<>();
        for (UserAction action : result.getRecords()) {
            Content content = contentMap.get(action.getContentId());
            if (content == null) {
                continue;
            }
            VideoEpisode latest = latestEpisodeMap.get(content.getId());
            int latestEpNo = latest != null && latest.getEpNo() != null ? latest.getEpNo() : 0;
            Integer watchedEpNo = watchedEpMap.getOrDefault(content.getId(), 0);

            MyFollowAnimeDTO dto = new MyFollowAnimeDTO();
            dto.setContentId(content.getId());
            dto.setAnimeId(content.getId());
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setLatestEpNo(latestEpNo);
            dto.setWatchedEpNo(watchedEpNo == null ? 0 : watchedEpNo);
            dto.setHasUpdate(latestEpNo > dto.getWatchedEpNo());
            if (latest != null && latest.getPublishTime() != null) {
                dto.setLastUpdateTime(java.sql.Timestamp.valueOf(latest.getPublishTime()));
            }
            items.add(dto);
        }
        return new PageResult<MyFollowAnimeDTO>()
                .setItems(items)
                .setPage(pageNo)
                .setPageSize(pageSize)
                .setTotal(result.getTotal());
    }

    private Map<Long, VideoEpisode> loadLatestEpisodes(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return new HashMap<>();
        }
        QueryWrapper<VideoEpisode> query = new QueryWrapper<>();
        query.in("content_id", contentIds)
                .orderByDesc("ep_no", "publish_time", "id");
        List<VideoEpisode> list = videoEpisodeMapper.selectList(query);
        Map<Long, VideoEpisode> result = new HashMap<>();
        for (VideoEpisode ep : list) {
            if (!result.containsKey(ep.getContentId())) {
                result.put(ep.getContentId(), ep);
            }
        }
        return result;
    }

    private Map<Long, Integer> loadProgressMap(long uid, List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return new HashMap<>();
        }
        QueryWrapper<UserAction> query = new QueryWrapper<>();
        query.eq("uid", uid)
                .eq("content_type", animeType())
                .eq("action", UserActionType.PROGRESS.getCode())
                .in("content_id", contentIds)
                .orderByDesc("id");
        List<UserAction> list = userActionMapper.selectList(query);
        Map<Long, Integer> map = new HashMap<>();
        for (UserAction action : list) {
            if (!map.containsKey(action.getContentId())) {
                map.put(action.getContentId(), parseEpNo(action.getExtra()));
            }
        }
        return map;
    }

    private boolean episodeMatch(UserAction action, long episodeId) {
        if (action == null) {
            return false;
        }
        Long epId = parseEpisodeId(action.getExtra());
        return epId != null && epId == episodeId;
    }

    private Long parseEpisodeId(String extra) {
        if (extra == null) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(extra);
            if (node.has("episodeId")) {
                return node.get("episodeId").asLong();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private int parseEpNo(String extra) {
        if (extra == null) {
            return 0;
        }
        try {
            JsonNode node = objectMapper.readTree(extra);
            if (node.has("epNo")) {
                return node.get("epNo").asInt(0);
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private String buildEpisodeExtra(long episodeId, int epNo) {
        Map<String, Object> map = new HashMap<>(2);
        map.put("episodeId", episodeId);
        map.put("epNo", epNo);
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return String.format("{\"episodeId\":%d,\"epNo\":%d}", episodeId, epNo);
        }
    }
}
