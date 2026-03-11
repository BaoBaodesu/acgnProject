package com.acgn.service.recommend;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface RecommendService {

    List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots);

    /**
     * 类型均衡的今日推荐：支持每类型最小数量与智能缩减。
     *
     * @param typeMinimums 各类型最小推荐数，key 为 anime/comic/novel/game，null 时使用默认 2,2,2,2
     */
    List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots, Map<String, Integer> typeMinimums);

    List<RecommendItemVO> getRecommendSection(Long userId, Long configId, int slots, Map<String, Integer> typeMinimums,
                                              Set<Long> excludeRecommendIds, Long recommendNonce);

    List<RecommendItemVO> getHotSection(String contentType, String sectionKey, Long configId, int slots);

    List<RecommendItemVO> getRelatedAnime(Long animeId, Long userId, int limit);

    List<RecommendItemVO> getRelatedComic(Long comicId, Long userId, int limit);

    List<RecommendItemVO> getRelatedNovel(Long novelId, Long userId, int limit);

    List<RecommendItemVO> getRelatedGame(Long gameId, Long userId, int limit);
}
