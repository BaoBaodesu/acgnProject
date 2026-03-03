package com.acgn.service.notify;

import com.acgn.common.enums.NotifyBizType;
import com.acgn.common.enums.NotifyCategory;
import com.acgn.common.enums.NotifyTargetType;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.service.notify.dto.NotifyDTO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface NotificationService {

    Long createAndDispatch(NotifyBizType bizType,
                           Long actorUid,
                           NotifyTargetType targetType,
                           Long targetId,
                           NotifyCategory category,
                           String title,
                           String content,
                           Map<String, Object> payload,
                           Collection<Long> receiverUids);

    Long dispatchToUsers(NotifyEvent event, List<Long> recipientUids, NotifyCategory category);

    List<NotifyDTO> queryUserNotifications(Long uid, Integer category, int page, int size);

    int countUserNotifications(Long uid, Integer category);

    int countUnread(Long uid);

    void markRead(Long uid, List<Long> inboxIds);

    void markAllRead(Long uid, Integer category);

    void sendCommentReply(Long actorUid, Long recipientUid,
                          Long replyCommentId, Long parentCommentId,
                          Integer targetType, Long targetId, Long contentId,
                          String replySnippet);

    void sendCommentLike(Long actorUid, Long commentOwnerId,
                         Long commentId, Integer targetType, Long targetId, Long contentId);

    void sendContentUpdate(java.util.List<Long> recipientUids,
                           Integer contentType, Long contentId,
                           String contentTitle, String unitDesc,
                           String payload);
}
