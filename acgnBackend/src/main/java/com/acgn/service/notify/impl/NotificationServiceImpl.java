package com.acgn.service.notify.impl;

import com.acgn.common.enums.NotifyBizType;
import com.acgn.common.enums.NotifyCategory;
import com.acgn.common.enums.NotifyTargetType;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.entity.notify.UserNotifyInbox;
import com.acgn.mapper.notify.NotifyEventMapper;
import com.acgn.mapper.notify.UserNotifyInboxMapper;
import com.acgn.service.notify.NotificationService;
import com.acgn.service.notify.NotifyRealtimeHub;
import com.acgn.service.notify.dto.NotifyDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final NotifyEventMapper notifyEventMapper;
    private final UserNotifyInboxMapper inboxMapper;
    private final NotifyRealtimeHub notifyRealtimeHub;

    @Transactional
    @Override
    public Long createAndDispatch(NotifyBizType bizType,
                                  Long actorUid,
                                  NotifyTargetType targetType,
                                  Long targetId,
                                  NotifyCategory category,
                                  String title,
                                  String content,
                                  Map<String, Object> payload,
                                  Collection<Long> receiverUids) {

        if (receiverUids == null || receiverUids.isEmpty()) {
            return null;
        }

        NotifyEvent event = new NotifyEvent();
        event.setBizType(bizType.name());
        event.setActorUid(actorUid);
        event.setTargetType(targetType.getCode());
        event.setTargetId(targetId);
        event.setTitle(title);
        event.setContent(content);
        event.setPayload(writePayload(payload));
        event.setLevel(0);
        event.setCreateTime(new Date());
        event.setUpdateTime(new Date());
        return dispatchToUsers(event, new ArrayList<Long>(receiverUids), category);
    }

    @Override
    @Transactional
    public Long dispatchToUsers(NotifyEvent event, List<Long> recipientUids, NotifyCategory category) {
        if (event == null || category == null || CollectionUtils.isEmpty(recipientUids)) {
            return null;
        }
        String dedupKey = parseDedupKey(event.getPayload());
        if (dedupKey != null) {
            NotifyEvent existing = notifyEventMapper.selectLatestByDedupKey(dedupKey);
            if (existing != null && existing.getId() != null) {
                return existing.getId();
            }
        }

        notifyEventMapper.insert(event);
        Set<Long> uniqueReceivers = recipientUids.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        if (uniqueReceivers.isEmpty()) {
            return event.getId();
        }

        List<UserNotifyInbox> list = new ArrayList<UserNotifyInbox>();
        for (Long uid : uniqueReceivers) {
            UserNotifyInbox inbox = new UserNotifyInbox();
            inbox.setNotifyId(event.getId());
            inbox.setUid(uid);
            inbox.setCategory(category.getCode());
            inbox.setIsRead(false);
            inbox.setIsArchived(false);
            inbox.setIsDeleted(false);
            inbox.setCreateTime(new Date());
            inbox.setUpdateTime(new Date());
            list.add(inbox);
        }
        inboxMapper.batchInsert(list);
        for (Long uid : uniqueReceivers) {
            notifyRealtimeHub.publish(uid, "NEW_NOTIFY", 1);
        }
        return event.getId();
    }

    @Override
    public List<NotifyDTO> queryUserNotifications(Long uid, Integer category, int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = Math.max(size, 1);
        int offset = (pageNo - 1) * pageSize;

        List<UserNotifyInbox> inboxList = inboxMapper.selectByUidAndCategory(uid, category, offset, pageSize);
        if (inboxList == null || inboxList.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> notifyIds = inboxList.stream()
                .map(UserNotifyInbox::getNotifyId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, NotifyEvent> eventMap = notifyIds.isEmpty()
                ? Collections.emptyMap()
                : notifyEventMapper.selectByIds(notifyIds).stream()
                .collect(Collectors.toMap(NotifyEvent::getId, it -> it));

        return inboxList.stream().map(inbox -> {
            NotifyDTO dto = new NotifyDTO();
            dto.setInboxId(inbox.getId());
            dto.setNotifyId(inbox.getNotifyId());
            dto.setCategory(inbox.getCategory());
            dto.setRead(Boolean.TRUE.equals(inbox.getIsRead()));
            dto.setCreateTime(inbox.getCreateTime());

            NotifyEvent event = eventMap.get(inbox.getNotifyId());
            if (event != null) {
                dto.setBizType(event.getBizType());
                dto.setActorUid(event.getActorUid());
                dto.setTargetType(event.getTargetType());
                dto.setTargetId(event.getTargetId());
                dto.setTitle(event.getTitle());
                dto.setContent(event.getContent());
                dto.setPayload(event.getPayload());
            }
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public int countUserNotifications(Long uid, Integer category) {
        return inboxMapper.countByUidAndCategory(uid, category);
    }

    @Override
    public int countUnread(Long uid) {
        return inboxMapper.countUnreadByUid(uid);
    }

    @Override
    public void markRead(Long uid, List<Long> inboxIds) {
        if (inboxIds == null || inboxIds.isEmpty()) {
            return;
        }
        inboxMapper.markRead(uid, inboxIds);
        notifyRealtimeHub.publish(uid, "UNREAD_REFRESH", 0);
    }

    @Override
    public void markAllRead(Long uid, Integer category) {
        inboxMapper.markAllRead(uid, category);
        notifyRealtimeHub.publish(uid, "UNREAD_REFRESH", 0);
    }

    private String writePayload(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid notification payload", e);
        }
    }

    private String parseDedupKey(String payload) {
        if (payload == null) {
            return null;
        }
        try {
            Map<String, Object> value = OBJECT_MAPPER.readValue(payload, new TypeReference<Map<String, Object>>() {});
            Object dedupKey = value.get("dedupKey");
            return dedupKey == null ? null : String.valueOf(dedupKey);
        } catch (Exception ex) {
            return null;
        }
    }
}
