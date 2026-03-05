package com.acgn.controller.portal;

import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RankingPortalControllerTest {

    @Mock
    private RankingService rankingService;

    @InjectMocks
    private RankingPortalController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    void shouldMapThirtyDayPeriodToMonthlyRankType() {
        when(rankingService.getRanking("anime", "monthly", 1, 100)).thenReturn(Collections.<RankingSnapshot>emptyList());

        controller.getLegacyRankings("anime", "30d", "score", 50);

        verify(rankingService).getRanking("anime", "monthly", 1, 100);
    }
}
