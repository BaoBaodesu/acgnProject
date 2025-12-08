package com.acgn.service;

import com.acgn.dto.GamePatchModQuery;
import com.acgn.dto.GamePatchModVO;
import com.acgn.dto.PageResult;
import java.util.List;

public interface GamePatchModService {

    PageResult<GamePatchModVO> pagePatchMods(GamePatchModQuery query);

    List<GamePatchModVO> listGamePatchMods(Long gameId);
}
