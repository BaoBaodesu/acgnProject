package com.acgn.service.notify;

import com.acgn.entity.VideoEpisode;

public interface AnimeUpdateNotifyService {

    void onEpisodePublished(VideoEpisode episode, boolean force);
}
