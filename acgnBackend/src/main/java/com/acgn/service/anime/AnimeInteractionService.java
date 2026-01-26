package com.acgn.service.anime;

import com.acgn.dto.PageResult;
import com.acgn.dto.anime.AnimeInteractionStateDTO;
import com.acgn.dto.anime.MyFavoriteAnimeDTO;
import com.acgn.dto.anime.MyFollowAnimeDTO;

public interface AnimeInteractionService {

    boolean toggleLike(long uid, long contentId);

    boolean toggleDislike(long uid, long contentId);

    boolean toggleFavoriteSeries(long uid, long contentId);

    boolean toggleFollow(long uid, long contentId);

    boolean toggleFavoriteEpisode(long uid, long contentId, long episodeId, int epNo);

    void saveEpisodeProgress(long uid, long contentId, long episodeId, int epNo, long positionSeconds);

    AnimeInteractionStateDTO getInteractionState(long uid, long contentId);

    PageResult<MyFollowAnimeDTO> pageMyFollowAnime(long uid, int pageNo, int pageSize);

    PageResult<MyFavoriteAnimeDTO> pageMyFavoriteAnime(long uid, int pageNo, int pageSize);
}
