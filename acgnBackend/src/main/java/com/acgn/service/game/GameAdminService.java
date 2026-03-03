package com.acgn.service.game;

import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.baomidou.mybatisplus.core.metadata.IPage;

public interface GameAdminService {

    IPage<GameAdminVO> pageGames(GameAdminQuery query);

    GameAdminDetailVO getDetail(Long id);

    Long createGame(GameAdminFormDTO form);

    void updateGame(GameAdminFormDTO form);

    void updateStatus(Long id, Integer status);

    void deleteGame(Long id);
}
