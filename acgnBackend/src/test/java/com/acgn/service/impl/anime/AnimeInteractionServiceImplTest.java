package com.acgn.service.impl.anime;

import com.acgn.common.ContentType;
import com.acgn.dto.anime.AnimeInteractionStateDTO;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.UserAction;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.history.HistoryService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnimeInteractionServiceImplTest {

    @Mock
    private UserActionMapper userActionMapper;
    @Mock
    private ContentStatsMapper contentStatsMapper;
    @Mock
    private VideoEpisodeMapper videoEpisodeMapper;
    @Mock
    private ContentMapper contentMapper;
    @Mock
    private HistoryService historyService;

    @InjectMocks
    private AnimeInteractionServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        service = new AnimeInteractionServiceImpl(
                userActionMapper,
                contentStatsMapper,
                videoEpisodeMapper,
                contentMapper,
                new ObjectMapper(),
                historyService
        );
    }

    @Test
    void toggleFavoriteSeries_shouldUseFollowActionInsteadOfFavoriteAction() {
        long uid = 1L;
        long contentId = 100L;
        when(contentMapper.selectById(contentId)).thenReturn(animeContent(contentId));
        when(userActionMapper.selectOneByUidAndContent(uid, contentId, ContentType.ANIME.getCode(), UserActionType.SUBSCRIBE.getCode()))
                .thenReturn(null);

        boolean followed = service.toggleFavoriteSeries(uid, contentId);

        assertTrue(followed);
        ArgumentCaptor<UserAction> actionCaptor = ArgumentCaptor.forClass(UserAction.class);
        verify(userActionMapper).insert(actionCaptor.capture());
        UserAction inserted = actionCaptor.getValue();
        assertEquals(Integer.valueOf(UserActionType.SUBSCRIBE.getCode()), inserted.getAction());
        assertEquals(Long.valueOf(contentId), inserted.getContentId());
        assertEquals(Long.valueOf(uid), inserted.getUid());
        assertNotNull(inserted.getExtra());
        verify(contentStatsMapper, never()).increaseCollectCount(anyLong(), anyInt());
    }

    @Test
    void getInteractionState_shouldOnlyMarkFavoritedWhenEpisodeFavoriteExists() {
        long uid = 1L;
        long contentId = 100L;
        UserAction follow = new UserAction();
        follow.setAction(UserActionType.SUBSCRIBE.getCode());
        follow.setValue(2L);

        UserAction episodeFavorite = new UserAction();
        episodeFavorite.setAction(UserActionType.FAVORITE.getCode());
        episodeFavorite.setExtra("{\"epNo\":3,\"episodeId\":300}");

        UserAction progress = new UserAction();
        progress.setId(10L);
        progress.setAction(UserActionType.PROGRESS.getCode());
        progress.setValue(120L);
        progress.setExtra("{\"epNo\":3,\"episodeId\":300}");

        when(contentStatsMapper.selectById(contentId)).thenReturn(new ContentStats());
        when(userActionMapper.listByUidAndContentActions(
                uid,
                contentId,
                ContentType.ANIME.getCode(),
                Arrays.asList(
                        UserActionType.LIKE.getCode(),
                        UserActionType.DISLIKE.getCode(),
                        UserActionType.FAVORITE.getCode(),
                        UserActionType.SUBSCRIBE.getCode(),
                        UserActionType.PROGRESS.getCode()
                )))
                .thenReturn(Arrays.asList(follow, episodeFavorite, progress));
        when(userActionMapper.selectCount(any())).thenReturn(0);

        AnimeInteractionStateDTO dto = service.getInteractionState(uid, contentId);

        assertTrue(dto.isFollowed());
        assertTrue(dto.isFavorited());
        assertEquals(Collections.singletonList(300L), dto.getFavoriteEpisodeIds());
        assertEquals(3, dto.getWatchedEpNo());
        assertEquals(Long.valueOf(300L), dto.getWatchedEpisodeId());
        assertEquals(Long.valueOf(120L), dto.getProgressSeconds());
    }

    @Test
    void toggleFollow_shouldRejectNonAnimeContent() {
        long uid = 1L;
        long contentId = 100L;
        Content other = new Content();
        other.setId(contentId);
        other.setContentType(ContentType.COMIC.getCode());
        when(contentMapper.selectById(contentId)).thenReturn(other);

        assertThrows(IllegalArgumentException.class, () -> service.toggleFollow(uid, contentId));
        verify(userActionMapper, never()).insert(any());
    }

    @Test
    void pageMyFollowAnime_shouldBatchLoadRelatedData() {
        long uid = 1L;

        UserAction follow1 = new UserAction();
        follow1.setContentId(100L);
        follow1.setValue(1L);
        UserAction follow2 = new UserAction();
        follow2.setContentId(200L);
        follow2.setValue(2L);

        Page<UserAction> page = new Page<>(1, 20);
        page.setRecords(Arrays.asList(follow1, follow2));
        page.setTotal(2);

        Content content1 = animeContent(100L);
        content1.setTitle("A");
        content1.setCoverUrl("/a.jpg");
        Content content2 = animeContent(200L);
        content2.setTitle("B");
        content2.setCoverUrl("/b.jpg");

        VideoEpisode episode1 = new VideoEpisode();
        episode1.setId(1001L);
        episode1.setContentId(100L);
        episode1.setEpNo(3);
        episode1.setPublishTime(LocalDateTime.now());
        VideoEpisode episode2 = new VideoEpisode();
        episode2.setId(2001L);
        episode2.setContentId(200L);
        episode2.setEpNo(2);
        episode2.setPublishTime(LocalDateTime.now());

        UserAction progress1 = new UserAction();
        progress1.setId(10L);
        progress1.setContentId(100L);
        progress1.setAction(UserActionType.PROGRESS.getCode());
        progress1.setExtra("{\"epNo\":2,\"episodeId\":1001}");

        when(userActionMapper.selectPage(any(Page.class), any()))
                .thenReturn(page);
        when(contentMapper.selectBatchIds(any())).thenReturn(Arrays.asList(content1, content2));
        when(videoEpisodeMapper.selectList(any(QueryWrapper.class))).thenReturn(Arrays.asList(episode1, episode2));
        when(userActionMapper.selectList(any(QueryWrapper.class))).thenReturn(Collections.singletonList(progress1));

        service.pageMyFollowAnime(uid, 1, 20);

        verify(contentMapper, times(1)).selectBatchIds(any());
        verify(videoEpisodeMapper, times(1)).selectList(any(QueryWrapper.class));
        verify(userActionMapper, times(1)).selectList(any(QueryWrapper.class));
        verify(contentMapper, never()).selectById(anyLong());
        verify(userActionMapper, never()).selectOneByUidAndContent(eq(uid), anyLong(), eq(ContentType.ANIME.getCode()), eq(UserActionType.PROGRESS.getCode()));
    }

    private Content animeContent(long contentId) {
        Content content = new Content();
        content.setId(contentId);
        content.setContentType(ContentType.ANIME.getCode());
        content.setTitle("test");
        content.setCreateTime(LocalDateTime.now());
        return content;
    }
}
