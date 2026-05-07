package com.acgn.service.impl.novel;

import com.acgn.entity.NovelChapter;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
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

@Service
@RequiredArgsConstructor
public class NovelChapterServiceImpl extends ServiceImpl<NovelChapterMapper, NovelChapter> implements NovelChapterService {

    private final NovelChapterContentService chapterContentService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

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
        for (NovelChapter chapter : chapters) {
            if (!orderedChapterIds.contains(chapter.getId())) {
                chapter.setChapterIndex(index++);
                updates.add(chapter);
            }
        }
        boolean updated = this.updateBatchById(updates);
        if (updated) {
            contentCacheInvalidationService.evictNovel(novelId);
        }
        return updated;
    }

    @Override
    @Transactional
    public boolean removeByNovelId(Long novelId) {
        boolean removed = this.remove(new LambdaQueryWrapper<NovelChapter>()
                .eq(NovelChapter::getNovelId, novelId));
        if (removed) {
            contentCacheInvalidationService.evictNovel(novelId);
        }
        return removed;
    }

    @Override
    @Transactional
    public boolean removeByNovelIdForce(Long novelId) {
        if (novelId == null) {
            return false;
        }
        boolean removed = SqlHelper.retBool(this.getBaseMapper().deletePhysicalByNovelId(novelId));
        if (removed) {
            contentCacheInvalidationService.evictNovel(novelId);
        }
        return removed;
    }

    @Override
    @Transactional
    public boolean removeByIdsForce(List<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        List<NovelChapter> chapters = this.listByIds(chapterIds);
        boolean removed = SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(chapterIds));
        if (removed && chapters != null) {
            chapters.stream()
                    .map(NovelChapter::getNovelId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(contentCacheInvalidationService::evictNovel);
        }
        return removed;
    }

    @Override
    @Transactional
    public boolean deleteChapter(Long chapterId) {
        if (chapterId == null) {
            return false;
        }
        NovelChapter chapter = this.getById(chapterId);
        if (chapter == null) {
            return false;
        }
        chapterContentService.removeByChapterIdForce(chapterId);
        boolean removed = SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(Collections.singletonList(chapterId)));
        if (removed) {
            contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        }
        return removed;
    }

    @Override
    @Transactional
    public boolean deleteChapters(List<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        List<NovelChapter> chapters = this.listByIds(chapterIds);
        chapterContentService.removeByChapterIdsForce(chapterIds);
        boolean removed = SqlHelper.retBool(this.getBaseMapper().deletePhysicalByIds(chapterIds));
        if (removed && chapters != null) {
            chapters.stream()
                    .map(NovelChapter::getNovelId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(contentCacheInvalidationService::evictNovel);
        }
        return removed;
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
        boolean updated = this.updateById(chapter);
        if (updated) {
            contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        }
        return updated;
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
        boolean updated = this.update(updateWrapper);
        if (updated) {
            contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        }
        return updated;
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
        boolean updated = this.updateById(chapter);
        if (updated) {
            contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        }
        return updated;
    }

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
