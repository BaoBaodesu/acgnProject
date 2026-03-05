package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.entity.Content;
import com.acgn.entity.game.GameNews;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.mapper.GameNewsMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class GameNewsServiceImplTest {

    @Mock
    private ContentMapper contentMapper;
    @Mock
    private GameNewsMapper gameNewsMapper;
    @Mock
    private GameNewsContentMapper gameNewsContentMapper;
    @Mock
    private ContentStatsMapper contentStatsMapper;

    @InjectMocks
    private GameNewsServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    void shouldFilterTopNewsByCategory() {
        Content first = buildContent(1L, "first");
        Content second = buildContent(2L, "second");
        GameNews official = buildNews(1L, "official");
        GameNews media = buildNews(2L, "media");

        when(contentMapper.selectList(any())).thenReturn(Arrays.asList(first, second));
        when(gameNewsMapper.selectBatchIds(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(official, media));
        when(contentStatsMapper.selectList(any())).thenReturn(Collections.emptyList());

        List<GameNewsItemVO> result = service.listTopNews("official");

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(1L), result.get(0).getId());
    }

    private Content buildContent(Long id, String title) {
        Content content = new Content();
        content.setId(id);
        content.setTitle(title);
        content.setContentType(ContentType.GAME_NEWS.getCode());
        content.setStatus(1);
        content.setIsDeleted(0);
        content.setUpdateTime(LocalDateTime.now());
        return content;
    }

    private GameNews buildNews(Long id, String sourceName) {
        GameNews news = new GameNews();
        news.setId(id);
        news.setSourceName(sourceName);
        news.setPublishTime(LocalDateTime.now());
        news.setIsDeleted(0);
        return news;
    }
}
