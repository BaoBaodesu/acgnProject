package com.acgn.scheduled;

import com.acgn.entity.ComicChapter;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.VideoEpisode;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.notify.ComicUpdateNotifyService;
import com.acgn.service.notify.NovelUpdateNotifyService;
import com.acgn.service.video.VideoEpisodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ContentScheduledPublishTask {

    private final VideoEpisodeMapper videoEpisodeMapper;
    private final VideoEpisodeService videoEpisodeService;
    private final ComicChapterMapper comicChapterMapper;
    private final NovelChapterMapper novelChapterMapper;
    private final AnimeUpdateNotifyService animeUpdateNotifyService;
    private final ComicUpdateNotifyService comicUpdateNotifyService;
    private final NovelUpdateNotifyService novelUpdateNotifyService;

    @Scheduled(cron = "0 * * * * ?")
    public void publishDueContent() {
        publishVideoEpisodes();
        publishComicChapters();
        publishNovelChapters();
    }

    private void publishVideoEpisodes() {
        List<VideoEpisode> list = videoEpisodeMapper.selectScheduledToPublish();
        if (list == null || list.isEmpty()) {
            return;
        }
        for (VideoEpisode ep : list) {
            try {
                ep.setStatus(1);
                ep.setScheduledPublishTime(null);
                if (ep.getNotified() == null || ep.getNotified() == 0) {
                    animeUpdateNotifyService.onEpisodePublished(ep, false);
                }
                ep.setNotified(1);
                videoEpisodeService.updateById(ep);
            } catch (Exception e) {
                log.warn("Scheduled publish for video episode failed: contentId={}, epNo={}", ep.getContentId(), ep.getEpNo(), e);
            }
        }
    }

    private void publishComicChapters() {
        List<ComicChapter> list = comicChapterMapper.selectScheduledToPublish();
        if (list == null || list.isEmpty()) {
            return;
        }
        for (ComicChapter ch : list) {
            try {
                ch.setStatus(1);
                ch.setScheduledPublishTime(null);
                if (ch.getNotified() == null || ch.getNotified() == 0) {
                    comicUpdateNotifyService.notifyChapterPublished(ch.getContentId(), ch.getChapterNo(), ch.getTitle());
                }
                ch.setNotified(1);
                comicChapterMapper.updateById(ch);
            } catch (Exception e) {
                log.warn("Scheduled publish for comic chapter failed: contentId={}, chapterNo={}", ch.getContentId(), ch.getChapterNo(), e);
            }
        }
    }

    private void publishNovelChapters() {
        List<NovelChapter> list = novelChapterMapper.selectScheduledToPublish();
        if (list == null || list.isEmpty()) {
            return;
        }
        for (NovelChapter ch : list) {
            try {
                if (ch.getNotified() == null || ch.getNotified() == 0) {
                    novelUpdateNotifyService.notifyChapterPublished(ch.getNovelId(), ch.getChapterIndex(), ch.getTitle());
                }
                novelChapterMapper.publishScheduledById(ch.getId());
            } catch (Exception e) {
                log.warn("Scheduled publish for novel chapter failed: novelId={}, chapterIndex={}", ch.getNovelId(), ch.getChapterIndex(), e);
            }
        }
    }
}
