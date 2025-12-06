package com.acgn.modules.game.admin.service;

import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.dto.GameAdminQueryDTO;
import com.acgn.modules.game.admin.dto.GameAdminSaveDTO;
import com.acgn.modules.game.admin.vo.GameAdminDetailVO;
import com.acgn.modules.game.admin.vo.GameAdminListVO;

public interface GameAdminService {

    PageResult<GameAdminListVO> pageGames(GameAdminQueryDTO queryDTO);

    GameAdminDetailVO getDetail(Long id);

    Long createGame(GameAdminSaveDTO dto);

    void updateGame(GameAdminSaveDTO dto);

    void updateStatus(Long id, Integer status);

    void deleteLogic(Long id);
}
