package com.acgn.dto.home;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class HomePreviewResponse {

    private List<HomePreviewItem> carouselItems = new ArrayList<>();

    private HomePreviewItem todayAlbum;

    private String fortune;

    private String date;

    private List<HomePreviewItem> recommendList = new ArrayList<>();

    private List<HomePreviewItem> latestList = new ArrayList<>();

    private List<HomePreviewItem> animeList = new ArrayList<>();

    private List<HomePreviewItem> comicsList = new ArrayList<>();

    private List<HomePreviewItem> novelsList = new ArrayList<>();

    private List<HomePreviewItem> showGames = new ArrayList<>();

    private List<HomePreviewItem> gameNews = new ArrayList<>();

    private List<HomePreviewItem> rankingList = new ArrayList<>();
}
