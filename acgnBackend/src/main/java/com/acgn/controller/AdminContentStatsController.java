package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.video.VideoEpisodeService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/stats")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('PERM_CONTENT_READ')")
public class AdminContentStatsController {

    private static final int TYPE_ANIME = 1;
    private static final int TYPE_VIDEO = 2;
    private static final int TYPE_COMIC = 3;
    private static final int TYPE_NOVEL = 4;

    private final ContentService contentService;
    private final ContentStatsService contentStatsService;
    private final VideoEpisodeService videoEpisodeService;
    private final ComicChapterService comicChapterService;
    private final NovelChapterService novelChapterService;
    private final UserActionMapper userActionMapper;
    private final ObjectMapper objectMapper;

    @GetMapping("/{contentId}")
    public CustomResponse<ContentStatsVO> getContentStats(@PathVariable Long contentId) {
        Content content = contentService.getById(contentId);
        if (content == null) {
            return CustomResponse.error("内容不存在");
        }

        ContentStats stats = contentStatsService.getById(contentId);
        ContentStatsVO vo = new ContentStatsVO();
        vo.setContentId(contentId);
        vo.setContentType(content.getContentType());
        vo.setTitle(content.getTitle());
        vo.setCoverUrl(content.getCoverUrl());
        vo.setStatus(content.getStatus());
        vo.setCreateTime(content.getCreateTime());

        vo.setViewCount(valueOrZero(stats == null ? null : stats.getViewCount()));
        vo.setLikeCount(valueOrZero(stats == null ? null : stats.getLikeCount()));
        vo.setCollectCount(valueOrZero(stats == null ? null : stats.getCollectCount()));
        vo.setCommentCount(valueOrZero(stats == null ? null : stats.getCommentCount()));

        Integer contentType = content.getContentType();
        vo.setDislikeCount(countActions(contentId, contentType, UserActionType.DISLIKE.getCode()));
        vo.setFollowCount(countActions(contentId, contentType, UserActionType.SUBSCRIBE.getCode()));

        return CustomResponse.success(vo);
    }

