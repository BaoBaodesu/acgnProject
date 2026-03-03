package com.acgn.service.game;

import com.acgn.dto.game.news.GameNewsAdminQueryRequest;
import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.dto.game.news.GameNewsContentUpdateRequest;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsAdminDetailVO;
import com.acgn.vo.game.news.GameNewsAdminListItemVO;

public interface GameNewsAdminService {

    PageResponse<GameNewsAdminListItemVO> page(GameNewsAdminQueryRequest req);

    GameNewsAdminDetailVO detail(Long id);

    Long create(GameNewsAdminSaveRequest req);

    void update(GameNewsAdminSaveRequest req);

    void updateContent(Long id, GameNewsContentUpdateRequest req);

    void updateStatus(Long id, Integer status);

    void remove(Long id);
}
