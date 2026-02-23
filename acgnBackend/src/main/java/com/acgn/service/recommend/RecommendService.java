package com.acgn.service.recommend;

import java.util.List;

public interface RecommendService {

    List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots);

    List<RecommendItemVO> getHotSection(String contentType, String sectionKey, Long configId, int slots);

    List<RecommendItemVO> getRelatedAnime(Long animeId, Long userId, int limit);

    List<RecommendItemVO> getRelatedComic(Long comicId, Long userId, int limit);

    List<RecommendItemVO> getRelatedNovel(Long novelId, Long userId, int limit);

    List<RecommendItemVO> getRelatedGame(Long gameId, Long userId, int limit);
}
