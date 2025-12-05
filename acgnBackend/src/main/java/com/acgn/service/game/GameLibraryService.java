package com.acgn.service.game;

import com.acgn.dto.game.MyGameItemVO;
import com.acgn.dto.game.MyGameQuery;
import com.acgn.dto.game.PageResult;

public interface GameLibraryService {

    PageResult<MyGameItemVO> pageMyGames(Long userId, MyGameQuery query);

    void updateGameStatus(Long userId, Long gameId, String status);

    void toggleFavorite(Long userId, Long gameId, boolean favorite);

    void removeFromLibrary(Long userId, Long gameId);
}
