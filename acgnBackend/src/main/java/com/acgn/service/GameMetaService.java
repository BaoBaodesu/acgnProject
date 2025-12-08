package com.acgn.service;

import com.acgn.dto.GameTagVO;
import com.acgn.dto.PlatformDetailVO;
import com.acgn.dto.SimplePlatformVO;
import java.util.List;

public interface GameMetaService {

    List<SimplePlatformVO> listPlatforms();

    List<GameTagVO> listTags();

    PlatformDetailVO getPlatformDetail(String code);
}
