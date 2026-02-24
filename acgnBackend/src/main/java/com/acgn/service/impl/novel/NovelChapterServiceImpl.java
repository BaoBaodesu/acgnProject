package com.acgn.service.impl.novel;

import com.acgn.entity.NovelChapter;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NovelChapterServiceImpl extends ServiceImpl<NovelChapterMapper, NovelChapter> implements NovelChapterService {

    private final NovelChapterContentService chapterContentService;

    @Override
    public List<NovelChapter> listByNovel(Long novelId) {
        return this.list(new LambdaQueryWrapper<NovelChapter>()
                .eq(NovelChapter::getNovelId, novelId)
                .orderByAsc(NovelChapter::getChapterIndex));
    }

    @Override
    public List<NovelChapter> listByNovelPublished(Long novelId) {
        return this.list(new LambdaQueryWrapper<NovelChapter>()
                .eq(NovelChapter::getNovelId, novelId)
                .isNotNull(NovelChapter::getPublishTime)
                .orderByAsc(NovelChapter::getChapterIndex));
    }

    @Override
    public List<NovelChapter> listByVolume(Long novelId, Long volumeId) {
        Long normalizedVolumeId = normalizeVolumeId(volumeId);
        LambdaQueryWrapper<NovelChapter> qw = new LambdaQueryWrapper<>();
        qw.eq(novelId != null, NovelChapter::getNovelId, novelId)
                .eq(normalizedVolumeId != null, NovelChapter::getVolumeId, normalizedVolumeId);

        if (normalizedVolumeId != null) {
            qw.orderByAsc(NovelChapter::getChapterInVolume);
        } else {
            qw.orderByAsc(NovelChapter::getChapterIndex);
        }
        qw.orderByAsc(NovelChapter::getId);
        return this.list(qw);
    }

    @Override
    public List<NovelChapter> listByVolumePublished(Long novelId, Long volumeId) {
        Long normalizedVolumeId = normalizeVolumeId(volumeId);
        LambdaQueryWrapper<NovelChapter> qw = new LambdaQueryWrapper<>();
        qw.eq(novelId != null, NovelChapter::getNovelId, novelId)
                .eq(normalizedVolumeId != null, NovelChapter::getVolumeId, normalizedVolumeId)
                .isNotNull(NovelChapter::getPublishTime);
        if (normalizedVolumeId != null) {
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

    @Override
    @Transactional
    public boolean deleteChapter(Long chapterId) {
        if (chapterId == null) {
            return false;
        }
        // 删除章节内容
        chapterContentService.removeByChapterIdForce(chapterId);
        // 删除章节
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(Collections.singletonList(chapterId)));
    }

    @Override
    @Transactional
    public boolean deleteChapters(List<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        // 删除章节内容
        chapterContentService.removeByChapterIdsForce(chapterIds);
        // 删除章节
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(chapterIds));
    }

    @Override
    @Transactional
    public boolean publishChapter(Long chapterId) {
        if (chapterId == null) {
            return false;
        }
        NovelChapter chapter = this.getById(chapterId);
        if (chapter == null) {
            return false;
        }
        chapter.setPublishTime(LocalDateTime.now());
        return this.updateById(chapter);
    }

    @Override
    @Transactional
    public boolean unpublishChapter(Long chapterId) {
        if (chapterId == null) {
            return false;
        }
        NovelChapter chapter = this.getById(chapterId);
        if (chapter == null) {
            return false;
        }
        LambdaUpdateWrapper<NovelChapter> updateWrapper = new LambdaUpdateWrapper<NovelChapter>()
                .eq(NovelChapter::getId, chapterId)
                .set(NovelChapter::getPublishTime, null);
        return this.update(updateWrapper);
    }

    @Override
    @Transactional
    public boolean updateWordCountFromContent(Long chapterId) {
        if (chapterId == null) {
            return false;
        }
        NovelChapter chapter = this.getById(chapterId);
        if (chapter == null) {
            return false;
        }
        String contentText = chapterContentService.findByChapterId(chapterId)
                .map(c -> c.getContentText())
                .orElse(null);
        long count = computeWordCountFromContentText(contentText);
        chapter.setWordCount(count);
        return this.updateById(chapter);
    }

    /**
     * 从章节正文计算字数（ strip "renderType=XXX\n" 前缀后按字符数计）
     */
    static long computeWordCountFromContentText(String contentText) {
        if (contentText == null) {
            return 0L;
        }
        String text = contentText.trim();
        if (text.isEmpty()) {
            return 0L;
        }
        if (text.startsWith("renderType=")) {
            int first = text.indexOf('\n');
            if (first >= 0 && first < text.length() - 1) {
                text = text.substring(first + 1).trim();
            }
        }
        return text.length();
    }

    private Long normalizeVolumeId(Long volumeId) {
        if (volumeId == null || volumeId <= 0) {
            return null;
        }
        return volumeId;
    }
}
