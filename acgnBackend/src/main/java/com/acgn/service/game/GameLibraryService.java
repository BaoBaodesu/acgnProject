package com.acgn.service.game;

import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.MyGameQuery;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GamePlatformVO;
import java.util.List;

public interface GameLibraryService {

    PageResult<MyGameItemVO> pageMyGames(Long userId, MyGameQuery query);

    void updateGameStatus(Long userId, Long gameId, String status);

    void toggleFavorite(Long userId, Long gameId, boolean favorite);

    void removeFromLibrary(Long userId, Long gameId);

    List<GamePlatformVO> listUserPlatforms(Long userId);
}
