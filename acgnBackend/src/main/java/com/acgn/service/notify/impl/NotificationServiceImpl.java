package com.acgn.service.notify.impl;

import com.acgn.common.enums.BizType;
import com.acgn.common.enums.NotifyBizType;
import com.acgn.common.enums.NotifyCategory;
import com.acgn.common.enums.NotifyTargetType;
import com.acgn.common.notify.SseEmitterManager;
import com.acgn.entity.User;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.entity.notify.UserNotifyInbox;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.notify.NotifyEventMapper;
import com.acgn.mapper.notify.UserNotifyInboxMapper;
import com.acgn.service.notify.NotificationService;
import com.acgn.service.notify.dto.NotifyDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final SseEmitterManager sseEmitterManager;
    private final UserMapper userMapper;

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
        event.setAggregateCount(1);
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
            NotifyEvent existing = notifyEventMapper.selectByDedupKey(dedupKey);
            if (existing != null && existing.getId() != null) {
                return existing.getId();
            }
            event.setDedupKey(dedupKey);
        }

        if (event.getAggregateCount() == null) {
            event.setAggregateCount(1);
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
            sseEmitterManager.pushUnread(uid, countUnread(uid));
        }
        return event.getId();
    }

    @Override
    public List<NotifyDTO> queryUserNotifications(Long uid, Integer category, int page, int size) {
        materializeGlobalAnnouncements(uid);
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
                dto.setLevel(event.getLevel());
                dto.setAggregateCount(event.getAggregateCount());
            }
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public int countUserNotifications(Long uid, Integer category) {
        materializeGlobalAnnouncements(uid);
        return inboxMapper.countByUidAndCategory(uid, category);
    }

    @Override
    public int countUnread(Long uid) {
        materializeGlobalAnnouncements(uid);
        return inboxMapper.countUnreadByUid(uid);
    }

    @Override
    public void markRead(Long uid, List<Long> inboxIds) {
        if (inboxIds == null || inboxIds.isEmpty()) {
            return;
        }
        inboxMapper.markRead(uid, inboxIds);
        sseEmitterManager.pushUnread(uid, countUnread(uid));
    }

    @Override
    public void markAllRead(Long uid, Integer category) {
        materializeGlobalAnnouncements(uid);
        inboxMapper.markAllRead(uid, category);
        sseEmitterManager.pushUnread(uid, countUnread(uid));
    }

    @Override
    @Async("notifyExecutor")
    public void sendCommentReply(Long actorUid, Long recipientUid,
                                 Long replyCommentId, Long parentCommentId,
                                 Integer targetType, Long targetId, Long contentId,
                                 String replySnippet) {
        if (actorUid == null || recipientUid == null || Objects.equals(actorUid, recipientUid)) {
            return;
        }
        String snippet = replySnippet != null && replySnippet.length() > 50
                ? replySnippet.substring(0, 50) + "…"
                : replySnippet;

        NotifyEvent event = new NotifyEvent();
        event.setBizType(BizType.COMMENT_REPLY);
        event.setActorUid(actorUid);
        event.setTargetType(2);
        event.setTargetId(replyCommentId);
        event.setTitle("有人回复了你的评论");
        event.setContent(snippet == null ? "" : snippet);
        event.setLevel(0);
        event.setAggregateCount(1);
        long cid = contentId != null ? contentId : targetId;
        String payload = String.format("{\"replyCommentId\":%d,\"parentCommentId\":%d,\"targetType\":%d,\"targetId\":%d,\"contentId\":%d}",
                replyCommentId, parentCommentId, targetType, targetId, cid);
        event.setPayload(payload);
        notifyEventMapper.insert(event);
        writeInbox(event, recipientUid, NotifyCategory.INTERACTION);
    }

    @Override
    @Async("notifyExecutor")
    public void sendCommentLike(Long actorUid, Long commentOwnerId,
                                Long commentId, Integer targetType, Long targetId, Long contentId) {
        if (actorUid == null || commentOwnerId == null || Objects.equals(actorUid, commentOwnerId)) {
            return;
        }

        int hourBucket = LocalDateTime.now().getHour();
        String dedupKey = "COMMENT_LIKE_" + commentId + "_" + LocalDate.now() + "_" + hourBucket;

        NotifyEvent event = new NotifyEvent();
        event.setBizType(BizType.COMMENT_LIKE);
        event.setActorUid(actorUid);
        event.setTargetType(2);
        event.setTargetId(commentId);
        event.setTitle("有人赞了你的评论");
        event.setContent("");
        event.setLevel(0);
        event.setDedupKey(dedupKey);
        event.setAggregateCount(1);
        long cid = contentId != null ? contentId : targetId;
        String payload = String.format("{\"commentId\":%d,\"targetType\":%d,\"targetId\":%d,\"contentId\":%d}",
                commentId, targetType, targetId, cid);
        event.setPayload(payload);

        int rows = notifyEventMapper.upsertByDedupKey(event);
        NotifyEvent saved = notifyEventMapper.selectByDedupKey(dedupKey);
        if (saved == null) {
            return;
        }
        if (rows == 1) {
            writeInbox(saved, commentOwnerId, NotifyCategory.INTERACTION);
        } else {
            inboxMapper.updateInboxTitleByNotifyId(saved.getId(), commentOwnerId);
            sseEmitterManager.pushUnread(commentOwnerId, countUnread(commentOwnerId));
        }
    }

    @Override
    @Async("notifyExecutor")
    public void sendContentUpdate(List<Long> recipientUids,
                                  Integer contentType, Long contentId,
                                  String contentTitle, String unitDesc,
                                  String payload) {
        if (recipientUids == null || recipientUids.isEmpty()) {
            return;
        }

        NotifyEvent event = new NotifyEvent();
        event.setBizType(BizType.CONTENT_UPDATE);
        event.setActorUid(null);
        event.setTargetType(1);
        event.setTargetId(contentId);
        event.setTitle("《" + contentTitle + "》更新了");
        event.setContent(unitDesc);
        event.setLevel(0);
        event.setAggregateCount(1);
        event.setPayload(payload);
        notifyEventMapper.insert(event);

        int batchSize = 500;
        for (int i = 0; i < recipientUids.size(); i += batchSize) {
            List<Long> batch = recipientUids.subList(i, Math.min(i + batchSize, recipientUids.size()));
            List<UserNotifyInbox> inboxList = new ArrayList<UserNotifyInbox>();
            for (Long uid : batch) {
                UserNotifyInbox inbox = new UserNotifyInbox();
                inbox.setNotifyId(event.getId());
                inbox.setUid(uid);
                inbox.setCategory(NotifyCategory.CONTENT_UPDATE.getCode());
                inbox.setIsRead(false);
                inbox.setIsArchived(false);
                inbox.setIsDeleted(false);
                inboxList.add(inbox);
            }
            inboxMapper.batchInsert(inboxList);
            for (Long uid : batch) {
                sseEmitterManager.pushUnread(uid, countUnread(uid));
            }
        }
    }

    private void materializeGlobalAnnouncements(Long uid) {
        if (uid == null) {
            return;
        }
        User user = userMapper.selectById(uid);
        Date userCreateTime = user == null ? new Date() : user.getCreateTime();
        List<NotifyEvent> announceEvents = inboxMapper.selectGlobalAnnounceNotInInbox(uid, userCreateTime);
        if (announceEvents == null || announceEvents.isEmpty()) {
            return;
        }
        List<UserNotifyInbox> inboxList = new ArrayList<UserNotifyInbox>(announceEvents.size());
        for (NotifyEvent event : announceEvents) {
            if (event == null || event.getId() == null) {
                continue;
            }
            UserNotifyInbox inbox = new UserNotifyInbox();
            inbox.setNotifyId(event.getId());
            inbox.setUid(uid);
            inbox.setCategory(NotifyCategory.SYSTEM.getCode());
            inbox.setIsRead(false);
            inbox.setIsArchived(false);
            inbox.setIsDeleted(false);
            inboxList.add(inbox);
        }
        if (!inboxList.isEmpty()) {
            inboxMapper.batchInsert(inboxList);
        }
    }

    private void writeInbox(NotifyEvent event, Long recipientUid, NotifyCategory category) {
        UserNotifyInbox inbox = new UserNotifyInbox();
        inbox.setNotifyId(event.getId());
        inbox.setUid(recipientUid);
        inbox.setCategory(category.getCode());
        inbox.setIsRead(false);
        inbox.setIsArchived(false);
        inbox.setIsDeleted(false);
        inboxMapper.insert(inbox);
        sseEmitterManager.pushUnread(recipientUid, countUnread(recipientUid));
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
            Map<String, Object> value = OBJECT_MAPPER.readValue(payload, new TypeReference<Map<String, Object>>() {
            });
            Object dedupKey = value.get("dedupKey");
            return dedupKey == null ? null : String.valueOf(dedupKey);
        } catch (Exception ex) {
            return null;
        }
    }
}
