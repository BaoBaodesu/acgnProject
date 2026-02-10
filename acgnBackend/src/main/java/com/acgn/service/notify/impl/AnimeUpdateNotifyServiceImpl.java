package com.acgn.service.notify.impl;

import com.acgn.common.ContentType;
import com.acgn.common.enums.NotifyBizType;
import com.acgn.common.enums.NotifyCategory;
import com.acgn.common.enums.NotifyTargetType;
import com.acgn.entity.Content;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.notify.NotificationService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnimeUpdateNotifyServiceImpl implements AnimeUpdateNotifyService {

    private static final ZoneId DEFAULT_ZONE_ID = ZoneId.systemDefault();
    private static final int ANIME_TYPE = ContentType.ANIME.getCode();

    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Override
    public void onEpisodePublished(VideoEpisode episode, boolean force) {
        if (episode == null || episode.getContentId() == null || episode.getEpNo() == null) {
            return;
        }
        Long animeId = episode.getContentId();
        int epNo = episode.getEpNo();
        if (epNo <= 0) {
            return;
        }

        Content anime = contentMapper.selectById(animeId);
        String animeTitle = anime != null && StringUtils.hasText(anime.getTitle()) ? anime.getTitle() : "番剧";

        List<UserAction> follows = userActionMapper.selectList(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getContentId, animeId)
                .eq(UserAction::getContentType, ANIME_TYPE)
                .eq(UserAction::getAction, UserActionType.SUBSCRIBE.getCode()));

        if (follows == null || follows.isEmpty()) {
            return;
        }

        for (UserAction follow : follows) {
            if (follow == null || follow.getUid() == null) {
                continue;
            }
            Map<String, Object> followExtra = parseExtra(follow.getExtra());
            int lastNotifiedEpNo = parseLastNotifiedEpNo(followExtra);
            boolean notifyEnabled = parseNotifyEnabled(followExtra);
            if (!force && (!notifyEnabled || lastNotifiedEpNo >= epNo)) {
                continue;
            }

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("contentType", ANIME_TYPE);
            payload.put("contentId", animeId);
            payload.put("epNo", epNo);
            payload.put("epTitle", episode.getTitle());
            payload.put("publishTime", formatTime(episode.getPublishTime()));

            notificationService.createAndDispatch(
                    NotifyBizType.CONTENT_UPDATE,
                    null,
                    NotifyTargetType.CONTENT,
                    animeId,
                    NotifyCategory.CONTENT_UPDATE,
                    animeTitle + " 更新了",
                    animeTitle + " 第" + epNo + "集 更新了",
                    payload,
                    java.util.Collections.singletonList(follow.getUid())
            );

            if (!force) {
                followExtra.put("notifyEnabled", true);
                followExtra.put("lastNotifiedEpNo", epNo);
                follow.setExtra(writeExtra(followExtra));
                userActionMapper.updateById(follow);
            }
        }
    }

    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return Date.from(time.atZone(DEFAULT_ZONE_ID).toInstant()).toString();
    }

    private Map<String, Object> parseExtra(String extra) {
        if (!StringUtils.hasText(extra)) {
            return new LinkedHashMap<String, Object>();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(extra, new TypeReference<Map<String, Object>>() {});
            return parsed != null ? new LinkedHashMap<String, Object>(parsed) : new LinkedHashMap<String, Object>();
        } catch (Exception e) {
            return new LinkedHashMap<String, Object>();
        }
    }

    private String writeExtra(Map<String, Object> extra) {
        try {
            return objectMapper.writeValueAsString(extra);
        } catch (Exception e) {
            return "{\"notifyEnabled\":true}";
        }
    }

    private int parseLastNotifiedEpNo(Map<String, Object> extra) {
        if (extra == null) {
            return 0;
        }
        Object value = extra.get("lastNotifiedEpNo");
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (Exception ignored) {
                return 0;
            }
        }
        return 0;
    }

    private boolean parseNotifyEnabled(Map<String, Object> extra) {
        if (extra == null || !extra.containsKey("notifyEnabled")) {
            return true;
        }
        Object value = extra.get("notifyEnabled");
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        return true;
    }
}
