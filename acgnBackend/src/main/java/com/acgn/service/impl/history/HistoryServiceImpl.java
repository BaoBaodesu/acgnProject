package com.acgn.service.impl.history;

import com.acgn.dto.history.HistoryGroupDTO;
import com.acgn.dto.history.HistoryPageDTO;
import com.acgn.dto.history.HistoryRecordDTO;
import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.UserWatchEvent;
import com.acgn.entity.UserWatchState;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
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

    private final UserActionMapper userActionMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public HistoryPageDTO getUserHistory(Long userId, String type, String keyword, int page, int size, boolean includeSubscribe) {
        Integer contentType = mapTypeToContentType(type);
        int offset = (page - 1) * size;

        List<HistoryRecordRaw> rawList = userActionMapper.selectHistoryPage(userId, contentType, keyword, offset, size);
        long total = userActionMapper.countHistory(userId, contentType, keyword);

        List<HistoryRecordDTO> records = new ArrayList<>();
        for (HistoryRecordRaw raw : rawList) {
            HistoryRecordDTO dto = new HistoryRecordDTO();
            dto.setHistoryId(raw.getContentId());
            dto.setContentId(raw.getContentId());
            dto.setContentType(raw.getContentType());
            dto.setLastViewedAt(raw.getViewAt());
            dto.setProgressValue(raw.getProgress() == null ? null : raw.getProgress().longValue());

            String title = raw.getTitle();
            if (!StringUtils.hasText(title)) {
                title = "内容已下架";
            }
            dto.setTitle(title);

            String coverUrl = raw.getCoverUrl();
            dto.setCoverUrl(coverUrl);

            records.add(dto);
        }

        Map<LocalDate, List<HistoryRecordDTO>> grouped = records.stream()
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
        userActionMapper.clearWatchState(userId, null);
        userActionMapper.softDeleteWatchEventAll(userId, null);
    }

    @Override
    public void removeHistoryItem(Long userId, Long contentId, Integer contentType) {
        int unitType = 0;
        long unitId = 0L;
        userActionMapper.deleteWatchStateOne(userId, contentType, contentId, unitType, unitId);
        userActionMapper.softDeleteWatchEventByState(userId, contentType, contentId, unitType, unitId);
    }

    @Override
    public boolean isPaused(Long userId) {
        String val = redisTemplate.opsForValue().get(PAUSE_KEY_PREFIX + userId);
        return "1".equals(val);
    }

    @Override
    public void setPaused(Long userId, boolean paused) {
        String key = PAUSE_KEY_PREFIX + userId;
        if (paused) {
            redisTemplate.opsForValue().set(key, "1");
        } else {
            redisTemplate.delete(key);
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
        userActionMapper.insertWatchEvent(event);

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
        userActionMapper.upsertWatchState(state);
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
                return 6;
            default:
                return null;
        }
    }

}
