package com.acgn.service.game;

import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.entity.game.GamePlatform;
import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

public interface GameAdminService {

    IPage<GameAdminVO> pageGames(GameAdminQuery query);

    GameAdminDetailVO getDetail(Long id);

    Long createGame(GameAdminFormDTO form);

    void updateGame(GameAdminFormDTO form);

    void updateStatus(Long id, Integer status);

    void deleteGame(Long id);

    List<GamePlatform> listPlatforms();
}
