package com.acgn.controller.portal;

import com.acgn.entity.RankingSnapshot;
import com.acgn.service.ranking.RankingService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        when(rankingService.getRealtimeRanking("anime", "monthly", 100)).thenReturn(Collections.<RankingSnapshot>emptyList());

        controller.getLegacyRankings("anime", "30d", "score", "desc", false, 50, 1, 10);

        verify(rankingService).getRealtimeRanking("anime", "monthly", 100);
    }

    @Test
    void shouldSortByMetricViewInLegacyRankings() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(1L, "10.0", "{\"viewCount\":12,\"likeCount\":1,\"collectCount\":1,\"commentCount\":0,\"shareCount\":0}"));
        snapshots.add(snapshot(2L, "99.0", "{\"viewCount\":5,\"likeCount\":9,\"collectCount\":9,\"commentCount\":9,\"shareCount\":9}"));
        when(rankingService.getRealtimeRanking("anime", "weekly", 6)).thenReturn(snapshots);

        Object data = controller.getLegacyRankings("anime", "7d", "view", "desc", false, 2, 1, 2).getData();

        assertEquals("view", readField(data, "metric"));
        List<?> items = (List<?>) readField(data, "items");
        assertEquals(2, items.size());
        assertEquals(1L, readField(items.get(0), "contentId"));
        assertEquals(2L, readField(items.get(1), "contentId"));
    }

    @Test
    void shouldFallbackToScoreForUnknownMetric() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(1L, "10.0", "{\"viewCount\":999}"));
        snapshots.add(snapshot(2L, "99.0", "{\"viewCount\":1}"));
        when(rankingService.getRealtimeRanking("anime", "weekly", 6)).thenReturn(snapshots);

        Object data = controller.getLegacyRankings("anime", "7d", "unknown_metric", "desc", false, 2, 1, 2).getData();

        assertEquals("score", readField(data, "metric"));
        List<?> items = (List<?>) readField(data, "items");
        assertEquals(2L, readField(items.get(0), "contentId"));
        assertEquals(1L, readField(items.get(1), "contentId"));
    }

    @Test
    void shouldKeepStableOrderForSameRequestWhenExploreSlotsEnabled() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(1L, "10.0", "{\"viewCount\":10}"));
        snapshots.add(snapshot(2L, "9.0", "{\"viewCount\":9}"));
        snapshots.add(snapshot(3L, "8.0", "{\"viewCount\":8}"));
        snapshots.add(snapshot(4L, "7.0", "{\"viewCount\":7}"));
        snapshots.add(snapshot(5L, "6.0", "{\"viewCount\":6}"));
        snapshots.add(snapshot(6L, "5.0", "{\"viewCount\":5}"));
        when(rankingService.getRealtimeRanking("anime", "weekly", 6)).thenReturn(snapshots);

        Object firstData = controller.getLegacyRankings("anime", "7d", "score", "desc", true, 2, 1, 2).getData();
        Object secondData = controller.getLegacyRankings("anime", "7d", "score", "desc", true, 2, 1, 2).getData();

        List<?> firstItems = (List<?>) readField(firstData, "items");
        List<?> secondItems = (List<?>) readField(secondData, "items");
        List<Long> firstIds = extractContentIds(firstItems);
        List<Long> secondIds = extractContentIds(secondItems);
        assertEquals(firstIds, secondIds);
    }

    @Test
    void shouldParseScoreDetailJsonRobustlyWhenSortingByMetric() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(1L, "20.0", "{\n  \"likeCount\": \"15\", \"viewCount\": 2\n}"));
        snapshots.add(snapshot(2L, "99.0", "{\"viewCount\": 999, \"likeCount\": 1}"));
        when(rankingService.getRealtimeRanking("anime", "weekly", 6)).thenReturn(snapshots);

        Object data = controller.getLegacyRankings("anime", "7d", "like", "desc", false, 2, 1, 2).getData();

        List<?> items = (List<?>) readField(data, "items");
        assertEquals(1L, readField(items.get(0), "contentId"));
    }

    private RankingSnapshot snapshot(Long contentId, String score, String scoreDetail) {
        RankingSnapshot snapshot = new RankingSnapshot();
        snapshot.setContentId(contentId);
        snapshot.setContentType("anime");
        snapshot.setRankType("weekly");
        snapshot.setHotScore(new BigDecimal(score));
        snapshot.setScoreDetail(scoreDetail);
        return snapshot;
    }

    private Object readField(Object target, String fieldName) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Unable to read field: " + fieldName, ex);
        }
    }

    private List<Long> extractContentIds(List<?> items) {
        return items.stream().map(item -> (Long) readField(item, "contentId")).collect(Collectors.toList());
    }
}
