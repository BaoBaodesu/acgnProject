package com.acgn.service.notify.impl;

import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.notify.NovelUpdateNotifyService;
import com.acgn.service.notify.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NovelUpdateNotifyServiceImpl implements NovelUpdateNotifyService {

    private static final int CONTENT_TYPE_NOVEL = 3;

    private final NotificationService notificationService;
    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;

    @Override
    public void notifyChapterPublished(Long novelId, Integer chapterIndex, String chapterTitle) {
        List<Long> subscribers = userActionMapper.selectUidsBySubscribe(novelId, CONTENT_TYPE_NOVEL);
        if (subscribers == null || subscribers.isEmpty()) {
            return;
        }
        Content content = contentMapper.selectById(novelId);
        String contentTitle = content != null ? content.getTitle() : "未知小说";
        String payload = String.format("{\"contentType\":%d,\"contentId\":%d,\"chapterIndex\":%d}",
                CONTENT_TYPE_NOVEL, novelId, chapterIndex);
        String unitDesc = "第" + chapterIndex + "章 " + (chapterTitle != null ? chapterTitle : "");
        notificationService.sendContentUpdate(subscribers, CONTENT_TYPE_NOVEL, novelId, contentTitle, unitDesc, payload);
    }
}
