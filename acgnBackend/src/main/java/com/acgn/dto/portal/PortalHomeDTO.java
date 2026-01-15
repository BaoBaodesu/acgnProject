package com.acgn.dto.portal;

import java.util.List;
import lombok.Data;

@Data
public class PortalHomeDTO {

    private List<CarouselItem> carouselItems;

    private TodayAlbum todayAlbum;

    private List<HomeContentItem> recommendList;

    private List<HomeContentItem> latestList;

    private List<HomeContentItem> animeList;

    private List<HomeContentItem> comicsList;

    private List<HomeContentItem> novelsList;

    private List<HomeGameItem> hotGames;

    private List<HomeGameItem> upcomingGames;

    private List<HomeNewsItem> gameNews;

    private List<HomeRankingItem> rankingList;

    private String fortune;

    private String date;

    private List<String> fortunePool;

    @Data
    public static class CarouselItem {
        private Long id;
        private String image;
        private String link;
        private String summary;
    }

    @Data
    public static class TodayAlbum {
        private Long id;
        private String title;
        private String type;
        private String cover;
    }

    @Data
    public static class HomeContentItem {
        private Long id;
        private String title;
        private String type;
        private String cover;
        private String link;
    }

    @Data
    public static class HomeGameItem {
        private Long id;
        private String title;
        private String type;
        private String cover;
        private String releaseDate;
        private String link;
    }

    @Data
    public static class HomeNewsItem {
        private Long id;
        private String title;
        private String date;
        private String link;
    }

    @Data
    public static class HomeRankingItem {
        private Long id;
        private String title;
    }
}
