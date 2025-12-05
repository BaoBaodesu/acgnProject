package com.acgn.service.game;

import com.acgn.dto.game.GamePatchModQuery;
import com.acgn.dto.game.GamePatchModVO;
import com.acgn.dto.game.PageResult;
import java.util.List;

public interface GamePatchModService {

    PageResult<GamePatchModVO> pagePatchMods(GamePatchModQuery query);

    List<GamePatchModVO> listGamePatchMods(Long gameId);
}
