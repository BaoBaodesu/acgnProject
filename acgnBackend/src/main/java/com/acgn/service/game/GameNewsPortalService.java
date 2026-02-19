package com.acgn.service.game;

import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsPortalDetailVO;
import com.acgn.vo.game.news.GameNewsPortalListItemVO;
import java.util.List;

public interface GameNewsPortalService {

    PageResponse<GameNewsPortalListItemVO> page(int page, int size, String keyword);

    GameNewsPortalDetailVO detail(Long id);

    List<GameNewsPortalListItemVO> topN(int limit);
}
