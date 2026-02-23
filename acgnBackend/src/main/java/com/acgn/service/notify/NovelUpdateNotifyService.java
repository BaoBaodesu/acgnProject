package com.acgn.service.notify;

public interface NovelUpdateNotifyService {
    void notifyChapterPublished(Long novelId, Integer chapterIndex, String chapterTitle);
}
