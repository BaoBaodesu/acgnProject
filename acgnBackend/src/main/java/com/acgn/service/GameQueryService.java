package com.acgn.service;

import com.acgn.dto.GameBriefVO;
import com.acgn.dto.GameDetailVO;
import com.acgn.dto.GamePlatformGameQuery;
import com.acgn.dto.GameSearchQuery;
import com.acgn.dto.PageResult;
import java.util.List;

public interface GameQueryService {

    PageResult<GameBriefVO> searchGames(GameSearchQuery query);

    List<GameBriefVO> listPopularGames(int limit);

    List<GameBriefVO> listUpcomingGames(int limit);

    List<GameBriefVO> listRecentGames(int limit);

    GameDetailVO getGameDetail(Long gameId);

    List<GameBriefVO> listPlatformGames(String platformCode, String mode, GamePlatformGameQuery query);
}
