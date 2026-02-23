package com.acgn.service.notify.impl;

import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.notify.ComicUpdateNotifyService;
import com.acgn.service.notify.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ComicUpdateNotifyServiceImpl implements ComicUpdateNotifyService {

    private static final int CONTENT_TYPE_COMIC = 2;

    private final NotificationService notificationService;
    private final UserActionMapper userActionMapper;
    private final ContentMapper contentMapper;

    @Override
    public void notifyChapterPublished(Long comicContentId, Integer chapterNo, String chapterTitle) {
        List<Long> subscribers = userActionMapper.selectUidsBySubscribe(comicContentId, CONTENT_TYPE_COMIC);
        if (subscribers == null || subscribers.isEmpty()) {
            return;
        }
        Content content = contentMapper.selectById(comicContentId);
        String contentTitle = content != null ? content.getTitle() : "未知漫画";
        String payload = String.format("{\"contentType\":%d,\"contentId\":%d,\"chapterNo\":%d}",
                CONTENT_TYPE_COMIC, comicContentId, chapterNo);
        String unitDesc = "第" + chapterNo + "章 " + (chapterTitle != null ? chapterTitle : "");
        notificationService.sendContentUpdate(subscribers, CONTENT_TYPE_COMIC, comicContentId, contentTitle, unitDesc, payload);
    }
}
