package com.acgn.service.cache;

public final class PortalCacheKey {

    private PortalCacheKey() {
    }

    public static final String HOME_PREFIX = "home:";
    public static final String HOME_BASE_PREFIX = "home:base:";

    public static final String ANIME_DETAIL_PREFIX = "detail:anime:";
    public static final String ANIME_EPISODES_PREFIX = "detail:anime:episodes:";
    public static final String COMIC_DETAIL_PREFIX = "detail:comic:";
    public static final String NOVEL_DETAIL_PREFIX = "detail:novel:";
    public static final String NOVEL_CHAPTERS_PREFIX = "detail:novel:chapters:";
    public static final String GAME_DETAIL_PREFIX = "detail:game:";
    public static final String GAME_NEWS_DETAIL_PREFIX = "detail:gamenews:";

    public static String homeBase(Long configId) {
        return HOME_BASE_PREFIX + configId;
    }

    public static String animeDetail(Long id) {
        return ANIME_DETAIL_PREFIX + id;
    }

    public static String animeEpisodes(Long id) {
        return ANIME_EPISODES_PREFIX + id;
    }

    public static String comicDetail(Long id) {
        return COMIC_DETAIL_PREFIX + id;
    }

    public static String novelDetail(Long id) {
        return NOVEL_DETAIL_PREFIX + id;
    }

    public static String novelChapters(Long id) {
        return NOVEL_CHAPTERS_PREFIX + id;
    }

    public static String gameDetail(Long id) {
        return GAME_DETAIL_PREFIX + id;
    }

    public static String gameNewsDetail(Long id) {
        return GAME_NEWS_DETAIL_PREFIX + id;
    }
}
