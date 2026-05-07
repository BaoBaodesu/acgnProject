package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.Tag;
import com.acgn.entity.NovelVolume;
import com.acgn.mapper.NovelVolumeMapper;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.storage.StorageService;
import com.acgn.util.EpubSanitizer;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Collections;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/portal/novels")
@RequiredArgsConstructor
public class NovelPortalController {

    private static final Duration NOVEL_DETAIL_CACHE_TTL = Duration.ofSeconds(300);
    private static final Duration NOVEL_CHAPTERS_CACHE_TTL = Duration.ofSeconds(180);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final ContentService contentService;
    private final ContentStatsService contentStatsService;
    private final ContentTagService contentTagService;
    private final StorageService storageService;
    private final NovelVolumeMapper novelVolumeMapper;
    private final PortalCacheService portalCacheService;

    @GetMapping("/page")
    public CustomResponse<IPage<NovelSummaryResponse>> page(@RequestParam(value = "page", required = false) Long page,
                                                            @RequestParam(value = "pageNum", required = false) Long pageNum,
                                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(required = false) String title,
                                                            @RequestParam(required = false) String author,
                                                            @RequestParam(required = false) String category,
                                                            @RequestParam(required = false) String sort,
                                                            @RequestParam(required = false) Integer status,
                                                            @RequestParam(required = false) String tags) {
        long pageIndex = resolvePage(page, pageNum);
        Page<Novel> pageResult = novelService.pageQueryVisible(new Page<>(pageIndex, pageSize),
                keyword, title, author, category, status, sort, tags);
        List<Long> contentIds = pageResult.getRecords().stream()
                .map(Novel::getId)
                .collect(Collectors.toList());
        List<Content> contents = contentIds.isEmpty() ? Collections.emptyList() : contentService.listByIds(contentIds);
        List<ContentStats> statsList = contentIds.isEmpty() ? Collections.emptyList() : contentStatsService.listByIds(contentIds);
        IPage<NovelSummaryResponse> result = pageResult.convert(novel -> toSummary(novel, contents, statsList));
        return CustomResponse.success(result);
    }

