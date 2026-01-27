package com.acgn.service.impl.portal;

import com.acgn.dto.HomePageConfigDTO;
import com.acgn.dto.HomePageContentSummary;
import com.acgn.dto.PageResult;
import com.acgn.entity.Content;
import com.acgn.entity.HomePageConfig;
import com.acgn.mapper.HomePageConfigMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.portal.HomePageConfigService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class HomePageConfigServiceImpl implements HomePageConfigService {

    private static final String STATUS_DRAFT = "draft";
    private static final String STATUS_PUBLISHED = "published";

    private final HomePageConfigMapper configMapper;
    private final ObjectMapper objectMapper;
    private final ContentService contentService;

    @Override
    public HomePageConfigDTO getDraftConfig() {
        HomePageConfig config = latestByStatus(STATUS_DRAFT);
        if (config == null) {
            config = latestByStatus(STATUS_PUBLISHED);
        }
        if (config == null) {
            return initConfig();
        }
        return toDto(config, defaultPayload());
    }

    @Override
    public HomePageConfigDTO initConfig() {
        HomePageConfig config = latestByStatus(STATUS_DRAFT);
        if (config == null) {
            config = latestByStatus(STATUS_PUBLISHED);
        }
        if (config != null) {
            return toDto(config, defaultPayload());
        }
        LocalDateTime now = LocalDateTime.now();
        HomePageConfig created = new HomePageConfig();
        created.setStatus(STATUS_DRAFT);
        created.setCreatedAt(now);
        created.setUpdatedAt(now);
        created.setPayloadJson(writePayload(defaultPayload()));
        try {
            configMapper.insert(created);
            return toDto(created, defaultPayload());
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，初始化默认配置失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    public HomePageConfigDTO saveDraft(Map<String, Object> payload) {
        try {
            HomePageConfig config = latestByStatus(STATUS_DRAFT);
            LocalDateTime now = LocalDateTime.now();
            if (config == null) {
                config = new HomePageConfig();
                config.setStatus(STATUS_DRAFT);
                config.setCreatedAt(now);
            }
            config.setUpdatedAt(now);
            config.setPayloadJson(writePayload(payload));
            if (config.getId() == null) {
                configMapper.insert(config);
            } else {
                configMapper.updateById(config);
            }
            return toDto(config, payload);
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，保存草稿失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    public HomePageConfigDTO publish(Map<String, Object> payload) {
        try {
            HomePageConfig config = latestByStatus(STATUS_DRAFT);
            LocalDateTime now = LocalDateTime.now();
            if (config == null) {
                config = new HomePageConfig();
                config.setCreatedAt(now);
            }
            config.setStatus(STATUS_PUBLISHED);
            config.setVersion(System.currentTimeMillis());
            config.setUpdatedAt(now);
            config.setPayloadJson(writePayload(payload));
            if (config.getId() == null) {
                configMapper.insert(config);
            } else {
                configMapper.updateById(config);
            }
            return toDto(config, payload);
        } catch (BadSqlGrammarException ex) {
            log.warn("home_page_config 表不存在或SQL异常，发布配置失败", ex);
            return toDto(null, defaultPayload());
        }
    }

    @Override
    public HomePageConfigDTO getPortalConfig() {
        HomePageConfig config = latestByStatus(STATUS_PUBLISHED);
        if (config == null) {
            config = latestByStatus(STATUS_DRAFT);
        }
        return toDto(config, defaultPayload());
    }

    @Override
    public PageResult<HomePageContentSummary> searchContent(Integer type, String keyword, int page, int pageSize) {
        Page<Content> data = contentService.lambdaQuery()
                .eq(type != null, Content::getContentType, type)
                .like(StringUtils.hasText(keyword), Content::getTitle, keyword)
                .orderByDesc(Content::getUpdateTime)
                .page(new Page<>(page, pageSize));

        List<HomePageContentSummary> summaries = new ArrayList<>();
        for (Content content : data.getRecords()) {
            HomePageContentSummary summary = new HomePageContentSummary();
            summary.setId(content.getId());
            summary.setContentType(content.getContentType());
            summary.setTitle(content.getTitle());
            summary.setStatus(content.getStatus());
            summary.setUpdateTime(content.getUpdateTime());
            summaries.add(summary);
        }

        return new PageResult<HomePageContentSummary>()
                .setTotal(data.getTotal())
                .setPage((int) data.getCurrent())
                .setPageSize((int) data.getSize())
                .setItems(summaries);
    }

    private HomePageConfig latestByStatus(String status) {
        try {
            return configMapper.selectOne(
                    Wrappers.<HomePageConfig>lambdaQuery()
                            .eq(HomePageConfig::getStatus, status)
                            .orderByDesc(HomePageConfig::getUpdatedAt)
                            .last("limit 1")
            );
        } catch (BadSqlGrammarException ex) {
            log.error("home_page_config 表不存在或SQL异常，请先执行数据库初始化脚本", ex);
            return null;
        }
    }

    private HomePageConfigDTO toDto(HomePageConfig config, Map<String, Object> fallbackPayload) {
        HomePageConfigDTO dto = new HomePageConfigDTO();
        if (config == null) {
            dto.setStatus(STATUS_DRAFT);
            dto.setPayload(fallbackPayload);
            return dto;
        }
        dto.setId(config.getId());
        dto.setVersion(config.getVersion());
        dto.setStatus(config.getStatus());
        dto.setCreatedAt(config.getCreatedAt());
        dto.setUpdatedAt(config.getUpdatedAt());
        dto.setPayload(readPayload(config.getPayloadJson(), fallbackPayload));
        return dto;
    }

    private Map<String, Object> readPayload(String json, Map<String, Object> fallbackPayload) {
        if (!StringUtils.hasText(json)) {
            return fallbackPayload;
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return CollectionUtils.isEmpty(parsed) ? fallbackPayload : parsed;
        } catch (Exception ex) {
            return fallbackPayload;
        }
    }

    private String writePayload(Map<String, Object> payload) {
        if (payload == null) {
            payload = defaultPayload();
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private Map<String, Object> defaultPayload() {
        Map<String, Object> payload = new HashMap<>();
        Map<String, Object> sections = new HashMap<>();
        sections.put("carousel", createEmptySection());
        sections.put("today-album", createEmptySection());
        sections.put("fortune-date", createEmptySection());
        sections.put("recommend", createEmptySection());
        sections.put("latest", createEmptySection());
        sections.put("hot-anime", createEmptySection());
        sections.put("hot-comic", createEmptySection());
        sections.put("hot-novel", createEmptySection());
        sections.put("game-center", createEmptySection());
        sections.put("news", createEmptySection());
        sections.put("ranking", createEmptySection());
        payload.put("sections", sections);
        return payload;
    }

    private Map<String, Object> createEmptySection() {
        Map<String, Object> section = new HashMap<>();
        section.put("items", new ArrayList<>());
        return section;
    }
}
