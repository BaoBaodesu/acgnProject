package com.acgn.service.impl.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.acgn.config.SearchRankingProperties;
import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.mapper.RankingSnapshotMapper;
import com.acgn.mapper.SearchMapper;
import java.lang.reflect.Method;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.JdbcTemplate;

class SearchServiceImplTest {

    @Mock
    private SearchMapper searchMapper;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private RankingSnapshotMapper snapshotMapper;

    private SearchServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        service = new SearchServiceImpl(searchMapper, jdbcTemplate, snapshotMapper, new SearchRankingProperties());
    }

    @Test
    void searchContent_shouldFallbackToChineseKeyword_whenMixedKeywordHasNoDirectHit() {
        SearchRequest request = new SearchRequest();
        request.setQ("\u7a7a\u6c14yong");
        request.setPage(1);
        request.setSize(20);
        request.setSort("relevance");
        request.setTimeRange("all");

        when(searchMapper.searchContent(eq("\u7a7a\u6c14yong"), isNull(), eq("relevance"), eq("all"),
            anyDouble(), anyDouble(), anyDouble(), eq(0), eq(20)))
            .thenReturn(Collections.emptyList());
        when(searchMapper.countContent(eq("\u7a7a\u6c14yong"), isNull(), eq("all"),
            anyDouble(), anyDouble(), anyDouble()))
            .thenReturn(0L);

        ContentCardVO fallbackHit = new ContentCardVO().setId(1001L).setTitle("\u7a7a\u6c14\u86f9").setContentType(5);
        when(searchMapper.searchContent(eq("\u7a7a\u6c14"), isNull(), eq("relevance"), eq("all"),
            anyDouble(), anyDouble(), anyDouble(), eq(0), eq(20)))
            .thenReturn(Collections.singletonList(fallbackHit));
        when(searchMapper.countContent(eq("\u7a7a\u6c14"), isNull(), eq("all"),
            anyDouble(), anyDouble(), anyDouble()))
            .thenReturn(1L);

        PageResult<ContentCardVO> result = service.searchContent(request);

        assertNotNull(result);
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getItems().size());
        assertEquals("\u7a7a\u6c14\u86f9", result.getItems().get(0).getTitle());
        verify(searchMapper).searchContent(eq("\u7a7a\u6c14"), isNull(), eq("relevance"), eq("all"),
            anyDouble(), anyDouble(), anyDouble(), eq(0), eq(20));
        verify(searchMapper).countContent(eq("\u7a7a\u6c14"), isNull(), eq("all"),
            anyDouble(), anyDouble(), anyDouble());
    }

    @Test
    void normalizePinyinKeyword_shouldNormalizeMixedInput() throws Exception {
        Method method = SearchServiceImpl.class.getDeclaredMethod("normalizePinyinKeyword", String.class);
        method.setAccessible(true);

        String normalized = (String) method.invoke(service, "\u7a7a\u6c14yong");

        assertEquals("kongqiyong", normalized);
    }

    @Test
    void searchContent_shouldFallbackToExpandedMode_whenTitleModeHasNoHit() {
        SearchRequest request = new SearchRequest();
        request.setQ("\u5b64\u72ec");
        request.setPage(1);
        request.setSize(20);
        request.setSort("relevance");
        request.setTimeRange("all");

        when(searchMapper.searchContent(eq("\u5b64\u72ec"), isNull(), eq("relevance"), eq("all"),
            anyDouble(), anyDouble(), anyDouble(), eq(0), eq(20)))
            .thenReturn(Collections.emptyList());
        when(searchMapper.countContent(eq("\u5b64\u72ec"), isNull(), eq("all"),
            anyDouble(), anyDouble(), anyDouble()))
            .thenReturn(0L);

        ContentCardVO expandedHit = new ContentCardVO().setId(2002L).setTitle("\u5b64\u72ec\u6447\u6eda").setContentType(1);
        when(searchMapper.searchContentExpanded(eq("\u5b64\u72ec"), isNull(), eq("relevance"), eq("all"),
            anyDouble(), anyDouble(), anyDouble(), eq(0), eq(20)))
            .thenReturn(Collections.singletonList(expandedHit));
        when(searchMapper.countContentExpanded(eq("\u5b64\u72ec"), isNull(), eq("all"),
            anyDouble(), anyDouble(), anyDouble()))
            .thenReturn(1L);

        PageResult<ContentCardVO> result = service.searchContent(request);

        assertNotNull(result);
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getItems().size());
        assertEquals("EXPANDED", result.getItems().get(0).getMatchMode());
    }

    @Test
    void shouldUseEditDistanceFuzzy_shouldReturnFalseForShortKeyword() throws Exception {
        Method method = SearchServiceImpl.class.getDeclaredMethod("shouldUseEditDistanceFuzzy", String.class);
        method.setAccessible(true);

        boolean allowed = (boolean) method.invoke(service, "\u5b64\u72ec");

        assertFalse(allowed);
    }
}

