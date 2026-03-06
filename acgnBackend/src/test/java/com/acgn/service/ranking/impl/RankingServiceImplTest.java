package com.acgn.service.ranking.impl;

import com.acgn.entity.RankingOverride;
import com.acgn.entity.RankingSnapshot;
import com.acgn.mapper.RankingOverrideMapper;
import com.acgn.mapper.RankingSnapshotMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RankingServiceImplTest {

    @Mock
    private RankingSnapshotMapper snapshotMapper;

    @Mock
    private RankingOverrideMapper overrideMapper;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private RankingServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    void generateSnapshotShouldUseWindowedMetricsForDailyRanking() {
        when(jdbcTemplate.queryForList(anyString())).thenReturn(Collections.emptyList());

        service.generateSnapshot("anime", "daily", 1L);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).queryForList(sqlCaptor.capture());
        String sql = sqlCaptor.getValue();

        assertTrue(sql.contains("FROM user_action"));
        assertTrue(sql.contains("created_at >= DATE_SUB(NOW(), INTERVAL 24 HOUR)"));
        assertTrue(sql.contains("FROM comment"));
        assertTrue(sql.contains("create_time >= DATE_SUB(NOW(), INTERVAL 24 HOUR)"));
        assertFalse(sql.contains("LEFT JOIN content_stats metric"));
    }

    @Test
    void getRankingShouldNormalizePositionsAfterOverrides() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(11L, 1));
        snapshots.add(snapshot(22L, 2));
        snapshots.add(snapshot(33L, 3));

        RankingOverride pinTop = override(44L, "pin_top", null);
        RankingOverride pinPosition = override(33L, "pin_position", 1);
        RankingOverride block = override(11L, "block", null);

        when(snapshotMapper.selectLatestVersion("anime", "weekly")).thenReturn(100L);
        when(snapshotMapper.selectByVersion("anime", "weekly", 100L, 100)).thenReturn(snapshots);
        when(overrideMapper.selectActive(anyString(), anyString(), any())).thenReturn(asList(pinTop, pinPosition, block));
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(contentRows(22L, 33L, 44L));

        List<RankingSnapshot> result = service.getRanking("anime", "weekly", 1, 10);

        assertEquals(3, result.size());
        assertEquals(Integer.valueOf(1), result.get(0).getRankPosition());
        assertEquals(Integer.valueOf(2), result.get(1).getRankPosition());
        assertEquals(Integer.valueOf(3), result.get(2).getRankPosition());
        assertEquals(Long.valueOf(33L), result.get(0).getContentId());
        assertEquals(Long.valueOf(44L), result.get(1).getContentId());
        assertEquals(Long.valueOf(22L), result.get(2).getContentId());
        assertEquals(new BigDecimal("97.0"), result.get(0).getHotScore());
        assertTrue(Boolean.TRUE.equals(result.get(0).getManualPinned()));
        assertTrue(Boolean.TRUE.equals(result.get(1).getManualPinned()));
    }

    @Test
    void getRankingShouldBuildFallbackScoreDetailWhenSnapshotMissing() {
        when(snapshotMapper.selectLatestVersion("anime", "weekly")).thenReturn(null);
        when(overrideMapper.selectActive(anyString(), anyString(), any())).thenReturn(Collections.emptyList());
        when(jdbcTemplate.queryForList(anyString())).thenReturn(Collections.singletonList(fallbackRow()));
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(contentRows(1001L));

        List<RankingSnapshot> result = service.getRanking("anime", "weekly", 1, 10);

        assertEquals(1, result.size());
        assertNotNull(result.get(0).getScoreDetail());
        assertTrue(result.get(0).getScoreDetail().contains("\"viewCount\":12"));
        assertTrue(result.get(0).getScoreDetail().contains("\"commentCount\":2"));
        assertEquals(Integer.valueOf(1), result.get(0).getRankPosition());
        assertEquals(new BigDecimal("88.1"), result.get(0).getHotScore());
    }

    @Test
    void generateSnapshotShouldRoundHotScoreToOneDecimalForBigDecimalInput() {
        when(jdbcTemplate.queryForList(anyString())).thenReturn(Collections.singletonList(snapshotRow("0.0001")));

        service.generateSnapshot("anime", "weekly", 101L);

        ArgumentCaptor<List<RankingSnapshot>> listCaptor = ArgumentCaptor.forClass(List.class);
        verify(snapshotMapper).batchInsert(listCaptor.capture());
        List<RankingSnapshot> snapshots = listCaptor.getValue();
        assertEquals(1, snapshots.size());
        assertEquals(new BigDecimal("0.0"), snapshots.get(0).getHotScore());
    }

    @Test
    void generateSnapshotShouldRoundHotScoreHalfUp() {
        when(jdbcTemplate.queryForList(anyString())).thenReturn(Collections.singletonList(snapshotRow("1.25")));

        service.generateSnapshot("anime", "weekly", 102L);

        ArgumentCaptor<List<RankingSnapshot>> listCaptor = ArgumentCaptor.forClass(List.class);
        verify(snapshotMapper).batchInsert(listCaptor.capture());
        List<RankingSnapshot> snapshots = listCaptor.getValue();
        assertEquals(1, snapshots.size());
        assertEquals(new BigDecimal("1.3"), snapshots.get(0).getHotScore());
    }

    @Test
    void getSnapshotByVersionShouldNormalizeHistoricalScale() {
        RankingSnapshot historical = snapshot(11L, 1);
        historical.setHotScore(new BigDecimal("12.3456"));
        when(snapshotMapper.selectByVersion("anime", "weekly", 200L, 100)).thenReturn(Collections.singletonList(historical));

        List<RankingSnapshot> result = service.getSnapshotByVersion("anime", "weekly", 200L);

        assertEquals(1, result.size());
        assertEquals(new BigDecimal("12.3"), result.get(0).getHotScore());
    }

    @Test
    void getRankingShouldGuardInvalidPageAndSize() {
        List<RankingSnapshot> snapshots = new ArrayList<>();
        snapshots.add(snapshot(11L, 1));
        snapshots.add(snapshot(22L, 2));
        when(snapshotMapper.selectLatestVersion("anime", "weekly")).thenReturn(100L);
        when(snapshotMapper.selectByVersion("anime", "weekly", 100L, 100)).thenReturn(snapshots);
        when(overrideMapper.selectActive(anyString(), anyString(), any())).thenReturn(Collections.emptyList());
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(contentRows(11L, 22L));

        List<RankingSnapshot> result = service.getRanking("anime", "weekly", 0, 0);

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(11L), result.get(0).getContentId());
    }

    private RankingSnapshot snapshot(Long contentId, int rankPosition) {
        RankingSnapshot snapshot = new RankingSnapshot();
        snapshot.setContentId(contentId);
        snapshot.setContentType("anime");
        snapshot.setRankType("weekly");
        snapshot.setRankPosition(rankPosition);
        snapshot.setHotScore(BigDecimal.valueOf(100 - rankPosition));
        return snapshot;
    }

    private RankingOverride override(Long contentId, String type, Integer targetPosition) {
        RankingOverride override = new RankingOverride();
        override.setContentId(contentId);
        override.setContentType("anime");
        override.setRankType("weekly");
        override.setOverrideType(type);
        override.setTargetPosition(targetPosition);
        return override;
    }

    private List<RankingOverride> asList(RankingOverride... overrides) {
        List<RankingOverride> list = new ArrayList<>();
        Collections.addAll(list, overrides);
        return list;
    }

    private List<Map<String, Object>> contentRows(Long... ids) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Long id : ids) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", id);
            row.put("title", "anime-" + id);
            row.put("cover_url", "/cover/" + id + ".jpg");
            rows.add(row);
        }
        return rows;
    }

    private Map<String, Object> fallbackRow() {
        Map<String, Object> row = new HashMap<>();
        row.put("content_id", 1001L);
        row.put("score", BigDecimal.valueOf(88.1234));
        row.put("view_count", 12L);
        row.put("like_count", 5L);
        row.put("collect_count", 3L);
        row.put("comment_count", 2L);
        row.put("share_count", 1L);
        row.put("subscribe_count", 4L);
        row.put("hours_since_release", 6L);
        return row;
    }

    private Map<String, Object> snapshotRow(String score) {
        Map<String, Object> row = new HashMap<>();
        row.put("content_id", 1001L);
        row.put("score", new BigDecimal(score));
        row.put("view_count", 12L);
        row.put("like_count", 5L);
        row.put("collect_count", 3L);
        row.put("comment_count", 2L);
        row.put("share_count", 1L);
        row.put("subscribe_count", 4L);
        row.put("hours_since_release", 6L);
        return row;
    }
}
