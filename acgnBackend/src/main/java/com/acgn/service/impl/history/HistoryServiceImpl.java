package com.acgn.service.impl.history;

import com.acgn.dto.history.HistoryGroupDTO;
import com.acgn.dto.history.HistoryPageDTO;
import com.acgn.dto.history.HistoryRecordDTO;
import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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
        List<Integer> actions = new ArrayList<>(Arrays.asList(1, 7));
        if (includeSubscribe) {
            actions.add(UserActionType.SUBSCRIBE.getCode());
        }

        List<HistoryRecordRaw> rawList = userActionMapper.selectHistoryPage(userId, contentType, keyword, actions, offset, size);
        long total = userActionMapper.countHistory(userId, contentType, keyword, actions);

        List<HistoryRecordDTO> records = new ArrayList<>();
        for (HistoryRecordRaw raw : rawList) {
            HistoryRecordDTO dto = new HistoryRecordDTO();
            dto.setHistoryId(raw.getId());
            dto.setContentId(raw.getContentId());
            dto.setContentType(raw.getContentType());
            dto.setLastViewedAt(raw.getCreatedAt());
            dto.setProgressValue(raw.getProgressValue());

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
        LambdaQueryWrapper<UserAction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAction::getUid, userId)
                .in(UserAction::getAction, Arrays.asList(1, 7));
        userActionMapper.delete(wrapper);
    }

    @Override
    public void removeHistoryItem(Long userId, Long historyId) {
        LambdaQueryWrapper<UserAction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAction::getUid, userId)
                .eq(UserAction::getId, historyId);
        userActionMapper.delete(wrapper);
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
        UserAction userAction = userActionMapper.selectOne(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUid, userId)
                .eq(UserAction::getContentId, contentId)
                .eq(UserAction::getContentType, contentType)
                .in(UserAction::getAction, Arrays.asList(1, 7))
                .orderByDesc(UserAction::getId)
                .last("LIMIT 1"));
        if (userAction == null) {
            userAction = new UserAction();
            userAction.setUid(userId);
            userAction.setContentId(contentId);
            userAction.setContentType(contentType);
            userAction.setAction(1);
        }
        userAction.setCreatedAt(LocalDateTime.now());
        userAction.setValue(progressValue);

        if (!CollectionUtils.isEmpty(extra)) {
            try {
                userAction.setExtra(objectMapper.writeValueAsString(extra));
            } catch (IOException ignored) {
            }
        }

        if (userAction.getId() == null) {
            userActionMapper.insert(userAction);
        } else {
            userActionMapper.updateById(userAction);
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
                return 6;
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
