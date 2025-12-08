package com.acgn.service;

import com.acgn.dto.GameNewsDetailVO;
import com.acgn.dto.GameNewsItemVO;
import com.acgn.dto.GameNewsQuery;
import com.acgn.dto.GameNewsSearchQuery;
import com.acgn.dto.PageResult;
import java.util.List;

public interface GameNewsService {

    PageResult<GameNewsItemVO> pageNews(GameNewsQuery query);

    List<GameNewsItemVO> listTopNews(String category);

    List<GameNewsItemVO> listHotNews(GameNewsQuery query);

    GameNewsDetailVO getNewsDetail(Long id);

    PageResult<GameNewsItemVO> searchNews(GameNewsSearchQuery query);

    List<GameNewsItemVO> listGameNews(Long gameId);
}
