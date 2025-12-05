package com.acgn.service.game;

import com.acgn.dto.game.GameTagVO;
import com.acgn.dto.game.PlatformDetailVO;
import com.acgn.dto.game.SimplePlatformVO;
import java.util.List;

public interface GameMetaService {

    List<SimplePlatformVO> listPlatforms();

    List<GameTagVO> listTags();

    PlatformDetailVO getPlatformDetail(String code);
}
