package com.acgn.modules.game.admin.service;

import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.entity.GamePlatform;
import com.acgn.modules.game.admin.vo.GamePlatformOptionVO;

import java.util.List;

public interface GamePlatformAdminService {

    List<GamePlatformOptionVO> listAllEnabled();

    PageResult<GamePlatform> pagePlatform(String keyword, Integer pageNo, Integer pageSize);

    void createPlatform(GamePlatform platform);

    void updatePlatform(GamePlatform platform);

    void updateEnabled(Long id, Boolean enabled);

    void deleteLogic(Long id);
}
