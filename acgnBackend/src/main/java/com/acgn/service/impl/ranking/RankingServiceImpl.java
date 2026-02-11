package com.acgn.service.impl.ranking;

import com.acgn.dto.ranking.RankingItemDTO;
import com.acgn.dto.ranking.RankingQuery;
import com.acgn.dto.ranking.RankingResponseDTO;
import com.acgn.service.ranking.RankingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RankingServiceImpl implements RankingService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final Map<String, Integer> TYPE_MAP = new HashMap<>();
    static {
        TYPE_MAP.put("anime", 1);
        TYPE_MAP.put("comic", 3);
        TYPE_MAP.put("novel", 4);
        TYPE_MAP.put("music", 5);
    }

    @Override
    public RankingResponseDTO getRankings(RankingQuery query) {
        LocalDateTime startTime = getStartTime(query.getPeriod());
        Integer contentType = TYPE_MAP.get(query.getType());

        // 聚合 user_action 数据
        Map<Long, Map<String, Long>> actionStats = aggregateActions(startTime, contentType);

        // 聚合 comment 数据
        Map<Long, Long> commentStats = aggregateComments(startTime, contentType);

        // 合并并计算综合分
        List<RankingItemDTO> items = mergeAndScore(actionStats, commentStats, query.getMetric(), query.getLimit());

        // 获取内容基础信息
        enrichContentInfo(items);

        RankingResponseDTO response = new RankingResponseDTO();
        response.setType(query.getType());
        response.setPeriod(query.getPeriod());
        response.setMetric(query.getMetric());
        response.setGeneratedAt(LocalDateTime.now());
        response.setItems(items);

        return response;
    }

    private LocalDateTime getStartTime(String period) {
        LocalDateTime now = LocalDateTime.now();
        switch (period) {
            case "24h": return now.minusHours(24);
            case "7d": return now.minusDays(7);
            case "30d": return now.minusDays(30);
            case "180d": return now.minusDays(180);
            default: return now.minusDays(7);
        }
    }

    private Map<Long, Map<String, Long>> aggregateActions(LocalDateTime startTime, Integer contentType) {
        String sql = "SELECT content_id, action, COUNT(*) as cnt " +
                "FROM user_action " +
                "WHERE created_at >= ? " +
                (contentType != null ? "AND content_type = ? " : "") +
                "GROUP BY content_id, action";

        List<Map<String, Object>> rows;
        if (contentType != null) {
            rows = jdbcTemplate.queryForList(sql, startTime, contentType);
        } else {
            rows = jdbcTemplate.queryForList(sql, startTime);
        }

        Map<Long, Map<String, Long>> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long contentId = ((Number) row.get("content_id")).longValue();
            Integer action = ((Number) row.get("action")).intValue();
            Long cnt = ((Number) row.get("cnt")).longValue();

            result.putIfAbsent(contentId, new HashMap<>());
            String key = getActionKey(action);
            result.get(contentId).put(key, cnt);
        }
        return result;
    }

    private Map<Long, Long> aggregateComments(LocalDateTime startTime, Integer contentType) {
        String sql = "SELECT target_id, COUNT(*) as cnt " +
                "FROM comment " +
                "WHERE create_time >= ? AND target_type = 1 " + // target_type=1 表示内容
                (contentType != null ? "AND EXISTS (SELECT 1 FROM content WHERE id = comment.target_id AND content_type = ?) " : "") +
                "GROUP BY target_id";

        List<Map<String, Object>> rows;
        if (contentType != null) {
            rows = jdbcTemplate.queryForList(sql, startTime, contentType);
        } else {
            rows = jdbcTemplate.queryForList(sql, startTime);
        }

        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long targetId = ((Number) row.get("target_id")).longValue();
            Long cnt = ((Number) row.get("cnt")).longValue();
            result.put(targetId, cnt);
        }
        return result;
    }

    private String getActionKey(Integer action) {
        // 1浏览 2点赞 3收藏 4订阅 5点踩 6分享 7进度
        switch (action) {
            case 1: return "view";
            case 2: return "like";
            case 3: return "collect";
            case 6: return "share";
            default: return "other";
        }
    }

    private List<RankingItemDTO> mergeAndScore(Map<Long, Map<String, Long>> actionStats,
                                               Map<Long, Long> commentStats,
                                               String metric,
                                               Integer limit) {
        Set<Long> allIds = new HashSet<>();
        allIds.addAll(actionStats.keySet());
        allIds.addAll(commentStats.keySet());

        List<RankingItemDTO> items = new ArrayList<>();
        for (Long id : allIds) {
            Map<String, Long> stat = actionStats.getOrDefault(id, new HashMap<>());
            long view = stat.getOrDefault("view", 0L);
            long like = stat.getOrDefault("like", 0L);
            long collect = stat.getOrDefault("collect", 0L);
            long share = stat.getOrDefault("share", 0L);
            long comment = commentStats.getOrDefault(id, 0L);

            double score = view * 1 + like * 3 + collect * 5 + comment * 2 + share * 2;

            RankingItemDTO item = new RankingItemDTO();
            item.setContentId(id);
            Map<String, Long> statMap = new HashMap<>();
            statMap.put("view", view);
            statMap.put("like", like);
            statMap.put("collect", collect);
            statMap.put("comment", comment);
            statMap.put("share", share);
            item.setStat(statMap);
            item.setScore(score);

            items.add(item);
        }

        // 排序
        items.sort((a, b) -> {
            double valA = getMetricValue(a, metric);
            double valB = getMetricValue(b, metric);
            return Double.compare(valB, valA);
        });

        // 分配排名
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setRank(i + 1);
        }

        return items.stream().limit(limit).collect(Collectors.toList());
    }

    private double getMetricValue(RankingItemDTO item, String metric) {
        if ("score".equals(metric)) return item.getScore();
        return item.getStat().getOrDefault(metric, 0L).doubleValue();
    }

    private void enrichContentInfo(List<RankingItemDTO> items) {
        if (items.isEmpty()) return;

        String ids = items.stream().map(i -> String.valueOf(i.getContentId())).collect(Collectors.joining(","));
        String sql = "SELECT id, content_type, title, cover_url FROM content WHERE id IN (" + ids + ") AND is_deleted = 0";

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        Map<Long, Map<String, Object>> contentMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("id")).longValue();
            contentMap.put(id, row);
        }

        for (RankingItemDTO item : items) {
            Map<String, Object> info = contentMap.get(item.getContentId());
            if (info != null) {
                item.setTitle((String) info.get("title"));
                item.setCoverUrl((String) info.get("cover_url"));
                item.setContentType(getTypeLabel(((Number) info.get("content_type")).intValue()));
                item.setSubTitle(getSubTitle(item.getContentId(), ((Number) info.get("content_type")).intValue()));
            }
        }
    }

    private String getTypeLabel(int type) {
        switch (type) {
            case 1: return "anime";
            case 3: return "comic";
            case 4: return "novel";
            case 5: return "music";
            default: return "unknown";
        }
    }

    private String getSubTitle(Long contentId, int contentType) {
        // 根据类型获取额外信息（如作者、更新信息等）
        // 这里简化处理，实际可根据 contentType 查询 anime/comic/novel 等表
        return "点击查看详情";
    }
}