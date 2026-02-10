package com.acgn.service.impl.novel;

import com.acgn.entity.NovelChapter;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.service.novel.NovelChapterService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class NovelChapterServiceImpl extends ServiceImpl<NovelChapterMapper, NovelChapter> implements NovelChapterService {

    @Override
    public List<NovelChapter> listByNovel(Long novelId) {
        return this.list(new LambdaQueryWrapper<NovelChapter>()
                .eq(NovelChapter::getNovelId, novelId)
                .orderByAsc(NovelChapter::getChapterIndex));
    }

    @Override
    public List<NovelChapter> listByVolume(Long novelId, Long volumeId) {
        LambdaQueryWrapper<NovelChapter> qw = new LambdaQueryWrapper<>();
        qw.eq(novelId != null, NovelChapter::getNovelId, novelId)
                .eq(volumeId != null, NovelChapter::getVolumeId, volumeId);

        if (volumeId != null) {
            qw.orderByAsc(NovelChapter::getChapterInVolume);
        } else {
            qw.orderByAsc(NovelChapter::getChapterIndex);
        }
        qw.orderByAsc(NovelChapter::getId);
        return this.list(qw);
    }

    @Override
    public List<Long> listAllChapterIdsByNovel(Long novelId) {
        if (novelId == null) {
            return Collections.emptyList();
        }
        return this.getBaseMapper().selectAllChapterIdsByNovelId(novelId);
    }

    @Override
    @Transactional
    public boolean reorderChapters(Long novelId, List<Long> orderedChapterIds) {
        if (novelId == null || orderedChapterIds == null) {
            return false;
        }
        List<NovelChapter> chapters = listByNovel(novelId);
        if (chapters.isEmpty()) {
            return true;
        }
        List<NovelChapter> updates = new ArrayList<>();
        int index = 1;
        for (Long chapterId : orderedChapterIds) {
            for (NovelChapter chapter : chapters) {
                if (Objects.equals(chapter.getId(), chapterId)) {
                    chapter.setChapterIndex(index++);
                    updates.add(chapter);
                }
            }
        }
        // 保留未出现在 ordered 列表的章节顺序
        for (NovelChapter chapter : chapters) {
            if (!orderedChapterIds.contains(chapter.getId())) {
                chapter.setChapterIndex(index++);
                updates.add(chapter);
            }
        }
        return this.updateBatchById(updates);
    }

    @Override
    @Transactional
    public boolean removeByNovelId(Long novelId) {
        return this.remove(new LambdaQueryWrapper<NovelChapter>()
                .eq(NovelChapter::getNovelId, novelId));
    }

    @Override
    @Transactional
    public boolean removeByNovelIdForce(Long novelId) {
        if (novelId == null) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalByNovelId(novelId));
    }

    @Override
    @Transactional
    public boolean removeByIdsForce(List<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(chapterIds));
    }
}
