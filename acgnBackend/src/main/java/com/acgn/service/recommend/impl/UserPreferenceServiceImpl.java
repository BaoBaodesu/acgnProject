package com.acgn.service.recommend.impl;

import com.acgn.entity.UserTagPreference;
import com.acgn.mapper.UserTagPreferenceMapper;
import com.acgn.service.recommend.UserPreferenceService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class UserPreferenceServiceImpl implements UserPreferenceService {

    private static final Map<Integer, Double> ACTION_WEIGHT = new HashMap<>();
    private static final Map<String, Integer> TYPE_NUM_MAP = new HashMap<>();

    static {
        ACTION_WEIGHT.put(4, 3.0);
        ACTION_WEIGHT.put(3, 2.0);
        ACTION_WEIGHT.put(2, 1.5);
        ACTION_WEIGHT.put(1, 1.0);

        TYPE_NUM_MAP.put("anime", 1);
        TYPE_NUM_MAP.put("comic", 3);
        TYPE_NUM_MAP.put("novel", 4);
        TYPE_NUM_MAP.put("game", 5);
        TYPE_NUM_MAP.put("music", 6);
    }

    @Autowired
    private UserTagPreferenceMapper preferenceMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rebuildPreference(Long userId, String contentType) {
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        if (ctNum == null) {
            return;
        }

        String actionSql = "SELECT content_id, action, COUNT(*) AS cnt"
                + " FROM user_action"
                + " WHERE uid = ? AND content_type = ?"
                + " AND action IN (1,2,3,4)"
                + " AND created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)"
                + " GROUP BY content_id, action";
        List<Map<String, Object>> actions = jdbcTemplate.queryForList(actionSql, userId, ctNum);
        if (actions.isEmpty()) {
            return;
        }

        Map<Long, Double> contentScore = new HashMap<>();
        for (Map<String, Object> row : actions) {
            Long contentId = toLong(row.get("content_id"));
            int action = toInt(row.get("action"));
            long cnt = toLong(row.get("cnt"));
            double weight = ACTION_WEIGHT.getOrDefault(action, 1.0);
            contentScore.merge(contentId, weight * cnt, Double::sum);
        }

        Map<Long, Double> tagScore = new HashMap<>();
        Map<Long, String> tagNameMap = new HashMap<>();
        String tagSql = "SELECT ct.tag_id, t.name"
                + " FROM content_tag ct"
                + " JOIN tag t ON t.id = ct.tag_id"
                + " WHERE ct.content_id = ? AND ct.content_type = ?";
        for (Map.Entry<Long, Double> entry : contentScore.entrySet()) {
            List<Map<String, Object>> tags = jdbcTemplate.queryForList(tagSql, entry.getKey(), ctNum);
            for (Map<String, Object> tagRow : tags) {
                Long tagId = toLong(tagRow.get("tag_id"));
                String tagName = (String) tagRow.get("name");
                tagScore.merge(tagId, entry.getValue(), Double::sum);
                tagNameMap.put(tagId, tagName);
            }
        }
        if (tagScore.isEmpty()) {
            return;
        }

        double total = tagScore.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total == 0) {
            return;
        }

        List<UserTagPreference> list = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : tagScore.entrySet()) {
            UserTagPreference pref = new UserTagPreference();
            pref.setUserId(userId);
            pref.setContentType(contentType);
            pref.setTagId(entry.getKey());
            pref.setTagName(tagNameMap.get(entry.getKey()));
            pref.setScore(BigDecimal.valueOf(entry.getValue() / total)
                    .setScale(4, RoundingMode.HALF_UP));
            list.add(pref);
        }

        preferenceMapper.deleteByUserAndType(userId, contentType);
        preferenceMapper.batchReplace(list);
        log.debug("[Pref] rebuild userId={} type={} tags={}", userId, contentType, list.size());
    }

    @Override
    public Map<Long, Double> getPreferenceMap(Long userId, String contentType) {
        List<UserTagPreference> list = preferenceMapper.selectByUserAndType(userId, contentType);
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Double> map = new HashMap<>();
        for (UserTagPreference p : list) {
            map.put(p.getTagId(), p.getScore().doubleValue());
        }
        return map;
    }

    @Override
    public int countDistinctActions(Long userId, String contentType) {
        Integer ctNum = TYPE_NUM_MAP.get(contentType);
        if (ctNum == null) {
            return 0;
        }
        String sql = "SELECT COUNT(DISTINCT content_id)"
                + " FROM user_action"
                + " WHERE uid = ? AND content_type = ?"
                + " AND action IN (1,2,3,4)"
                + " AND created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)";
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, userId, ctNum);
        return cnt == null ? 0 : cnt;
    }

    @Override
    public void batchRebuildActive() {
        String userSql = "SELECT DISTINCT uid FROM user_action"
                + " WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
        List<Long> userIds = jdbcTemplate.queryForList(userSql, Long.class);
        String[] types = {"anime", "comic", "novel", "game", "music"};
        log.info("[Pref] batchRebuildActive 活跃用户数={}", userIds.size());
        for (Long uid : userIds) {
            for (String type : types) {
                try {
                    rebuildPreference(uid, type);
                } catch (Exception e) {
                    log.error("[Pref] rebuildPreference uid={} type={} error", uid, type, e);
                }
            }
        }
        log.info("[Pref] batchRebuildActive 完成");
    }

    private Long toLong(Object v) {
        if (v == null) {
            return 0L;
        }
        if (v instanceof Long) {
            return (Long) v;
        }
        return ((Number) v).longValue();
    }

    private int toInt(Object v) {
        if (v == null) {
            return 0;
        }
        return ((Number) v).intValue();
    }
}