    @GetMapping("/{contentId}/sub-items")
    public CustomResponse<List<SubItemStatsVO>> getSubItemStats(@PathVariable Long contentId,
                                                                @RequestParam(required = false) Integer contentType) {
        Content content = contentService.getById(contentId);
        if (content == null) {
            return CustomResponse.error("内容不存在");
        }
        int resolvedType = contentType == null ? valueOrZero(content.getContentType()).intValue() : contentType;
        if (resolvedType != TYPE_ANIME && resolvedType != TYPE_VIDEO
                && resolvedType != TYPE_COMIC && resolvedType != TYPE_NOVEL) {
            return CustomResponse.success(Collections.emptyList());
        }

        Map<Long, Long> viewCountBySubItem = new HashMap<>();
        Map<Long, Long> favoriteCountBySubItem = new HashMap<>();
        fillSubItemActionStats(contentId, resolvedType, viewCountBySubItem, favoriteCountBySubItem);

        if (resolvedType == TYPE_ANIME || resolvedType == TYPE_VIDEO) {
            List<VideoEpisode> episodes = videoEpisodeService.lambdaQuery()
                    .eq(VideoEpisode::getContentId, contentId)
                    .orderByAsc(VideoEpisode::getEpNo)
                    .list();
            List<SubItemStatsVO> rows = new ArrayList<>(episodes.size());
            for (VideoEpisode ep : episodes) {
                SubItemStatsVO vo = new SubItemStatsVO();
                vo.setId(ep.getId());
                vo.setNo(ep.getEpNo());
                vo.setTitle(ep.getTitle());
                vo.setStatus(ep.getStatus());
                vo.setPublishTime(ep.getPublishTime());
                vo.setViewCount(viewCountBySubItem.getOrDefault(ep.getId(), 0L));
                vo.setFavoriteCount(favoriteCountBySubItem.getOrDefault(ep.getId(), 0L));
                rows.add(vo);
            }
            return CustomResponse.success(rows);
        }

        if (resolvedType == TYPE_COMIC) {
            List<ComicChapter> chapters = comicChapterService.lambdaQuery()
                    .eq(ComicChapter::getContentId, contentId)
                    .orderByAsc(ComicChapter::getChapterNo)
                    .list();
            List<SubItemStatsVO> rows = new ArrayList<>(chapters.size());
            for (ComicChapter chapter : chapters) {
                SubItemStatsVO vo = new SubItemStatsVO();
                vo.setId(chapter.getId());
                vo.setNo(chapter.getChapterNo());
                vo.setTitle(chapter.getTitle());
                vo.setStatus(chapter.getStatus());
                vo.setPublishTime(chapter.getPublishTime());
                vo.setViewCount(viewCountBySubItem.getOrDefault(chapter.getId(), 0L));
                vo.setFavoriteCount(favoriteCountBySubItem.getOrDefault(chapter.getId(), 0L));
                rows.add(vo);
            }
            return CustomResponse.success(rows);
        }

        List<NovelChapter> chapters = novelChapterService.lambdaQuery()
                .eq(NovelChapter::getNovelId, contentId)
                .orderByAsc(NovelChapter::getChapterIndex)
                .list();
        List<SubItemStatsVO> rows = new ArrayList<>(chapters.size());
        for (NovelChapter chapter : chapters) {
            SubItemStatsVO vo = new SubItemStatsVO();
            vo.setId(chapter.getId());
            vo.setNo(chapter.getChapterIndex());
            vo.setTitle(chapter.getTitle());
            vo.setStatus(chapter.getPublishTime() == null ? 0 : 1);
            vo.setPublishTime(chapter.getPublishTime());
            vo.setViewCount(viewCountBySubItem.getOrDefault(chapter.getId(), 0L));
            vo.setFavoriteCount(favoriteCountBySubItem.getOrDefault(chapter.getId(), 0L));
            rows.add(vo);
        }
        return CustomResponse.success(rows);
    }

