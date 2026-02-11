package com.acgn.service.notify.impl;

import com.acgn.common.enums.NotifyBizType;
import com.acgn.common.enums.NotifyCategory;
import com.acgn.common.enums.NotifyTargetType;
import com.acgn.entity.Content;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.notify.NotificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ContentUpdateNotifyServiceImpl implements ContentUpdateNotifyService {

    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Override
    public void notifyContentUpdated(Integer contentType,
                                     Long contentId,
                                     String updateKey,
                                     String updateTitle,
                                     String route,
                                     Map<String, Object> extraPayload,
                                     boolean force) {
        if (contentType == null || contentId == null || !StringUtils.hasText(updateKey)) {
            return;
        }
        List<Long> subscribers = userActionMapper.selectSubscriberUids(contentType, contentId, 4);
        if (CollectionUtils.isEmpty(subscribers)) {
            return;
        }
        Content content = contentMapper.selectById(contentId);
        String contentTitle = content != null && StringUtils.hasText(content.getTitle()) ? content.getTitle() : "内容";

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("route", route);
        payload.put("contentType", contentType);
        payload.put("contentId", contentId);
        payload.put("subType", "EPISODE");
        payload.put("subId", updateKey);
        payload.put("updateKey", updateKey);
        if (!force) {
            payload.put("dedupKey", NotifyBizType.CONTENT_UPDATE.name() + ":" + contentType + ":" + contentId + ":" + updateKey);
        }
        payload.put("extra", extraPayload == null ? new LinkedHashMap<String, Object>() : extraPayload);

        NotifyEvent event = new NotifyEvent();
        event.setBizType(NotifyBizType.CONTENT_UPDATE.name());
        event.setTargetType(NotifyTargetType.CONTENT.getCode());
        event.setTargetId(contentId);
        event.setTitle(contentTitle + " 更新了");
        event.setContent("更新：" + updateTitle);
        event.setPayload(writePayload(payload));
        event.setLevel(0);

        notificationService.dispatchToUsers(event, new ArrayList<Long>(subscribers), NotifyCategory.CONTENT_UPDATE);
    }

    private String writePayload(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("notification payload invalid", e);
        }
    }
}
