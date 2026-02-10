package com.acgn.service.impl.novel;

import com.acgn.entity.NovelChapterContent;
import com.acgn.mapper.NovelChapterContentMapper;
import com.acgn.service.novel.NovelChapterContentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Optional;

@Service
public class NovelChapterContentServiceImpl extends ServiceImpl<NovelChapterContentMapper, NovelChapterContent>
        implements NovelChapterContentService {

    @Override
    public Optional<NovelChapterContent> findByChapterId(Long chapterId) {
        return Optional.ofNullable(this.getOne(new LambdaQueryWrapper<NovelChapterContent>()
                .eq(NovelChapterContent::getChapterId, chapterId)));
    }

    @Override
    public boolean removeByChapterIds(Collection<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        return this.remove(new LambdaQueryWrapper<NovelChapterContent>()
                .in(NovelChapterContent::getChapterId, chapterIds));
    }

    @Override
    public boolean removeByChapterIdsForce(Collection<Long> chapterIds) {
        if (chapterIds == null || chapterIds.isEmpty()) {
            return false;
        }
        return this.getBaseMapper().deletePhysicalByChapterIds(new java.util.ArrayList<>(chapterIds)) >= 0;
    }
}
