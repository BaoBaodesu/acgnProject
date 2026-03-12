package com.acgn.service.impl.history;

import com.acgn.dto.history.HistoryGroupDTO;
import com.acgn.dto.history.HistoryPageDTO;
import com.acgn.dto.history.HistoryRecordDTO;
import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.ContentStats;
import com.acgn.entity.UserWatchEvent;
import com.acgn.entity.UserWatchState;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.UserWatchMapper;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {

    private static final String PAUSE_KEY_PREFIX = "history:paused:";

    private final UserWatchMapper userWatchMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public HistoryPageDTO getUserHistory(Long userId, String type, String keyword, int page, int size, boolean includeSubscribe) {
        Integer contentType = mapTypeToContentType(type);
        int offset = (page - 1) * size;

        List<HistoryRecordRaw> rawList = userWatchMapper.selectHistoryPage(userId, contentType, keyword, offset, size);
        long total = userWatchMapper.countHistory(userId, contentType, keyword);

        List<HistoryRecordDTO> records = new ArrayList<>();
        for (HistoryRecordRaw raw : rawList) {
            HistoryRecordDTO dto = new HistoryRecordDTO();
            dto.setHistoryId(raw.getContentId());
            dto.setContentId(raw.getContentId());
            dto.setContentType(raw.getContentType());
            dto.setLastViewedAt(raw.getViewAt());
            dto.setProgressValue(raw.getProgress() == null ? null : raw.getProgress().longValue());

            JsonNode extra = null;
            if (StringUtils.hasText(raw.getExtra())) {
                try {
                    extra = objectMapper.readTree(raw.getExtra());
                    dto.setMedia(asText(extra, "media"));
                    dto.setEpisodeId(asLong(extra, "episodeId"));
                    Integer episodeNo = asInteger(extra, "episodeNo");
                    if (episodeNo == null) {
                        episodeNo = asInteger(extra, "epNo");
                    }
                    dto.setEpisodeNo(episodeNo);
                    dto.setEpisodeTitle(asText(extra, "episodeTitle"));

                    dto.setChapterId(asLong(extra, "chapterId"));
                    dto.setChapterIndex(asInteger(extra, "chapterIndex"));
                    dto.setChapterTitle(asText(extra, "chapterTitle"));

                    dto.setPageNo(asInteger(extra, "pageNo"));
                    dto.setTotalPages(asInteger(extra, "totalPages"));
                } catch (IOException ignored) {
                }
            }

            String title = raw.getTitle();
            if (!StringUtils.hasText(title)) {
                title = firstText(extra, "title", "contentTitle", "snapshotTitle", "name");
            }
            if (!StringUtils.hasText(title)) {
                title = "内容已下架";
            }
            dto.setTitle(title);

            String coverUrl = raw.getCoverUrl();
            if (!StringUtils.hasText(coverUrl)) {
                coverUrl = firstText(extra, "coverUrl", "cover", "contentCover", "snapshotCoverUrl");
            }
            dto.setCoverUrl(coverUrl);

            records.add(dto);
        }

        // 去重：同一天内，同一内容/同一集只保留最新一条记录
        Map<String, HistoryRecordDTO> uniqueByKey = new LinkedHashMap<>();
        for (HistoryRecordDTO record : records) {
            String key = buildDedupKey(record);
            if (!uniqueByKey.containsKey(key)) {
                uniqueByKey.put(key, record);
            }
        }

        List<HistoryRecordDTO> uniqueRecords = new ArrayList<>(uniqueByKey.values());

        Map<LocalDate, List<HistoryRecordDTO>> grouped = uniqueRecords.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getLastViewedAt().toLocalDate(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<HistoryGroupDTO> groups = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        for (Map.Entry<LocalDate, List<HistoryRecordDTO>> entry : grouped.entrySet()) {
            LocalDate date = entry.getKey();
            HistoryGroupDTO group = new HistoryGroupDTO();
            group.setDate(date);
            if (date.equals(today)) {
                group.setDisplayLabel("今天");
            } else if (date.equals(yesterday)) {
                group.setDisplayLabel("昨天");
            } else {
                group.setDisplayLabel(date.toString());
            }
            group.setItems(entry.getValue());
            groups.add(group);
        }

        HistoryPageDTO pageDTO = new HistoryPageDTO();
        pageDTO.setGroups(groups);
        pageDTO.setPage(page);
        pageDTO.setSize(size);
        pageDTO.setTotal(total);
        pageDTO.setHasMore((long) page * size < total);
        return pageDTO;
    }

    @Override
    public void clearHistory(Long userId) {
        userWatchMapper.clearState(userId, null);
    }

    @Override
    public void removeHistoryItem(Long userId, Long contentId, Integer contentType) {
        int unitType = 0;
        long unitId = 0L;
        userWatchMapper.deleteStateOne(userId, contentType, contentId, unitType, unitId);
    }

    @Override
    public boolean isPaused(Long userId) {
        try {
            String val = redisTemplate.opsForValue().get(PAUSE_KEY_PREFIX + userId);
            return "1".equals(val);
        } catch (RedisConnectionFailureException e) {
            return false;
        }
    }

    @Override
    public void setPaused(Long userId, boolean paused) {
        try {
            String key = PAUSE_KEY_PREFIX + userId;
            if (paused) {
                redisTemplate.opsForValue().set(key, "1");
            } else {
                redisTemplate.delete(key);
            }
        } catch (RedisConnectionFailureException ignored) {
        }
    }

    @Override
    public void recordView(Long userId, Long contentId, Integer contentType, long progressValue, Map<String, Object> extra) {
        if (isPaused(userId)) {
            return;
        }
        if (contentId == null || contentType == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        int unitType = 0;
        long unitId = 0L;
        int progress = Math.toIntExact(progressValue);
        int played = 0;
        int source = 1;
        String extraJson = null;

        if (extra != null && !extra.isEmpty()) {
            try {
                extraJson = objectMapper.writeValueAsString(extra);
            } catch (IOException ignored) {
            }
        }

        UserWatchEvent event = new UserWatchEvent();
        event.setId(IdWorker.getId());
        event.setUid(userId);
        event.setContentId(contentId);
        event.setContentType(contentType);
        event.setUnitType(unitType);
        event.setUnitId(unitId);
        event.setViewAt(now);
        event.setProgress(progress);
        event.setPlayed(played);
        event.setSource(source);
        event.setExtra(extraJson);
        event.setIsDeleted(0);
        event.setCreatedAt(now);
        userWatchMapper.insertEvent(event);

        UserWatchState state = new UserWatchState();
        state.setUid(userId);
        state.setContentId(contentId);
        state.setContentType(contentType);
        state.setUnitType(unitType);
        state.setUnitId(unitId);
        state.setLastViewAt(now);
        state.setLastProgress(progress);
        state.setTotalPlayed(played);
        state.setWatchCount(1);
        userWatchMapper.upsertState(state);

        // 游戏(5)的观看数由门户 POST /game/:id/view 统一增加，此处不再累加避免重复
        if (contentType != null && contentType != 5) {
            incrementContentViewCount(contentId, contentType);
        }
    }

    /**
     * 构造用于历史记录去重的 key，同一内容/同一集认为是同一条记录。
     */
    private String buildDedupKey(HistoryRecordDTO dto) {
        StringBuilder key = new StringBuilder();
        key.append(dto.getContentType() == null ? 0 : dto.getContentType())
                .append('#')
                .append(dto.getContentId() == null ? 0L : dto.getContentId());

        if (dto.getEpisodeId() != null) {
            key.append("#epId:").append(dto.getEpisodeId());
        } else if (dto.getEpisodeNo() != null) {
            key.append("#epNo:").append(dto.getEpisodeNo());
        } else if (dto.getChapterId() != null) {
            key.append("#chId:").append(dto.getChapterId());
        } else if (dto.getPageNo() != null) {
            key.append("#page:").append(dto.getPageNo());
        }

        return key.toString();
    }

    private void incrementContentViewCount(Long contentId, Integer contentType) {
        if (contentId == null || contentType == null) {
            return;
        }
        UpdateWrapper<ContentStats> update = new UpdateWrapper<>();
        update.eq("content_id", contentId).eq("content_type", contentType)
                .setSql("view_count = IFNULL(view_count,0) + 1");
        int rows = contentStatsMapper.update(null, update);
        if (rows == 0) {
            ContentStats stats = new ContentStats();
            stats.setContentId(contentId);
            stats.setContentType(contentType);
            stats.setViewCount(1L);
            contentStatsMapper.insert(stats);
        }
    }

    private Integer mapTypeToContentType(String type) {
        if (!StringUtils.hasText(type) || "all".equals(type)) {
            return null;
        }
        switch (type) {
            case "anime":
                return 1;
            case "comic":
                return 3;
            case "novel":
                return 4;
            case "game":
                return 5;
            case "music":
                // 音乐目前按专辑维度记录历史，专辑在 content 表中的类型为 ALBUM(7)
                return 7;
            default:
                return null;
        }
    }

    private String asText(JsonNode node, String field) {
        if (node == null || node.get(field) == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value.isNull() ? null : value.asText();
    }

    private Long asLong(JsonNode node, String field) {
        if (node == null || node.get(field) == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value.isNumber() ? value.asLong() : null;
    }

    private Integer asInteger(JsonNode node, String field) {
        if (node == null || node.get(field) == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value.isNumber() ? value.asInt() : null;
    }

    private String firstText(JsonNode node, String... fields) {
        if (node == null || fields == null) {
            return null;
        }
        for (String field : fields) {
            String value = asText(node, field);
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

}
