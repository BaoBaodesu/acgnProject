package com.acgn.service.portal;

import com.acgn.entity.Content;
import com.acgn.mapper.AnimeDetailMapper;
import com.acgn.mapper.AnimeMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class PortalNewAnimeServiceTest {

    @Mock
    private PortalConfigService portalConfigService;
    @Mock
    private ContentService contentService;
    @Mock
    private ContentStatsService contentStatsService;
    @Mock
    private AnimeMapper animeMapper;
    @Mock
    private AnimeDetailMapper animeDetailMapper;
    @Mock
    private ContentWeeklyScheduleService contentWeeklyScheduleService;
    @Mock
    private VideoEpisodeMapper videoEpisodeMapper;
    @Mock
    private LambdaQueryChainWrapper<Content> contentQuery;

    private PortalNewAnimeService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        service = new PortalNewAnimeService(
                portalConfigService,
                contentService,
                contentStatsService,
                animeMapper,
                animeDetailMapper,
                contentWeeklyScheduleService,
                videoEpisodeMapper,
                new ObjectMapper()
        );
    }

    @Test
    void getPortalResponse_shouldNotInferActiveSeasonWhenActiveSeasonIdMissing() {
        String configJson = "{"
                + "\"title\":\"本季新番\","
                + "\"seasons\":[{"
                + "\"id\":\"2026-winter\","
                + "\"year\":2026,"
                + "\"season\":\"winter\","
                + "\"title\":\"2026冬季新番\","
                + "\"description\":\"\","
                + "\"list\":[]"
                + "}]"
                + "}";

        when(portalConfigService.getConfigValue("portal_new_anime")).thenReturn(Optional.of(configJson));
        when(contentService.lambdaQuery()).thenReturn(contentQuery);
        when(contentQuery.eq(any(SFunction.class), any())).thenReturn(contentQuery);
        when(contentQuery.orderByDesc(any(SFunction.class))).thenReturn(contentQuery);
        when(contentQuery.last(anyString())).thenReturn(contentQuery);
        when(contentQuery.list()).thenReturn(Collections.emptyList());

        PortalNewAnimeService.PortalNewAnimeResponse response = service.getPortalResponse();

        assertNull(response.getActiveSeasonId());
    }
}
