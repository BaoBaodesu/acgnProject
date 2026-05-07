package com.acgn.service.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ContentCacheInvalidationService {

    private final PortalCacheService portalCacheService;

    public void evictHome() {
        portalCacheService.evictByPrefix(PortalCacheKey.HOME_PREFIX);
    }

    public void evictAnime(Long contentId) {
        if (contentId != null) {
            portalCacheService.evict(
                    PortalCacheKey.animeDetail(contentId),
                    PortalCacheKey.animeEpisodes(contentId)
            );
        }
        evictHome();
    }

    public void evictComic(Long contentId) {
        if (contentId != null) {
            portalCacheService.evict(PortalCacheKey.comicDetail(contentId));
        }
        evictHome();
    }

    public void evictNovel(Long contentId) {
        if (contentId != null) {
            portalCacheService.evict(
                    PortalCacheKey.novelDetail(contentId),
                    PortalCacheKey.novelChapters(contentId)
            );
        }
        evictHome();
    }

    public void evictGame(Long contentId) {
        if (contentId != null) {
            portalCacheService.evict(PortalCacheKey.gameDetail(contentId));
        }
        evictHome();
    }

    public void evictGameNews(Long contentId) {
        if (contentId != null) {
            portalCacheService.evict(PortalCacheKey.gameNewsDetail(contentId));
        }
        evictHome();
    }
}
