package com.acgn.service;

import com.acgn.dto.GameAdminDetailVO;
import com.acgn.dto.GameAdminFormDTO;
import com.acgn.dto.GameAdminQuery;
import com.acgn.dto.GameAdminVO;
import com.acgn.entity.GamePlatform;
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
