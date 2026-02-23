package com.acgn.service.notify;

public interface ComicUpdateNotifyService {
    void notifyChapterPublished(Long comicContentId, Integer chapterNo, String chapterTitle);
}
