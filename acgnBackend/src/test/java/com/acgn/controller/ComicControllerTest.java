package com.acgn.controller;

import com.acgn.controller.ComicController.CreateChapterRequest;
import com.acgn.controller.ComicController.CreateComicRequest;
import com.acgn.controller.ComicController.CreatePageRequest;
import com.acgn.controller.ComicController.PageTurnDirection;
import com.acgn.controller.ComicController.ReadingMode;
import com.acgn.controller.ComicController.ReorderChaptersRequest;
import com.acgn.controller.ComicController.ReorderPagesRequest;
import com.acgn.controller.ComicController.UpdateChapterRequest;
import com.acgn.controller.ComicController.UpdateComicRequest;
import com.acgn.controller.ComicController.UpdatePageRequest;
import com.acgn.controller.ComicController.UpdateReadingDirectionRequest;

import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.ComicPage;
import com.acgn.entity.Content;
import com.acgn.entity.Tag;

import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicPageService;
import com.acgn.service.comic.ComicService;
import com.acgn.service.content.ContentService;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.storage.dto.ComicArchiveResult;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.service.tag.ContentTagService;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.http.MediaType;

import org.springframework.mock.web.MockMultipartFile;

import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@Rollback(true)
class ComicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean private ComicService comicService;
    @MockBean private ComicChapterService chapterService;
    @MockBean private ComicPageService pageService;
    @MockBean private ContentService contentService;
    @MockBean private StorageService storageService;
    @MockBean private ContentUpdateNotifyService contentUpdateNotifyService;
    @MockBean private ContentTagService contentTagService;
    @MockBean private ContentWeeklyScheduleService scheduleService;

    @BeforeEach
    void setup() {
        when(contentTagService.listTags(anyLong(), anyInt())).thenReturn(Collections.emptyList());
    }

    private void print(String title, MvcResult result) throws Exception {
        System.out.println("\n========== " + title + " ==========");
        System.out.println(result.getResponse().getContentAsString());
        System.out.println("====================================\n");
    }

    // ------------------------ 测试用例开始 ------------------------

    @Test
    void shouldCreateComic() throws Exception {
        long comicId = 1L;

        when(comicService.createWithContent(
                any(Comic.class),
                nullable(Long.class),
                anyString(),
                anyString(),
                nullable(Integer.class),
                ArgumentMatchers.<List<Tag>>any()
        ))
                .thenReturn(comicId);

        CreateComicRequest req = new CreateComicRequest();
        req.setSourceType(1);
        req.setSeriesType(1);
        req.setStatus(1);
        req.setTitle("Sample Comic");
        req.setCoverUrl("/cover/sample.jpg");
        req.setReadingMode(ReadingMode.HORIZONTAL_FLIP);
        req.setPageTurnDirection(PageTurnDirection.NORMAL);
        mockComicDetail(comicId, Collections.emptyList());

        MvcResult res = mockMvc.perform(post("/comics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldCreateComic", res);
    }

    @Test
    void shouldUpdateComic() throws Exception {
        long comicId = 2L;

        when(comicService.updateWithContent(
                any(Comic.class),
                nullable(Long.class),
                anyString(),
                anyString(),
                nullable(Integer.class),
                ArgumentMatchers.<List<Tag>>any()
        ))
                .thenReturn(true);

        mockComicDetail(comicId, Collections.emptyList());

        UpdateComicRequest req = new UpdateComicRequest();
        req.setTitle("Updated!");
        req.setCoverUrl("/cover/u.jpg");
        req.setStatus(2);
        req.setReadingMode(ReadingMode.VERTICAL_SCROLL);

        MvcResult res = mockMvc.perform(put("/comics/{id}", comicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateComic", res);
    }

    @Test
    void shouldGetComicDetail() throws Exception {
        mockComicDetail(3L, Collections.singletonList(sampleChapter(31L, 3L, 1)));

        MvcResult res = mockMvc.perform(get("/comics/3"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetComicDetail", res);
    }

    @Test
    void shouldPageComics() throws Exception {
        Page<Comic> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(sampleComic(4L)));

        when(comicService.pageQuery(any(), any(), any(), any(), any()))
                .thenReturn(page);
        when(contentService.listByIds(any()))
                .thenReturn(Collections.singletonList(sampleContent(4L)));

        MvcResult res = mockMvc.perform(get("/comics")
                        .param("pageNum", "1")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldPageComics", res);
    }

    @Test
    void shouldDeleteComic() throws Exception {
        ComicChapter chapter = sampleChapter(50L, 5L, 1);

        mockChapterQuery(Collections.singletonList(chapter));
        when(storageService.deleteComicAssets(anyLong(), anyInt(), anyLong())).thenReturn(true);
        when(comicService.removeAll(5L)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/comics/{id}", 5L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeleteComic", res);
    }

    @Test
    void shouldCreateChapter() throws Exception {
        long comicId = 6L;

        when(comicService.getById(comicId)).thenReturn(sampleComic(comicId));
        when(chapterService.createChapter(any()))
                .thenReturn(sampleChapter(61L, comicId, 1));

        CreateChapterRequest req = new CreateChapterRequest();
        req.setChapterNo(1);
        req.setTitle("No1");

        MvcResult res = mockMvc.perform(post("/comics/{cid}/chapters", comicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldCreateChapter", res);
    }

    @Test
    void shouldUpdateChapter() throws Exception {
        long cid = 7L, chapterId = 71L;

        ComicChapter old = sampleChapter(chapterId, cid, 1);
        ComicChapter updated = sampleChapter(chapterId, cid, 2);
        updated.setTitle("Updated Chapter");

        when(chapterService.getById(chapterId))
                .thenReturn(old, updated);

        UpdateChapterRequest req = new UpdateChapterRequest();
        req.setChapterNo(2);
        req.setTitle("Updated Chapter");

        MvcResult res = mockMvc.perform(put("/comics/{cid}/chapters/{id}", cid, chapterId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateChapter", res);
    }

    @Test
    void shouldDeleteChapter() throws Exception {
        long cid = 8L, chapterId = 81L;

        when(chapterService.getById(chapterId)).thenReturn(sampleChapter(chapterId, cid, 1));
        when(storageService.deleteComicAssets(anyLong(), anyInt(), anyLong())).thenReturn(true);
        when(chapterService.deleteChapter(chapterId)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/comics/{cid}/chapters/{id}", cid, chapterId))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeleteChapter", res);
    }

    @Test
    void shouldReorderChapters() throws Exception {
        long cid = 9L;

        ComicChapter c1 = sampleChapter(91L, cid, 1);
        ComicChapter c2 = sampleChapter(92L, cid, 2);

        when(comicService.getById(cid)).thenReturn(sampleComic(cid));

        mockChapterQuery(Arrays.asList(c1, c2));
        mockChapterQuery(Arrays.asList(c2, c1));

        when(chapterService.adjustChapterNumbers(eq(cid), anyList()))
                .thenReturn(true);

        ReorderChaptersRequest req = new ReorderChaptersRequest();
        req.setOrderedChapterIds(Arrays.asList(92L, 91L));

        MvcResult res = mockMvc.perform(post("/comics/{cid}/chapters/reorder", cid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldReorderChapters", res);
    }

    @Test
    void shouldListChapters() throws Exception {
        ComicChapter chapter = sampleChapter(101L, 10L, 1);

        Page<ComicChapter> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(chapter));

        when(chapterService.pageByComic(any(), eq(10L), any()))
                .thenReturn(page);

        MvcResult res = mockMvc.perform(get("/comics/{cid}/chapters", 10L)
                        .param("pageNum", "1")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldListChapters", res);
    }

    @Test
    void shouldGetChapterDetail() throws Exception {
        long cid = 11L, chapterId = 111L;

        when(chapterService.getById(chapterId))
                .thenReturn(sampleChapter(chapterId, cid, 1));

        mockPageQuery(Collections.singletonList(samplePage(1001L, chapterId, 1)));

        MvcResult res = mockMvc.perform(get("/comics/{cid}/chapters/{id}", cid, chapterId))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetChapterDetail", res);
    }

    @Test
    void shouldAddPage() throws Exception {
        long cid = 12L, chapterId = 121L;

        when(chapterService.getById(chapterId))
                .thenReturn(sampleChapter(chapterId, cid, 1));

        when(pageService.addPage(any())).thenReturn(samplePage(1201L, chapterId, 1));

        CreatePageRequest req = new CreatePageRequest();
        req.setImageUrl("https://img/page1.png");
        req.setWidth(800);
        req.setHeight(600);

        MvcResult res = mockMvc.perform(post("/comics/{cid}/chapters/{id}/pages", cid, chapterId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldAddPage", res);
    }

    @Test
    void shouldUpdatePage() throws Exception {
        long cid = 13L, chapterId = 131L, pid = 1301L;

        ComicPage old = samplePage(pid, chapterId, 1);
        ComicPage updated = samplePage(pid, chapterId, 2);
        updated.setImageUrl("https://img/u.png");

        when(chapterService.getById(chapterId)).thenReturn(sampleChapter(chapterId, cid, 1));
        when(pageService.getById(pid)).thenReturn(old, updated);

        UpdatePageRequest req = new UpdatePageRequest();
        req.setPageNo(2);
        req.setImageUrl("https://img/u.png");

        MvcResult res = mockMvc.perform(put("/comics/{cid}/chapters/{id}/pages/{pid}", cid, chapterId, pid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdatePage", res);
    }

    @Test
    void shouldDeletePage() throws Exception {
        long cid = 14L, chapterId = 141L, pid = 1401L;

        when(chapterService.getById(chapterId)).thenReturn(sampleChapter(chapterId, cid, 1));
        when(storageService.deleteComicPage(pid)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/comics/{cid}/chapters/{id}/pages/{pid}", cid, chapterId, pid))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeletePage", res);
    }

    @Test
    void shouldListPages() throws Exception {
        long cid = 15L, chapterId = 151L;

        when(chapterService.getById(chapterId))
                .thenReturn(sampleChapter(chapterId, cid, 1));

        mockPageQuery(Arrays.asList(
                samplePage(1501L, chapterId, 1),
                samplePage(1502L, chapterId, 2)
        ));

        MvcResult res = mockMvc.perform(get("/comics/{cid}/chapters/{id}/pages", cid, chapterId))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldListPages", res);
    }

    @Test
    void shouldUploadChapterArchive() throws Exception {
        long cid = 16L, chapterId = 161L;

        when(chapterService.getById(chapterId))
                .thenReturn(sampleChapter(chapterId, cid, 1));

        mockComicDetail(cid, Collections.emptyList());

        ComicArchiveResult result = ComicArchiveResult.builder()
                .status(UploadStatus.COMPLETED)
                .chapterId(chapterId)
                .chapterNo(1)
                .pageCount(1)
                .pages(Collections.singletonList(
                        new ComicPageInfo(1, "1.png", "/a/1.png", 123L, 800, 600)
                ))
                .build();

        when(storageService.storeComicArchive(any(), eq(cid), any(), eq(chapterId), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(result));
        when(pageService.replacePages(eq(chapterId), anyList()))
                .thenReturn(true);

        MockMultipartFile file =
                new MockMultipartFile("file", "c.zip", "application/zip", "abc".getBytes(StandardCharsets.UTF_8));

        MvcResult up = mockMvc.perform(multipart("/comics/{cid}/chapters/{id}/upload", cid, chapterId)
                        .file(file))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUploadChapterArchive-upload", up);

        String taskId = objectMapper.readTree(up.getResponse().getContentAsString())
                .path("data").path("taskId").asText();

        MvcResult query = mockMvc.perform(get("/comics/uploads/{tid}", taskId))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUploadChapterArchive-query", query);
    }

    @Test
    void shouldReorderPages() throws Exception {
        long cid = 17L, chapterId = 171L;

        ComicPage p1 = samplePage(1701L, chapterId, 1);
        ComicPage p2 = samplePage(1702L, chapterId, 2);

        when(chapterService.getById(chapterId))
                .thenReturn(sampleChapter(chapterId, cid, 1));

        mockPageQuery(Arrays.asList(p1, p2));
        mockPageQuery(Arrays.asList(p2, p1));

        when(pageService.reorderPages(eq(chapterId), anyList()))
                .thenReturn(true);

        ReorderPagesRequest req = new ReorderPagesRequest();
        req.setOrderedPageIds(Arrays.asList(1702L, 1701L));
        req.setSyncStorage(false);

        MvcResult res = mockMvc.perform(post("/comics/{cid}/chapters/{id}/pages/reorder", cid, chapterId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldReorderPages", res);
    }

    @Test
    void shouldUpdateReadingDirection() throws Exception {
        long cid = 18L;

        Comic updatedComic = sampleComic(cid);
        updatedComic.setReadingMode("VERTICAL_SCROLL");
        updatedComic.setReadingDirection("UP_DOWN");
        updatedComic.setPageTurnDirection(null);

        when(comicService.getById(cid)).thenReturn(updatedComic);
        when(contentService.getById(cid)).thenReturn(sampleContent(cid));

        mockChapterQuery(Collections.emptyList());
        when(comicService.updateById(any())).thenReturn(true);

        UpdateReadingDirectionRequest req = new UpdateReadingDirectionRequest();
        req.setMode(ReadingMode.VERTICAL_SCROLL);

        MvcResult res = mockMvc.perform(put("/comics/{cid}/reading-direction", cid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateReadingDirection", res);
    }

    // ---------------- 工具方法 ----------------

    private void mockComicDetail(long id, List<ComicChapter> chapters) {
        when(comicService.getById(id)).thenReturn(sampleComic(id));
        when(contentService.getById(id)).thenReturn(sampleContent(id));
        mockChapterQuery(chapters);
    }

    private void mockChapterQuery(List<ComicChapter> chapters) {
        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<ComicChapter> query = org.mockito.Mockito.mock(
                LambdaQueryChainWrapper.class,
                org.mockito.Answers.RETURNS_SELF
        );
        when(chapterService.lambdaQuery()).thenReturn(query);
        when(query.list()).thenReturn(chapters);
    }

    private void mockPageQuery(List<ComicPage> pages) {
        @SuppressWarnings("unchecked")
        LambdaQueryChainWrapper<ComicPage> query = org.mockito.Mockito.mock(
                LambdaQueryChainWrapper.class,
                org.mockito.Answers.RETURNS_SELF
        );
        when(pageService.lambdaQuery()).thenReturn(query);
        when(query.list()).thenReturn(pages);
    }

    private Comic sampleComic(Long id) {
        Comic c = new Comic();
        c.setId(id);
        c.setSourceType(1);
        c.setSeriesType(1);
        c.setTotalChapters(10);
        c.setReadingMode("HORIZONTAL_FLIP");
        c.setPageTurnDirection("NORMAL");
        c.setReadingDirection("LEFT_TO_RIGHT");
        c.setStatus(1);
        c.setUploadTime(LocalDateTime.now());
        return c;
    }

    private Content sampleContent(Long id) {
        Content c = new Content();
        c.setId(id);
        c.setTitle("Comic-" + id);
        c.setCoverUrl("/cover/" + id + ".jpg");
        c.setStatus(1);
        return c;
    }

    private ComicChapter sampleChapter(Long id, Long cid, int no) {
        ComicChapter c = new ComicChapter();
        c.setId(id);
        c.setContentId(cid);
        c.setChapterNo(no);
        c.setTitle("Chapter-" + no);
        c.setPageCount(10);
        c.setStatus(1);
        return c;
    }

    private ComicPage samplePage(Long id, Long chapterId, int no) {
        ComicPage p = new ComicPage();
        p.setId(id);
        p.setChapterId(chapterId);
        p.setPageNo(no);
        p.setImageUrl("https://img/" + no + ".png");
        p.setWidth(800);
        p.setHeight(600);
        p.setSizeBytes(1024L);
        return p;
    }
}
