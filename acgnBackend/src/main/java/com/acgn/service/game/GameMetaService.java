package com.acgn.service.game;

import com.acgn.dto.game.GameTagVO;
import com.acgn.dto.PlatformDetailVO;
import com.acgn.dto.SimplePlatformVO;
import java.util.List;

public interface GameMetaService {

    List<SimplePlatformVO> listPlatforms();

    List<GameTagVO> listTags();

    PlatformDetailVO getPlatformDetail(String code);
}
