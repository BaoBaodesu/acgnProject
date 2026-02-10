package com.acgn.service.impl.novel;

import com.acgn.entity.NovelVolume;
import com.acgn.mapper.NovelVolumeMapper;
import com.acgn.service.novel.NovelVolumeService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NovelVolumeServiceImpl extends ServiceImpl<NovelVolumeMapper, NovelVolume> implements NovelVolumeService {

    @Override
    public List<NovelVolume> listByNovel(Long novelId) {
        return this.list(new LambdaQueryWrapper<NovelVolume>()
                .eq(NovelVolume::getNovelId, novelId)
                .orderByAsc(NovelVolume::getVolumeIndex));
    }

    @Override
    public int nextVolumeIndex(Long novelId) {
        Integer max = this.lambdaQuery()
                .eq(NovelVolume::getNovelId, novelId)
                .select(NovelVolume::getVolumeIndex)
                .list()
                .stream()
                .map(NovelVolume::getVolumeIndex)
                .filter(v -> v != null && v > 0)
                .max(Integer::compareTo)
                .orElse(0);
        return max + 1;
    }

    @Override
    public boolean removeByNovelId(Long novelId) {
        return this.remove(new LambdaQueryWrapper<NovelVolume>()
                .eq(NovelVolume::getNovelId, novelId));
    }
}
