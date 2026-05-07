package com.acgn.service.impl.novel;

import com.acgn.entity.Content;
import com.acgn.entity.Novel;
import com.acgn.mapper.NovelMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.tag.ContentTagService;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NovelServiceImplTest {

    @Mock
    private ContentService contentService;
    @Mock
    private ContentStatsService statsService;
    @Mock
    private NovelChapterService chapterService;
    @Mock
    private NovelChapterContentService chapterContentService;
    @Mock
    private ContentWeeklyScheduleService scheduleService;
    @Mock
    private ContentTagService contentTagService;
    @Mock
    private StorageService storageService;
    @Mock
    private ContentCacheInvalidationService contentCacheInvalidationService;
    @Mock
    private NovelMapper novelMapper;

    private NovelServiceImpl novelService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        novelService = new NovelServiceImpl(
                contentService,
                statsService,
                chapterService,
                chapterContentService,
                scheduleService,
                contentTagService,
                storageService,
                contentCacheInvalidationService
        );
        ReflectionTestUtils.setField(novelService, "baseMapper", novelMapper);
    }

    @Test
    void removeAllDeletesCoverAndFilesWhenCoverNotReferenced() throws Exception {
        Long novelId = 100L;
        String coverUrl = "/cover/novel/100.jpg";

        Novel novel = new Novel();
        novel.setId(novelId);
        Content content = new Content();
        content.setId(novelId);
        content.setCoverUrl(coverUrl);

        when(novelMapper.selectById(novelId)).thenReturn(novel);
        when(contentService.getById(novelId)).thenReturn(content);
        when(chapterService.listAllChapterIdsByNovel(novelId)).thenReturn(Arrays.asList(11L, 12L));
        when(chapterContentService.removeByChapterIdsForce(any())).thenReturn(true);
        when(chapterService.removeByIdsForce(any())).thenReturn(true);
        when(novelMapper.deletePhysicalById(novelId)).thenReturn(1);
        when(contentService.removeByIdForce(novelId)).thenReturn(true);
        when(statsService.remove(any())).thenReturn(true);
        when(scheduleService.remove(any())).thenReturn(true);

        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<Content> chain = mock(LambdaQueryChainWrapper.class);
        when(contentService.lambdaQuery()).thenReturn(chain);
        when(chain.eq(any(), eq(coverUrl))).thenReturn(chain);
        when(chain.ne(any(), eq(novelId))).thenReturn(chain);
        when(chain.count()).thenReturn(0);

        boolean removed = novelService.removeAll(novelId);

        assertTrue(removed);
        verify(storageService).deleteCoverByUrl(coverUrl);
        verify(storageService).deleteNovelRaw(novelId);
        verify(storageService).deleteNovelAll(novelId);
    }

    @Test
    void removeAllKeepsCoverWhenStillReferenced() throws Exception {
        Long novelId = 101L;
        String coverUrl = "/cover/novel/shared.jpg";

        Novel novel = new Novel();
        novel.setId(novelId);
        Content content = new Content();
        content.setId(novelId);
        content.setCoverUrl(coverUrl);

        when(novelMapper.selectById(novelId)).thenReturn(novel);
        when(contentService.getById(novelId)).thenReturn(content);
        when(chapterService.listAllChapterIdsByNovel(novelId)).thenReturn(Collections.emptyList());
        when(novelMapper.deletePhysicalById(novelId)).thenReturn(1);
        when(contentService.removeByIdForce(novelId)).thenReturn(true);
        when(statsService.remove(any())).thenReturn(true);
        when(scheduleService.remove(any())).thenReturn(true);

        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<Content> chain = mock(LambdaQueryChainWrapper.class);
        when(contentService.lambdaQuery()).thenReturn(chain);
        when(chain.eq(any(), eq(coverUrl))).thenReturn(chain);
        when(chain.ne(any(), eq(novelId))).thenReturn(chain);
        when(chain.count()).thenReturn(1);

        boolean removed = novelService.removeAll(novelId);

        assertTrue(removed);
        verify(storageService, never()).deleteCoverByUrl(coverUrl);
        verify(storageService).deleteNovelRaw(novelId);
        verify(storageService).deleteNovelAll(novelId);
    }
}
