package com.acgn.service.novel;

import com.acgn.entity.NovelVolume;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface NovelVolumeService extends IService<NovelVolume> {

    List<NovelVolume> listByNovel(Long novelId);

    int nextVolumeIndex(Long novelId);

    boolean removeByNovelId(Long novelId);
}
