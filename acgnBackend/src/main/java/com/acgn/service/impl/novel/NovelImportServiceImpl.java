package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.ChapterChunk;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelImportServiceImpl implements NovelImportService {

    private final StorageService storageService;
    private final NovelService novelService;
    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;

    @Override
    @Transactional
    public NovelImportResult importFromFile(MultipartFile file, NovelImportOptions options) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (options == null || options.getNovelId() == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Novel novel = novelService.getById(options.getNovelId());
        if (novel == null) {
            throw new IllegalArgumentException("小说不存在");
        }
        ensureNovelContentConsistency(novel);

        String rawPath;
        try {
            rawPath = storageService.saveNovelRaw(file, options.getNovelId(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("原始文件保存失败", e);
        }

        String content = readText(file);
        List<ChapterChunk> chunks = splitChapters(content, options.resolvedPattern());
        if (CollectionUtils.isEmpty(chunks)) {
            throw new IllegalArgumentException("未解析到章节内容");
        }

        List<NovelChapter> existing = chapterService.listByNovel(novel.getId());
        Map<Integer, NovelChapter> byIndex = existing.stream()
                .collect(Collectors.toMap(NovelChapter::getChapterIndex, c -> c, (a, b) -> a));
        int maxIndex = existing.stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        int cleared = 0;
        if (options.getImportMode() == NovelImportOptions.ImportMode.CLEAR_AND_IMPORT) {
            List<Long> chapterIds = existing.stream().map(NovelChapter::getId).collect(Collectors.toList());
            if (!chapterIds.isEmpty()) {
                chapterContentService.removeByChapterIds(chapterIds);
                cleared = chapterIds.size();
            }
            chapterService.removeByNovelId(novel.getId());
            byIndex.clear();
            maxIndex = 0;
        }

        int inserted = 0;
        int replaced = 0;
        LocalDateTime now = LocalDateTime.now();

        for (ChapterChunk chunk : chunks) {
            int targetIndex = chunk.getIndex() != null ? chunk.getIndex() : 0;
            if (options.getImportMode() == NovelImportOptions.ImportMode.APPEND && options.isContinueIndex()) {
                targetIndex = ++maxIndex;
            } else if (targetIndex <= 0) {
                targetIndex = byIndex.size() + 1;
            }

            NovelChapter existingChapter = byIndex.get(targetIndex);
            if (existingChapter != null && options.getImportMode() == NovelImportOptions.ImportMode.REPLACE_SAME_INDEX) {
                existingChapter.setTitle(chunk.getTitle());
                existingChapter.setWordCount(chunk.getWordCount());
                existingChapter.setUpdateTime(now);
                chapterService.updateById(existingChapter);
                saveOrUpdateContent(existingChapter.getId(), chunk.getText());
                replaced++;
            } else if (existingChapter != null && options.getImportMode() == NovelImportOptions.ImportMode.APPEND) {
                targetIndex = ++maxIndex;
                NovelChapter chapter = buildChapter(novel.getId(), targetIndex, chunk, now);
                chapterService.save(chapter);
                saveOrUpdateContent(chapter.getId(), chunk.getText());
                inserted++;
            } else {
                NovelChapter chapter = existingChapter;
                if (chapter == null) {
                    chapter = buildChapter(novel.getId(), targetIndex, chunk, now);
                    chapterService.save(chapter);
                    inserted++;
                } else {
                    chapter.setTitle(chunk.getTitle());
                    chapter.setWordCount(chunk.getWordCount());
                    chapter.setUpdateTime(now);
                    chapterService.updateById(chapter);
                    replaced++;
                }
                saveOrUpdateContent(chapter.getId(), chunk.getText());
            }
            if (targetIndex > maxIndex) {
                maxIndex = targetIndex;
            }
        }

        refreshNovelStats(novel.getId());

        return NovelImportResult.builder()
                .novelId(novel.getId())
                .totalParsed(chunks.size())
                .inserted(inserted)
                .replaced(replaced)
                .cleared(cleared)
                .rawPath(rawPath)
                .build();
    }

    private void ensureNovelContentConsistency(Novel novel) {
        if (novel == null || novel.getId() == null) {
            return;
        }
        Content content = contentService.getById(novel.getId());
        if (content == null) {
            Content created = new Content();
            created.setId(novel.getId());
            created.setTitle(novel.getTitle());
            created.setContentType(ContentType.NOVEL.getCode());
            created.setStatus(novel.getStatus());
            contentService.save(created);
        }
        ContentStats stats = statsService.getById(novel.getId());
        if (stats == null) {
            ContentStats createdStats = new ContentStats();
            createdStats.setContentId(novel.getId());
            createdStats.setContentType(ContentType.NOVEL.getCode());
            createdStats.setViewCount(0L);
            createdStats.setLikeCount(0L);
            createdStats.setCollectCount(0L);
            createdStats.setShareCount(0L);
            createdStats.setCommentCount(0L);
            statsService.save(createdStats);
        }
    }

    private void refreshNovelStats(Long novelId) {
        List<NovelChapter> all = chapterService.listByNovel(novelId);
        all.sort(Comparator.comparing(NovelChapter::getChapterIndex));
        long totalWords = all.stream()
                .map(NovelChapter::getWordCount)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
        Novel update = new Novel();
        update.setId(novelId);
        update.setWordCount(totalWords);
        update.setTotalChapters(all.size());
        if (!all.isEmpty()) {
            NovelChapter last = all.get(all.size() - 1);
            update.setLatestChapterId(last.getId());
            update.setLatestChapterTitle(last.getTitle());
            update.setLatestUpdateTime(LocalDateTime.now());
        }
        novelService.updateById(update);
    }

    private void saveOrUpdateContent(Long chapterId, String text) {
        Optional<NovelChapterContent> existing = chapterContentService.findByChapterId(chapterId);
        NovelChapterContent content = existing.orElseGet(NovelChapterContent::new);
        content.setChapterId(chapterId);
        content.setContentText(text);
        if (content.getId() == null) {
            chapterContentService.save(content);
        } else {
            chapterContentService.updateById(content);
        }
    }

    private NovelChapter buildChapter(Long novelId, int index, ChapterChunk chunk, LocalDateTime now) {
        NovelChapter chapter = new NovelChapter();
        chapter.setNovelId(novelId);
        chapter.setChapterIndex(index);
        chapter.setTitle(chunk.getTitle());
        chapter.setIsVip(0);
        chapter.setWordCount(chunk.getWordCount());
        chapter.setPublishTime(now);
        return chapter;
    }

    private String readText(MultipartFile file) {
        String ext = getExt(file.getOriginalFilename());
        if (!"txt".equals(ext)) {
            throw new IllegalArgumentException("暂不支持的小说格式: " + ext);
        }
        try {
            byte[] bytes = file.getBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取小说文件失败", e);
        }
    }

    private List<ChapterChunk> splitChapters(String text, String pattern) {
        List<ChapterChunk> chapters = new ArrayList<>();
        if (!StringUtils.hasText(text)) {
            return chapters;
        }
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher m = p.matcher(text);
        List<Integer> starts = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        while (m.find()) {
            starts.add(m.start());
            titles.add(m.group().trim());
        }
        if (starts.isEmpty()) {
            chapters.add(new ChapterChunk(1, "第1章", text.trim(), countWords(text)));
            return chapters;
        }
        for (int i = 0; i < starts.size(); i++) {
            int start = starts.get(i);
            int end = (i + 1 < starts.size()) ? starts.get(i + 1) : text.length();
            String title = titles.get(i);
            String body = text.substring(start, end).trim();
            chapters.add(new ChapterChunk(i + 1, title, body, countWords(body)));
        }
        return chapters;
    }

    private long countWords(String text) {
        if (!StringUtils.hasText(text)) {
            return 0;
        }
        String normalized = text.replaceAll("\\s+", "");
        return normalized.length();
    }

    private String getExt(String name) {
        if (name == null) {
            return "";
        }
        int i = name.lastIndexOf('.') + 1;
        if (i <= 0 || i >= name.length()) {
            return "";
        }
        return name.substring(i).toLowerCase(Locale.ROOT);
    }
}
