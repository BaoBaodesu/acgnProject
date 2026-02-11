package com.acgn.service.notify.impl;

import com.acgn.common.ContentType;
import com.acgn.entity.VideoEpisode;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.notify.ContentUpdateNotifyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnimeUpdateNotifyServiceImpl implements AnimeUpdateNotifyService {

    private final ContentUpdateNotifyService contentUpdateNotifyService;

    @Override
    public void onEpisodePublished(VideoEpisode episode, boolean force) {
        if (episode == null || episode.getContentId() == null || episode.getEpNo() == null || episode.getEpNo() <= 0) {
            return;
        }
        Map<String, Object> extra = new LinkedHashMap<String, Object>();
        extra.put("epNo", episode.getEpNo());
        extra.put("epTitle", episode.getTitle());
        contentUpdateNotifyService.notifyContentUpdated(
                ContentType.ANIME.getCode(),
                episode.getContentId(),
                "EP_" + episode.getEpNo(),
                "第" + episode.getEpNo() + "集",
                "/anime/" + episode.getContentId() + "?ep=" + episode.getEpNo(),
                extra,
                force
        );
    }
}
