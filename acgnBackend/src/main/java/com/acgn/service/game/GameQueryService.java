package com.acgn.service.game;

import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.game.GamePlatformGameQuery;
import com.acgn.dto.game.GameSearchQuery;
import com.acgn.dto.game.PageResult;
import java.util.List;

public interface GameQueryService {

    PageResult<GameBriefVO> searchGames(GameSearchQuery query);

    List<GameBriefVO> listPopularGames(int limit);

    List<GameBriefVO> listUpcomingGames(int limit);

    List<GameBriefVO> listRecentGames(int limit);

    GameDetailVO getGameDetail(Long gameId);

    List<GameBriefVO> listPlatformGames(String platformCode, String mode, GamePlatformGameQuery query);
}
