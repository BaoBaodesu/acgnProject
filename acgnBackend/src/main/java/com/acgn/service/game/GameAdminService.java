package com.acgn.service.game;

import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.dto.game.GameBannerItemVO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

public interface GameAdminService {

    IPage<GameAdminVO> pageGames(GameAdminQuery query);

    GameAdminDetailVO getDetail(Long id);

    Long createGame(GameAdminFormDTO form);

    void updateGame(GameAdminFormDTO form);

    void updateStatus(Long id, Integer status);

    void deleteGame(Long id);

    /** 当前设为横幅的游戏列表，按设置时间升序（最早的在最前，用于移除时提示） */
    List<GameBannerItemVO> listBannerGamesForAdmin();

    /** 取消某游戏的横幅显示并删除横幅图 */
    void clearBanner(Long gameId);
}