    @GetMapping
    public CustomResponse<IPage<NovelSummaryResponse>> pageByPath(@RequestParam(value = "page", required = false) Long page,
                                                                  @RequestParam(value = "pageNum", required = false) Long pageNum,
                                                                  @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) String title,
                                                                  @RequestParam(required = false) String author,
                                                                  @RequestParam(required = false) String category,
                                                                  @RequestParam(required = false) String sort,
                                                                  @RequestParam(required = false) Integer status,
                                                                  @RequestParam(required = false) String tags) {
        return page(page, pageNum, pageSize, keyword, title, author, category, sort, status, tags);
    }

    @GetMapping("/{id:\\d+}")
    public CustomResponse<NovelDetailResponse> detail(@PathVariable Long id) {
        if (id == null) {
            return CustomResponse.error("missing novel id");
        }
        Novel novel = novelService.getById(id);
        if (novel == null) {
            return CustomResponse.error("novel not found");
        }
        if (isOffShelf(novel)) {
            return CustomResponse.error("novel is off shelf");
        }

        NovelDetailResponse cached = portalCacheService.getOrLoad(
                PortalCacheKey.novelDetail(id),
                NOVEL_DETAIL_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                NovelDetailResponse.class,
                () -> loadNovelDetail(novel)
        );
        if (cached == null) {
            return CustomResponse.error("novel not found");
        }
        return CustomResponse.success(cached);
    }

    private NovelDetailResponse loadNovelDetail(Novel novel) {
        if (novel == null || novel.getId() == null) {
            return null;
        }
        Long novelId = novel.getId();
        Content content = contentService.getById(novelId);
        ContentStats stats = contentStatsService.getById(novelId);
        List<Tag> tags = contentTagService.listTags(novelId, ContentType.NOVEL.getCode());
        return toDetail(novel, content, stats, tags);
    }

    @GetMapping("/{id:\\d+}/chapters")
    public CustomResponse<List<NovelChapter>> chapters(@PathVariable Long id) {
        if (id == null) {
            return CustomResponse.error("missing novel id");
        }
        Novel novel = novelService.getById(id);
        if (novel == null) {
            return CustomResponse.error("novel not found");
        }
        if (isOffShelf(novel)) {
            return CustomResponse.error("novel is off shelf");
        }

        List<NovelChapter> cached = portalCacheService.getOrLoad(
                PortalCacheKey.novelChapters(id),
                NOVEL_CHAPTERS_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                new com.fasterxml.jackson.core.type.TypeReference<List<NovelChapter>>() {
                },
                () -> chapterService.listByNovelPublished(id)
        );
        if (cached == null) {
            return CustomResponse.error("novel not found");
        }
        return CustomResponse.success(cached);
    }
    @GetMapping("/{id:\\d+}/volumes")
    public CustomResponse<List<VolumeWithChaptersResponse>> volumes(@PathVariable Long id) {
        if (id == null) {
            return CustomResponse.error("缺少小说ID");
        }
        Novel novel = novelService.getById(id);
        if (novel == null) {
            return CustomResponse.error("小说不存在");
        }
        if (isOffShelf(novel)) {
            return CustomResponse.error("小说已下架");
        }

        List<NovelVolume> volumeList = novelVolumeMapper.selectByNovelId(id);
        List<NovelChapter> allChapters = chapterService.listByNovelPublished(id);

        java.util.Map<Long, List<NovelChapter>> byVolume = allChapters.stream()
                .filter(c -> c.getVolumeId() != null)
                .collect(Collectors.groupingBy(NovelChapter::getVolumeId));

        List<NovelChapter> orphans = allChapters.stream()
                .filter(c -> c.getVolumeId() == null)
                .collect(Collectors.toList());

        List<VolumeWithChaptersResponse> result = new java.util.ArrayList<VolumeWithChaptersResponse>();

        for (NovelVolume vol : volumeList) {
            VolumeWithChaptersResponse r = new VolumeWithChaptersResponse();
            r.setId(vol.getId());
            r.setTitle(vol.getTitle());
            r.setVolumeIndex(vol.getVolumeIndex());
            r.setSourceType(vol.getSourceType());
            if (StringUtils.hasText(vol.getCoverRelPath())) {
                r.setCoverUrl(buildResUrl(id, vol.getId(), vol.getCoverRelPath()));
            }
            r.setChapters(byVolume.getOrDefault(vol.getId(), Collections.emptyList()));
            result.add(r);
        }

        if (!orphans.isEmpty()) {
            VolumeWithChaptersResponse noVol = new VolumeWithChaptersResponse();
            noVol.setId(null);
            noVol.setTitle("正文");
            noVol.setVolumeIndex(0);
            noVol.setSourceType(0);
            noVol.setChapters(orphans);
            result.add(0, noVol);
        }

        return CustomResponse.success(result);
    }

    @GetMapping("/chapters/{chapterId:\\d+}/content")
    public CustomResponse<NovelChapterContentResponse> chapterContent(@PathVariable Long chapterId) {
        if (chapterId == null) {
            return CustomResponse.error("缺少章节信息");
        }
        NovelChapter chapter = chapterService.getById(chapterId);
        if (chapter == null) {
            return CustomResponse.error("章节不存在");
        }
        Optional<NovelChapterContent> content = chapterContentService.findByChapterId(chapterId);
        NovelChapterContentResponse response = new NovelChapterContentResponse();
        response.setChapterId(chapterId);
        response.setNovelId(chapter.getNovelId());
        response.setVolumeId(chapter.getVolumeId() == null ? 1L : chapter.getVolumeId());
        parseChapterContentPayload(response, content.map(NovelChapterContent::getContentText).orElse(""));
        return CustomResponse.success(response);
    }

    @GetMapping("/{novelId:\\d+}/volumes/{volumeId:\\d+}/res/**")
    public ResponseEntity<?> volumeResource(@PathVariable Long novelId,
                                                   @PathVariable Long volumeId,
                                                   javax.servlet.http.HttpServletRequest request) throws java.io.IOException {
        String uri = request.getRequestURI();
        String prefix = "/portal/novels/" + novelId + "/volumes/" + volumeId + "/res/";
        int start = uri.indexOf(prefix);
        if (start < 0) {
            return ResponseEntity.notFound().build();
        }
        String relPath = uri.substring(start + prefix.length());
        relPath = URLDecoder.decode(relPath, StandardCharsets.UTF_8.name());
        Path root = storageService.resolveNovelExtractRoot(novelId, volumeId).toAbsolutePath().normalize();
        Path resolved = root.resolve(relPath).normalize();
        if (!resolved.startsWith(root)) {
            return ResponseEntity.status(403).build();
        }
        if (!Files.exists(resolved) || Files.isDirectory(resolved)) {
            if (isStaticAsset(relPath)) {
                String alt = relPath.contains("images/") ? relPath.replace("images/", "image/")
                        : relPath.contains("image/") ? relPath.replace("image/", "images/") : relPath;
                if (!alt.equals(relPath)) {
                    Path altResolved = root.resolve(alt).normalize();
                    if (altResolved.startsWith(root) && Files.exists(altResolved) && !Files.isDirectory(altResolved)) {
                        resolved = altResolved;
                        relPath = alt;
                    }
                }
            }
        }
        if (!Files.exists(resolved) || Files.isDirectory(resolved)) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType = MediaTypeFactory.getMediaType(resolved.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        CacheControl cache = isStaticAsset(relPath)
                ? CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic()
                : CacheControl.noCache();
        if (isTextAsset(relPath)) {
            byte[] rawBytes = Files.readAllBytes(resolved);
            String text = EpubSanitizer.decodeText(rawBytes);
            byte[] utf8Bytes = text.getBytes(StandardCharsets.UTF_8);
            String contentType = resolveContentType(resolved, mediaType);
            if (!contentType.toLowerCase().contains("charset=")) {
                contentType = contentType + ";charset=UTF-8";
            }
            return ResponseEntity.ok()
                    .cacheControl(cache)
                    .header(HttpHeaders.CONTENT_TYPE, contentType)
                    .body(utf8Bytes);
        }
        return ResponseEntity.ok()
                .cacheControl(cache)
                .header(HttpHeaders.CONTENT_TYPE, resolveContentType(resolved, mediaType))
                .body(new FileSystemResource(resolved.toFile()));
    }

    private void parseChapterContentPayload(NovelChapterContentResponse response, String raw) {
        if (!StringUtils.hasText(raw)) {
            response.setRenderType("TEXT");
            response.setContentText("");
            return;
        }
        String[] lines = raw.split("\n");
        if (lines.length >= 3 && lines[0].startsWith("renderType=EPUB_HTML")) {
            String coverRelPath = lines[1].replace("coverRelPath=", "").trim();
            String contentRoot = "";
            String resourcePath;
            if (lines.length >= 4 && lines[2].startsWith("contentRoot=")) {
                contentRoot = lines[2].replace("contentRoot=", "").trim();
                resourcePath = lines[3].replace("resourcePath=", "").trim();
            } else {
                resourcePath = lines[2].replace("resourcePath=", "").trim();
            }
            response.setRenderType("EPUB_HTML");
            response.setResourceUrl(buildResUrl(response.getNovelId(), response.getVolumeId(), resourcePath));
            String crUrl = buildResUrl(response.getNovelId(), response.getVolumeId(), contentRoot);
            response.setContentRootUrl(crUrl.isEmpty() || crUrl.endsWith("/") ? crUrl : crUrl + "/");
            if (StringUtils.hasText(coverRelPath)) {
                response.setCoverUrl(buildResUrl(response.getNovelId(), response.getVolumeId(), coverRelPath));
            }
            response.setContentText("");
            return;
        }
        response.setRenderType("TEXT");
        if (raw.startsWith("renderType=TEXT\n")) {
            response.setContentText(raw.substring("renderType=TEXT\n".length()));
        } else {
            response.setContentText(raw);
        }
    }

    private String buildResUrl(Long novelId, Long volumeId, String resourcePath) {
        String normalized = resourcePath == null ? "" : resourcePath.replace("\\", "/").replaceAll("^/+", "");
        if (StringUtils.hasText(normalized)) {
            String[] parts = normalized.split("/");
            normalized = java.util.Arrays.stream(parts)
                    .map(part -> {
                        try {
                            return URLEncoder.encode(part, StandardCharsets.UTF_8.name()).replace("+", "%20");
                        } catch (Exception e) {
                            return part;
                        }
                    })
                    .collect(Collectors.joining("/"));
        }
        return "/portal/novels/" + novelId + "/volumes/" + volumeId + "/res/" + normalized;
    }

    private String resolveContentType(Path file, MediaType fallback) {
        String name = file.getFileName() == null ? "" : file.getFileName().toString().toLowerCase();
        if (name.endsWith(".html") || name.endsWith(".htm") || name.endsWith(".xhtml")) {
            return "text/html;charset=UTF-8";
        }
        if (name.endsWith(".css")) {
            return "text/css;charset=UTF-8";
        }
        return fallback.toString();
    }

    private boolean isStaticAsset(String path) {
        String value = path == null ? "" : path.toLowerCase();
        return value.endsWith(".css") || value.endsWith(".jpg") || value.endsWith(".jpeg")
                || value.endsWith(".png") || value.endsWith(".gif") || value.endsWith(".svg") || value.endsWith(".webp");
    }

    private boolean isTextAsset(String path) {
        String value = path == null ? "" : path.toLowerCase();
        return value.endsWith(".html")
                || value.endsWith(".htm")
                || value.endsWith(".xhtml")
                || value.endsWith(".xml")
                || value.endsWith(".css")
                || value.endsWith(".js")
                || value.endsWith(".txt");
    }

    private NovelSummaryResponse toSummary(Novel novel, List<Content> contents, List<ContentStats> statsList) {
        NovelSummaryResponse summary = new NovelSummaryResponse();
        summary.setId(novel.getId());
        summary.setTitle(novel.getTitle());
        summary.setAuthor(novel.getAuthor());
        summary.setStatus(novel.getStatus());
        summary.setWordCount(novel.getWordCount());
        summary.setTotalChapters(novel.getTotalChapters());
        summary.setLatestChapterTitle(novel.getLatestChapterTitle());
        summary.setLatestChapterId(novel.getLatestChapterId());
        summary.setLatestUpdateTime(novel.getLatestUpdateTime());
        summary.setCreateTime(novel.getCreateTime());
        summary.setUpdateTime(novel.getUpdateTime());
        summary.setCategory(novel.getCategory());
        List<Tag> tags = contentTagService.listTags(novel.getId(), ContentType.NOVEL.getCode());
        if (tags != null && !tags.isEmpty()) {
            summary.setTags(tags.stream()
                    .map(Tag::getName)
                    .filter(name -> name != null && !name.trim().isEmpty())
                    .collect(Collectors.toList()));
        } else {
            summary.setTags(java.util.Collections.emptyList());
        }
        if (!CollectionUtils.isEmpty(contents)) {
            contents.stream()
                    .filter(content -> content.getId().equals(novel.getId()))
                    .findFirst()
                    .ifPresent(content -> {
                        summary.setCoverUrl(content.getCoverUrl());
                        if (summary.getTitle() == null) {
                            summary.setTitle(content.getTitle());
                        }
                    });
        }
        if (!CollectionUtils.isEmpty(statsList)) {
            statsList.stream()
                    .filter(stats -> stats.getContentId().equals(novel.getId()))
                    .findFirst()
                    .ifPresent(stats -> {
                        summary.setViewCount(stats.getViewCount());
                        summary.setLikeCount(stats.getLikeCount());
                        summary.setFavoriteCount(stats.getCollectCount());
                    });
        }
        return summary;
    }

    private NovelDetailResponse toDetail(Novel novel, Content content, ContentStats stats, List<Tag> tags) {
        NovelDetailResponse detail = new NovelDetailResponse();
        detail.setId(novel.getId());
        detail.setTitle(novel.getTitle());
        detail.setAuthor(novel.getAuthor());
        detail.setStatus(novel.getStatus());
        detail.setWordCount(novel.getWordCount());
        detail.setTotalChapters(novel.getTotalChapters());
        detail.setLatestChapterTitle(novel.getLatestChapterTitle());
        detail.setLatestChapterId(novel.getLatestChapterId());
        detail.setLatestUpdateTime(novel.getLatestUpdateTime());
        detail.setCategory(novel.getCategory());
        detail.setDescription(novel.getDescription());
        detail.setCreateTime(novel.getCreateTime());
        detail.setUpdateTime(novel.getUpdateTime());
        if (content != null) {
            detail.setCoverUrl(content.getCoverUrl());
            if (detail.getTitle() == null) {
                detail.setTitle(content.getTitle());
            }
        }
        if (stats != null) {
            detail.setViewCount(stats.getViewCount());
            detail.setLikeCount(stats.getLikeCount());
            detail.setFavoriteCount(stats.getCollectCount());
        }
        if (tags == null) {
            detail.setTags(Collections.emptyList());
        } else {
            detail.setTags(tags.stream().map(Tag::getName).collect(Collectors.toList()));
        }
        return detail;
    }

    private boolean isOffShelf(Novel novel) {
        return novel != null
                && novel.getStatus() != null
                && novel.getStatus() == NovelStatusEnum.OFF_SHELF.getCode();
    }

    @Data
    public static class VolumeWithChaptersResponse {
        private Long id;
        private String title;
        private Integer volumeIndex;
        private String coverUrl;
        private Integer sourceType;
        private List<NovelChapter> chapters;
    }

    @Data
    public static class NovelSummaryResponse {
        private Long id;
        private String title;
        private String author;
        private String coverUrl;
        private Integer status;
        private Long wordCount;
        private Integer totalChapters;
        private String latestChapterTitle;
        private Long latestChapterId;
        private java.time.LocalDateTime latestUpdateTime;
        private java.time.LocalDateTime createTime;
        private java.time.LocalDateTime updateTime;
        private String category;
        private Long viewCount;
        private Long likeCount;
        private Long favoriteCount;
        private List<String> tags;
    }

    @Data
    public static class NovelDetailResponse {
        private Long id;
        private String title;
        private String author;
        private String coverUrl;
        private Integer status;
        private Long wordCount;
        private Integer totalChapters;
        private String latestChapterTitle;
        private Long latestChapterId;
        private java.time.LocalDateTime latestUpdateTime;
        private String category;
        private String description;
        private Long viewCount;
        private Long likeCount;
        private Long favoriteCount;
        private java.time.LocalDateTime createTime;
        private java.time.LocalDateTime updateTime;
        private List<String> tags;
    }

    @Data
    public static class NovelChapterContentResponse {
        private Long chapterId;
        private Long novelId;
        private Long volumeId;
        private String renderType;
        private String contentText;
        private String resourceUrl;
        private String contentRootUrl;
        private String coverUrl;
    }

    private long resolvePage(Long page, Long pageNum) {
        if (page != null && page > 0) {
            return page;
        }
        if (pageNum != null && pageNum > 0) {
            return pageNum;
        }
        return 1L;
    }
}
