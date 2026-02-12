package com.acgn.service.impl.ranking;

import com.acgn.dto.ranking.RankingItemDTO;
import com.acgn.dto.ranking.RankingQuery;
import com.acgn.dto.ranking.RankingResponseDTO;
import com.acgn.service.ranking.RankingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

        Map<Long, Map<String, Long>> actionStats = aggregateActions(startTime, contentType);
        Map<Long, Long> commentStats = aggregateComments(startTime, contentType);

        List<RankingItemDTO> items = mergeAndScore(actionStats, commentStats, query.getMetric());
        items = enrichContentInfo(items);

        int limit = query.getLimit() == null || query.getLimit() <= 0 ? 100 : query.getLimit();
        if (items.size() > limit) {
            items = new ArrayList<>(items.subList(0, limit));
        }
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setRank(i + 1);
        }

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
            case "24h":
                return now.minusHours(24);
            case "7d":
                return now.minusDays(7);
            case "30d":
                return now.minusDays(30);
            case "180d":
                return now.minusDays(180);
            default:
                return now.minusDays(7);
        }
    }

    private Map<Long, Map<String, Long>> aggregateActions(LocalDateTime startTime, Integer contentType) {
        String sql = "SELECT ua.content_id, ua.action, COUNT(*) as cnt " +
                "FROM user_action ua " +
                "JOIN content c ON c.id = ua.content_id AND c.content_type = ua.content_type " +
                "WHERE ua.created_at >= ? " +
                "AND c.is_deleted = 0 " +
                (contentType != null ? "AND c.content_type = ? " : "") +
                "GROUP BY ua.content_id, ua.action";

        List<Map<String, Object>> rows = contentType != null
                ? jdbcTemplate.queryForList(sql, startTime, contentType)
                : jdbcTemplate.queryForList(sql, startTime);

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
        String sql = "SELECT cm.target_id, COUNT(*) as cnt " +
                "FROM comment cm " +
                "JOIN content c ON c.id = cm.target_id " +
                "WHERE cm.create_time >= ? AND cm.target_type = 1 " +
                "AND c.is_deleted = 0 " +
                (contentType != null ? "AND c.content_type = ? " : "") +
                "GROUP BY cm.target_id";

        List<Map<String, Object>> rows = contentType != null
                ? jdbcTemplate.queryForList(sql, startTime, contentType)
                : jdbcTemplate.queryForList(sql, startTime);

        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long targetId = ((Number) row.get("target_id")).longValue();
            Long cnt = ((Number) row.get("cnt")).longValue();
            result.put(targetId, cnt);
        }
        return result;
    }

    private String getActionKey(Integer action) {
        switch (action) {
            case 1:
                return "view";
            case 2:
                return "like";
            case 3:
                return "collect";
            case 6:
                return "share";
            default:
                return "other";
        }
    }

    private List<RankingItemDTO> mergeAndScore(Map<Long, Map<String, Long>> actionStats,
                                               Map<Long, Long> commentStats,
                                               String metric) {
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

        items.sort((a, b) -> {
            double valA = getMetricValue(a, metric);
            double valB = getMetricValue(b, metric);
            return Double.compare(valB, valA);
        });

        return items;
    }

    private double getMetricValue(RankingItemDTO item, String metric) {
        if ("score".equals(metric)) {
            return item.getScore();
        }
        return item.getStat().getOrDefault(metric, 0L).doubleValue();
    }

    private List<RankingItemDTO> enrichContentInfo(List<RankingItemDTO> items) {
        if (items.isEmpty()) {
            return items;
        }

        String ids = items.stream()
                .map(i -> String.valueOf(i.getContentId()))
                .collect(Collectors.joining(","));
        String sql = "SELECT id, content_type, title, cover_url FROM content " +
                "WHERE id IN (" + ids + ") AND is_deleted = 0";

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        Map<Long, Map<String, Object>> contentMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("id")).longValue();
            contentMap.put(id, row);
        }

        List<RankingItemDTO> visibleItems = new ArrayList<>();
        for (RankingItemDTO item : items) {
            Map<String, Object> info = contentMap.get(item.getContentId());
            if (info == null) {
                continue;
            }
            item.setTitle((String) info.get("title"));
            item.setCoverUrl((String) info.get("cover_url"));
            item.setContentType(getTypeLabel(((Number) info.get("content_type")).intValue()));
            item.setSubTitle(getSubTitle(item.getContentId(), ((Number) info.get("content_type")).intValue()));
            visibleItems.add(item);
        }
        return visibleItems;
    }

    private String getTypeLabel(int type) {
        switch (type) {
            case 1:
                return "anime";
            case 3:
                return "comic";
            case 4:
                return "novel";
            case 5:
                return "music";
            default:
                return "unknown";
        }
    }

    private String getSubTitle(Long contentId, int contentType) {
        return "点击查看详情";
    }
}
