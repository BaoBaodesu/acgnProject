package com.acgn.service.impl;

import com.acgn.dto.NewAnimeConfig;
import com.acgn.dto.NewAnimeItem;
import com.acgn.dto.NewAnimeSeason;
import com.acgn.service.NewAnimeConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class NewAnimeConfigServiceImpl implements NewAnimeConfigService {

    private static final Map<String, String[]> TYPE_TAG_MAP = new HashMap<>();

    static {
        TYPE_TAG_MAP.put("continue", new String[]{"续作", "tag-continue"});
        TYPE_TAG_MAP.put("sequel", new String[]{"续作", "tag-continue"});
        TYPE_TAG_MAP.put("ongoing", new String[]{"续作", "tag-continue"});
        TYPE_TAG_MAP.put("new", new String[]{"新作", "tag-new"});
        TYPE_TAG_MAP.put("original", new String[]{"新作", "tag-new"});
        TYPE_TAG_MAP.put("fresh", new String[]{"新作", "tag-new"});
    }

    private static final Set<String> VALID_SEASONS = new HashSet<>(Arrays.asList("winter", "spring", "summer", "autumn"));

    private final ObjectMapper objectMapper;
    private final Path storageFile;

    public NewAnimeConfigServiceImpl(ObjectMapper mapper) {
        this.objectMapper = mapper.copy();
        this.storageFile = Paths.get(System.getProperty("user.dir"), "FileData", "new-anime.json");
    }

    @Override
    public synchronized NewAnimeConfig getConfig() {
        if (!Files.exists(storageFile)) {
            return buildDefaultConfig();
        }
        try {
            byte[] bytes = Files.readAllBytes(storageFile);
            if (bytes.length == 0) {
                return buildDefaultConfig();
            }
            NewAnimeConfig config = objectMapper.readValue(bytes, NewAnimeConfig.class);
            return normalizeConfig(config);
        } catch (IOException ex) {
            throw new IllegalStateException("读取新番配置失败", ex);
        }
    }

    @Override
    public synchronized NewAnimeConfig saveConfig(NewAnimeConfig config) {
        NewAnimeConfig normalized = normalizeConfig(config);
        try {
            Files.createDirectories(storageFile.getParent());
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(storageFile.toFile(), normalized);
            return normalized;
        } catch (IOException ex) {
            throw new IllegalStateException("保存新番配置失败", ex);
        }
    }

    private NewAnimeConfig buildDefaultConfig() {
        NewAnimeConfig config = new NewAnimeConfig();
        config.setTitle("本季新番");
        config.setSeasons(new ArrayList<>());
        config.setFallbackList(new ArrayList<>());
        return config;
    }

    private NewAnimeConfig normalizeConfig(NewAnimeConfig config) {
        if (config == null) {
            return buildDefaultConfig();
        }
        if (!StringUtils.hasText(config.getTitle())) {
            config.setTitle("本季新番");
        }
        if (config.getSeasons() == null) {
            config.setSeasons(new ArrayList<>());
        }
        config.getSeasons().forEach(this::normalizeSeason);
        if (CollectionUtils.isEmpty(config.getSeasons())) {
            config.setActiveSeasonId(null);
        } else if (!StringUtils.hasText(config.getActiveSeasonId())
                || config.getSeasons().stream().noneMatch(season -> season.getId().equals(config.getActiveSeasonId()))) {
            config.setActiveSeasonId(config.getSeasons().get(0).getId());
        }
        if (config.getFallbackList() == null) {
            config.setFallbackList(new ArrayList<>());
        } else {
            config.setFallbackList(normalizeItems(config.getFallbackList()));
        }
        return config;
    }

    private void normalizeSeason(NewAnimeSeason season) {
        if (season == null) {
            return;
        }
        if (!StringUtils.hasText(season.getId())) {
            season.setId(UUID.randomUUID().toString());
        }
        if (!StringUtils.hasText(season.getTitle())) {
            season.setTitle("本季新番");
        }
        if (!StringUtils.hasText(season.getSeasonKey()) || !VALID_SEASONS.contains(season.getSeasonKey())) {
            season.setSeasonKey(null);
        }
        season.setList(normalizeItems(season.getList()));
    }

    private List<NewAnimeItem> normalizeItems(List<NewAnimeItem> items) {
        List<NewAnimeItem> normalized = new ArrayList<>();
        if (items == null) {
            return normalized;
        }
        for (NewAnimeItem item : items) {
            if (item == null) {
                continue;
            }
            normalizeItem(item);
            normalized.add(item);
        }
        return normalized;
    }

    private void normalizeItem(NewAnimeItem item) {
        if (item.getId() == null && item.getAnimeId() != null) {
            item.setId(item.getAnimeId());
        }
        if (item.getAnimeId() == null && item.getId() != null) {
            item.setAnimeId(item.getId());
        }
        if (!StringUtils.hasText(item.getTitle())) {
            item.setTitle("未命名番剧");
        }
        if (!StringUtils.hasText(item.getCover()) && StringUtils.hasText(item.getCoverUrl())) {
            item.setCover(item.getCoverUrl());
        }
        if (!StringUtils.hasText(item.getCoverUrl()) && StringUtils.hasText(item.getCover())) {
            item.setCoverUrl(item.getCover());
        }
        if (!StringUtils.hasText(item.getType())) {
            item.setType("new");
        }
        applyTypeTag(item);
    }

    private void applyTypeTag(NewAnimeItem item) {
        String typeKey = Optional.ofNullable(item.getType()).orElse("").toLowerCase(Locale.ROOT);
        String[] resolved = TYPE_TAG_MAP.getOrDefault(typeKey, TYPE_TAG_MAP.get("new"));
        if (!StringUtils.hasText(item.getTag())) {
            item.setTag(resolved[0]);
        }
        if (!StringUtils.hasText(item.getTagClass())) {
            item.setTagClass(resolved[1]);
        }
    }
}