    @GetMapping("/{contentId}/sub-items/trend")
    public CustomResponse<SubItemTrendVO> getSubItemTrend(@PathVariable Long contentId,
                                                          @RequestParam(required = false) Integer contentType,
                                                          @RequestParam(required = false, defaultValue = "7") Integer days) {
        Content content = contentService.getById(contentId);
        if (content == null) {
            return CustomResponse.error("内容不存在");
        }
        int resolvedType = contentType == null ? valueOrZero(content.getContentType()).intValue() : contentType;
        if (resolvedType != TYPE_ANIME && resolvedType != TYPE_VIDEO
                && resolvedType != TYPE_COMIC && resolvedType != TYPE_NOVEL) {
            return CustomResponse.success(new SubItemTrendVO());
        }
        int normalizedDays = (days != null && days == 30) ? 30 : 7;

        List<SubItemMeta> subItems = listSubItemMetas(contentId, resolvedType);
        Map<Long, SubItemMeta> metaMap = subItems.stream()
                .collect(Collectors.toMap(SubItemMeta::getId, it -> it, (a, b) -> a));

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(normalizedDays - 1L);
        LocalDateTime startDateTime = startDate.atStartOfDay();
        List<String> dates = new ArrayList<>(normalizedDays);
        for (int i = 0; i < normalizedDays; i++) {
            dates.add(startDate.plusDays(i).format(DateTimeFormatter.ISO_LOCAL_DATE));
        }

        List<UserAction> actions = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentId, contentId)
                .eq(UserAction::getContentType, resolvedType)
                .in(UserAction::getAction, UserActionType.PROGRESS.getCode(), UserActionType.FAVORITE.getCode())
                .ge(UserAction::getCreatedAt, startDateTime));
        if (actions == null) {
            actions = Collections.emptyList();
        }

        String subItemKey = (resolvedType == TYPE_ANIME || resolvedType == TYPE_VIDEO) ? "episodeId" : "chapterId";
        Set<Long> touchedIds = new HashSet<>();
        Map<Long, Map<String, Long>> viewMap = new HashMap<>();
        Map<Long, Map<String, Long>> favoriteMap = new HashMap<>();
        Map<Long, Long> totalScore = new HashMap<>();

        for (UserAction action : actions) {
            Long subItemId = extractSubItemId(action.getExtra(), subItemKey);
            if (subItemId == null || !metaMap.containsKey(subItemId)) {
                continue;
            }
            LocalDateTime createdAt = action.getCreatedAt();
            if (createdAt == null) {
                continue;
            }
            String dateKey = createdAt.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            if (!dates.contains(dateKey)) {
                continue;
            }
            touchedIds.add(subItemId);
            if (action.getAction() != null && action.getAction() == UserActionType.PROGRESS.getCode()) {
                Map<String, Long> subMap = viewMap.computeIfAbsent(subItemId, k -> new HashMap<>());
                subMap.put(dateKey, subMap.getOrDefault(dateKey, 0L) + 1L);
                totalScore.put(subItemId, totalScore.getOrDefault(subItemId, 0L) + 1L);
            } else if (action.getAction() != null && action.getAction() == UserActionType.FAVORITE.getCode()) {
                Map<String, Long> subMap = favoriteMap.computeIfAbsent(subItemId, k -> new HashMap<>());
                subMap.put(dateKey, subMap.getOrDefault(dateKey, 0L) + 1L);
                totalScore.put(subItemId, totalScore.getOrDefault(subItemId, 0L) + 2L);
            }
        }

        List<Long> orderedIds = touchedIds.stream()
                .sorted(Comparator.comparingLong((Long id) -> totalScore.getOrDefault(id, 0L)).reversed())
                .limit(8)
                .collect(Collectors.toList());

        List<SubItemTrendSeriesVO> series = new ArrayList<>(orderedIds.size());
        for (Long subItemId : orderedIds) {
            SubItemMeta meta = metaMap.get(subItemId);
            if (meta == null) {
                continue;
            }
            SubItemTrendSeriesVO row = new SubItemTrendSeriesVO();
            row.setId(subItemId);
            row.setNo(meta.getNo());
            row.setTitle(meta.getTitle());
            List<Long> viewCounts = new ArrayList<>(dates.size());
            List<Long> favoriteCounts = new ArrayList<>(dates.size());
            Map<String, Long> viewByDate = viewMap.getOrDefault(subItemId, Collections.emptyMap());
            Map<String, Long> favoriteByDate = favoriteMap.getOrDefault(subItemId, Collections.emptyMap());
            for (String date : dates) {
                viewCounts.add(viewByDate.getOrDefault(date, 0L));
                favoriteCounts.add(favoriteByDate.getOrDefault(date, 0L));
            }
            row.setViewCounts(viewCounts);
            row.setFavoriteCounts(favoriteCounts);
            series.add(row);
        }

        SubItemTrendVO vo = new SubItemTrendVO();
        vo.setDates(dates);
        vo.setSeries(series);
        return CustomResponse.success(vo);
    }

    private List<SubItemMeta> listSubItemMetas(Long contentId, int resolvedType) {
        if (resolvedType == TYPE_ANIME || resolvedType == TYPE_VIDEO) {
            List<VideoEpisode> episodes = videoEpisodeService.lambdaQuery()
                    .eq(VideoEpisode::getContentId, contentId)
                    .orderByAsc(VideoEpisode::getEpNo)
                    .list();
            List<SubItemMeta> rows = new ArrayList<>(episodes.size());
            for (VideoEpisode ep : episodes) {
                rows.add(new SubItemMeta(ep.getId(), ep.getEpNo(), ep.getTitle()));
            }
            return rows;
        }
        if (resolvedType == TYPE_COMIC) {
            List<ComicChapter> chapters = comicChapterService.lambdaQuery()
                    .eq(ComicChapter::getContentId, contentId)
                    .orderByAsc(ComicChapter::getChapterNo)
                    .list();
            List<SubItemMeta> rows = new ArrayList<>(chapters.size());
            for (ComicChapter chapter : chapters) {
                rows.add(new SubItemMeta(chapter.getId(), chapter.getChapterNo(), chapter.getTitle()));
            }
            return rows;
        }
        List<NovelChapter> chapters = novelChapterService.lambdaQuery()
                .eq(NovelChapter::getNovelId, contentId)
                .orderByAsc(NovelChapter::getChapterIndex)
                .list();
        List<SubItemMeta> rows = new ArrayList<>(chapters.size());
        for (NovelChapter chapter : chapters) {
            rows.add(new SubItemMeta(chapter.getId(), chapter.getChapterIndex(), chapter.getTitle()));
        }
        return rows;
    }

    private void fillSubItemActionStats(Long contentId,
                                        Integer contentType,
                                        Map<Long, Long> viewCountBySubItem,
                                        Map<Long, Long> favoriteCountBySubItem) {
        List<UserAction> actions = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentId, contentId)
                .eq(UserAction::getContentType, contentType)
                .in(UserAction::getAction, UserActionType.PROGRESS.getCode(), UserActionType.FAVORITE.getCode()));
        if (actions == null || actions.isEmpty()) {
            return;
        }

        String subItemKey = (contentType == TYPE_ANIME || contentType == TYPE_VIDEO) ? "episodeId" : "chapterId";
        for (UserAction action : actions) {
            Long subItemId = extractSubItemId(action.getExtra(), subItemKey);
            if (subItemId == null) {
                continue;
            }
            if (action.getAction() != null && action.getAction() == UserActionType.PROGRESS.getCode()) {
                viewCountBySubItem.put(subItemId, viewCountBySubItem.getOrDefault(subItemId, 0L) + 1L);
            } else if (action.getAction() != null && action.getAction() == UserActionType.FAVORITE.getCode()) {
                favoriteCountBySubItem.put(subItemId, favoriteCountBySubItem.getOrDefault(subItemId, 0L) + 1L);
            }
        }
    }

    private Long extractSubItemId(String extra, String key) {
        if (extra == null || extra.trim().isEmpty()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(extra);
            if (!root.has(key) || root.get(key).isNull()) {
                return null;
            }
            return root.get(key).asLong();
        } catch (Exception ignore) {
            return null;
        }
    }

    private Long countActions(Long contentId, Integer contentType, Integer actionType) {
        if (contentId == null || contentType == null || actionType == null) {
            return 0L;
        }
        Number count = userActionMapper.selectCount(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentId, contentId)
                .eq(UserAction::getContentType, contentType)
                .eq(UserAction::getAction, actionType));
        return count == null ? 0L : count.longValue();
    }

    private Long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    private Integer valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    @Data
    public static class ContentStatsVO {
        private Long contentId;
        private Integer contentType;
        private String title;
        private String coverUrl;
        private Integer status;
        private LocalDateTime createTime;
        private Long viewCount;
        private Long likeCount;
        private Long dislikeCount;
        private Long collectCount;
        private Long followCount;
        private Long commentCount;
    }

    @Data
    public static class SubItemStatsVO {
        private Long id;
        private Integer no;
        private String title;
        private Integer status;
        private LocalDateTime publishTime;
        private Long viewCount;
        private Long favoriteCount;
    }

    @Data
    public static class SubItemTrendVO {
        private List<String> dates = Collections.emptyList();
        private List<SubItemTrendSeriesVO> series = Collections.emptyList();
    }

    @Data
    public static class SubItemTrendSeriesVO {
        private Long id;
        private Integer no;
        private String title;
        private List<Long> viewCounts = Collections.emptyList();
        private List<Long> favoriteCounts = Collections.emptyList();
    }

    @Data
    private static class SubItemMeta {
        private final Long id;
        private final Integer no;
        private final String title;
    }
}
