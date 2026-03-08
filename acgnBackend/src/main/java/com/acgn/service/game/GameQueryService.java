package com.acgn.service.game;

import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.game.GameSearchQuery;
import java.util.List;

public interface GameQueryService {

    PageResult<GameBriefVO> searchGames(GameSearchQuery query);

    List<GameBriefVO> listPopularGames(int limit);

    /** 仅返回管理端勾选「显示到横幅」的游戏，按后选在前排序，最多 limit 条 */
    List<GameBriefVO> listBannerGames(int limit);

    List<GameBriefVO> listUpcomingGames(int limit);

    List<GameBriefVO> listRecentGames(int limit);

    GameDetailVO getGameDetail(Long gameId);

    /** 记录游戏详情页观看（不鉴权，用于观看数统计） */
    void recordGameView(Long gameId);
}
