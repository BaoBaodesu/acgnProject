package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.NovelVolume;
import com.acgn.entity.Tag;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.NovelVolumeService;
import com.acgn.service.tag.ContentTagService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.servlet.HandlerMapping;

import javax.servlet.http.HttpServletRequest;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/portal/novels")
@RequiredArgsConstructor
public class NovelPortalController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final ContentService contentService;
    private final ContentStatsService contentStatsService;
    private final ContentTagService contentTagService;
    private final NovelVolumeService volumeService;

    @GetMapping("/page")
    public CustomResponse<IPage<NovelSummaryResponse>> page(@RequestParam(value = "page", required = false) Long page,
                                                            @RequestParam(value = "pageNum", required = false) Long pageNum,
                                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(required = false) String title,
                                                            @RequestParam(required = false) String author,
                                                            @RequestParam(required = false) String category,
                                                            @RequestParam(required = false) String sort,
                                                            @RequestParam(required = false) Integer status) {
        long pageIndex = resolvePage(page, pageNum);
        Page<Novel> pageResult = novelService.pageQueryVisible(new Page<>(pageIndex, pageSize),
                keyword, title, author, category, status, sort);
        List<Long> contentIds = pageResult.getRecords().stream().map(Novel::getId).collect(Collectors.toList());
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
                                                                  @RequestParam(required = false) Integer status) {
        return page(page, pageNum, pageSize, keyword, title, author, category, sort, status);
    }

    @GetMapping("/{id:\\d+}")
    public CustomResponse<NovelDetailResponse> detail(@PathVariable Long id) {
        if (id == null) return CustomResponse.error("缺少小说ID");
        Novel novel = novelService.getById(id);
        if (novel == null) return CustomResponse.error("小说不存在");
        if (isOffShelf(novel)) return CustomResponse.error("小说已下架");
        Content content = contentService.getById(id);
        ContentStats stats = contentStatsService.getById(id);
        List<Tag> tags = contentTagService.listTags(id, ContentType.NOVEL.getCode());
        return CustomResponse.success(toDetail(novel, content, stats, tags));
    }

    @GetMapping("/{id:\\d+}/volumes")
    public CustomResponse<List<NovelVolume>> volumes(@PathVariable Long id) {
        return CustomResponse.success(volumeService.listByNovel(id));
    }

    @GetMapping("/{id:\\d+}/chapters")
    public CustomResponse<List<NovelChapter>> chapters(@PathVariable Long id,
                                                       @RequestParam(value = "volumeId", required = false) Long volumeId) {
        if (id == null) return CustomResponse.error("缺少小说ID");
        Novel novel = novelService.getById(id);
        if (novel == null) return CustomResponse.error("小说不存在");
        if (isOffShelf(novel)) return CustomResponse.error("小说已下架");
        if (volumeId != null) {
            return CustomResponse.success(chapterService.listByVolume(id, volumeId));
        }
        return CustomResponse.success(chapterService.listByNovel(id));
    }

    @GetMapping("/chapters/{chapterId:\\d+}/content")
    public CustomResponse<NovelChapterContentResponse> chapterContent(@PathVariable Long chapterId) {
        if (chapterId == null) return CustomResponse.error("缺少章节信息");
        NovelChapter chapter = chapterService.getById(chapterId);
        Optional<NovelChapterContent> contentOpt = chapterContentService.findByChapterId(chapterId);
        NovelChapterContent content = contentOpt.orElse(null);

        NovelChapterContentResponse response = new NovelChapterContentResponse();
        response.setChapterId(chapterId);
        response.setContentText(content == null ? "" : content.getContentText());
        response.setRenderType(content == null || content.getRenderType() == null ? "TEXT" : content.getRenderType());
        response.setResourcePath(content == null ? "" : content.getResourcePath());

        if (chapter != null && content != null && "EPUB_HTML".equalsIgnoreCase(content.getRenderType()) && chapter.getVolumeId() != null) {
            NovelVolume volume = volumeService.getById(chapter.getVolumeId());
            if (volume != null) {
                String base = "/portal/novels/" + chapter.getNovelId() + "/volumes/" + chapter.getVolumeId() + "/res/";
                response.setResourceUrl(base + content.getResourcePath());
                response.setContentRootUrl(base + safe(volume.getContentRoot()));
                response.setCoverUrl(base + safe(volume.getCoverRelPath()));
            }
        }
        return CustomResponse.success(response);
    }

    @GetMapping("/{novelId:\\d+}/volumes/{volumeId:\\d+}/res/**")
    public ResponseEntity<Resource> volumeResource(NativeWebRequest webRequest,
                                                   @PathVariable Long novelId,
                                                   @PathVariable Long volumeId) {
        NovelVolume volume = volumeService.getById(volumeId);
        if (volume == null || !novelId.equals(volume.getNovelId())) {
            return ResponseEntity.notFound().build();
        }
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String path = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String prefix = "/portal/novels/" + novelId + "/volumes/" + volumeId + "/res/";
        String relPath = path.substring(path.indexOf(prefix) + prefix.length());

        Path root = Paths.get(volume.getExtractRootPath()).toAbsolutePath().normalize();
        Path target = root.resolve(relPath).normalize();
        if (!target.startsWith(root) || !target.toFile().exists() || !target.toFile().isFile()) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType = resolveMediaType(target.getFileName().toString());
        CacheControl cacheControl = mediaType.equals(MediaType.TEXT_HTML)
                ? CacheControl.noCache()
                : CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, mediaType.toString())
                .cacheControl(cacheControl)
                .body(new FileSystemResource(target.toFile()));
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private MediaType resolveMediaType(String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase();
        if (lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".xhtml")) return MediaType.TEXT_HTML;
        if (lower.endsWith(".css")) return MediaType.valueOf("text/css");
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".svg")) return MediaType.valueOf("image/svg+xml");
        return MediaType.APPLICATION_OCTET_STREAM;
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
        summary.setCategory(novel.getCategory());
        if (!CollectionUtils.isEmpty(contents)) {
            contents.stream().filter(content -> content.getId().equals(novel.getId())).findFirst().ifPresent(content -> {
                summary.setCoverUrl(content.getCoverUrl());
                if (summary.getTitle() == null) summary.setTitle(content.getTitle());
            });
        }
        if (!CollectionUtils.isEmpty(statsList)) {
            statsList.stream().filter(stats -> stats.getContentId().equals(novel.getId())).findFirst().ifPresent(stats -> {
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
        detail.setCreateTime(novel.getCreateTime());
        detail.setUpdateTime(novel.getUpdateTime());
        if (content != null) {
            detail.setCoverUrl(content.getCoverUrl());
            if (detail.getTitle() == null) detail.setTitle(content.getTitle());
        }
        if (stats != null) {
            detail.setViewCount(stats.getViewCount());
            detail.setLikeCount(stats.getLikeCount());
            detail.setFavoriteCount(stats.getCollectCount());
        }
        detail.setTags(tags == null ? Collections.emptyList() : tags.stream().map(Tag::getName).collect(Collectors.toList()));
        return detail;
    }

    private boolean isOffShelf(Novel novel) {
        return novel != null && novel.getStatus() != null && novel.getStatus() == NovelStatusEnum.OFF_SHELF.getCode();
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
        private String category;
        private Long viewCount;
        private Long likeCount;
        private Long favoriteCount;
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
        private String contentText;
        private String renderType;
        private String resourcePath;
        private String resourceUrl;
        private String contentRootUrl;
        private String coverUrl;
    }

    private long resolvePage(Long page, Long pageNum) {
        if (page != null && page > 0) return page;
        if (pageNum != null && pageNum > 0) return pageNum;
        return 1L;
    }
}
