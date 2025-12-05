package com.acgn.service.game;

import com.acgn.dto.game.GameNewsDetailVO;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.dto.game.GameNewsQuery;
import com.acgn.dto.game.GameNewsSearchQuery;
import com.acgn.dto.game.PageResult;
import java.util.List;

public interface GameNewsService {

    PageResult<GameNewsItemVO> pageNews(GameNewsQuery query);

    List<GameNewsItemVO> listTopNews(String category);

    List<GameNewsItemVO> listHotNews(GameNewsQuery query);

    GameNewsDetailVO getNewsDetail(Long id);

    PageResult<GameNewsItemVO> searchNews(GameNewsSearchQuery query);

    List<GameNewsItemVO> listGameNews(Long gameId);
}
