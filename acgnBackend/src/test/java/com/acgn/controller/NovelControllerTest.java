package com.acgn.controller;

import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class NovelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NovelService novelService;

    @MockBean
    private NovelChapterService chapterService;

    @MockBean
    private NovelImportService importService;

    @Test
    @DisplayName("分页查询小说")
    void shouldPageNovels() throws Exception {
        Page<Novel> page = new Page<>(1, 10);
        Novel sample = new Novel();
        sample.setId(1L);
        sample.setTitle("Title");
        sample.setAuthor("Author");
        sample.setStatus(1);
        page.setRecords(Collections.singletonList(sample));

        when(novelService.pageQuery(any(Page.class), eq(null), eq("Title"), eq("Author"), eq("Fantasy"), eq(1), eq(null)))
                .thenReturn(page);

        mockMvc.perform(get("/admin/novel/page")
                        .param("page", "1")
                        .param("pageSize", "10")
                        .param("title", "Title")
                        .param("author", "Author")
                        .param("status", "1")
                        .param("category", "Fantasy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data.records[0].title", is("Title")));
    }

    @Test
    @DisplayName("创建小说")
    void shouldSaveNovel() throws Exception {
        Novel novel = new Novel();
        novel.setAuthor("Tester");
        novel.setCategory("Test");
        novel.setWordCount(0L);

        when(novelService.createWithContent(any(Novel.class),
                eq("New Novel"), eq("/cover/new.png"), eq(0)))
                .thenReturn(9L);

        String requestBody = objectMapper.writeValueAsString(new NovelController.NovelPayload() {{
            setNovel(novel);
            setTitle("New Novel");
            setCoverUrl("/cover/new.png");
            setStatus(NovelStatusEnum.ONGOING);
        }});

        mockMvc.perform(post("/admin/novel/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data").exists());
    }

    @Test
    @DisplayName("更新小说")
    void shouldUpdateNovel() throws Exception {
        Novel novel = new Novel();
        novel.setId(3L);
        novel.setTitle("Updated");
        novel.setStatus(1);

        when(novelService.updateWithContent(any(Novel.class), eq("Updated"), eq("/cover/updated.png"), eq(1)))
                .thenReturn(true);

        String requestBody = objectMapper.writeValueAsString(new NovelController.NovelPayload() {{
            setNovel(novel);
            setTitle("Updated");
            setCoverUrl("/cover/updated.png");
            setStatus(NovelStatusEnum.COMPLETED);
        }});

        mockMvc.perform(post("/admin/novel/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data", is(true)));
    }

    @Test
    @DisplayName("删除小说")
    void shouldDeleteNovel() throws Exception {
        when(novelService.removeAll(6L)).thenReturn(true);

        mockMvc.perform(delete("/admin/novel/{id}", 6L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data", is(true)));
    }

    @Test
    @DisplayName("获取章节列表")
    void shouldGetChapters() throws Exception {
        NovelChapter chapter = new NovelChapter();
        chapter.setId(11L);
        chapter.setNovelId(2L);
        chapter.setChapterIndex(1);
        chapter.setTitle("第一章");

        when(chapterService.listByNovel(2L)).thenReturn(Collections.singletonList(chapter));

        mockMvc.perform(get("/admin/novel/{id}/chapters", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data[0].title", is("第一章")));
    }

    @Test
    @DisplayName("更新章节")
    void shouldUpdateChapter() throws Exception {
        NovelChapter chapter = new NovelChapter();
        chapter.setId(12L);
        chapter.setTitle("修订章节");
        chapter.setChapterIndex(2);

        when(chapterService.updateById(any(NovelChapter.class))).thenReturn(true);

        String requestBody = objectMapper.writeValueAsString(chapter);

        mockMvc.perform(post("/admin/novel/chapter/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data", is(true)));
    }

    @Test
    @DisplayName("章节重排")
    void shouldReorderChapters() throws Exception {
        List<Long> chapterIds = Arrays.asList(12L, 13L, 14L);
        when(chapterService.reorderChapters(5L, chapterIds)).thenReturn(true);

        String requestBody = objectMapper.writeValueAsString(chapterIds);

        mockMvc.perform(post("/admin/novel/{id}/chapters/reorder", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data", is(true)));
    }

    @Test
    @DisplayName("导入轻小说文件")
    void shouldImportNovel() throws Exception {
        NovelImportOptions options = new NovelImportOptions();
        options.setImportMode(NovelImportOptions.ImportMode.REPLACE_SAME_INDEX);
        options.setContinueIndex(false);
        options.setChapterPattern("^第.*章.*$");

        NovelImportResult resultDto = NovelImportResult.builder()
                .novelId(7L)
                .totalParsed(2)
                .inserted(2)
                .replaced(1)
                .cleared(0)
                .rawPath("/tmp/raw.txt")
                .build();

        when(importService.importFromFile(any(), any(NovelImportOptions.class))).thenReturn(resultDto);

        byte[] fileBytes = "Chapter 1\nChapter 2".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile filePart = new MockMultipartFile(
                "file", "raw.txt", MediaType.TEXT_PLAIN_VALUE, fileBytes);
        MockMultipartFile optionsPart = new MockMultipartFile(
                "options", "options.json", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(options));

        MvcResult result = mockMvc.perform(multipart("/admin/novel/{id}/import", 7L)
                        .file(filePart)
                        .file(optionsPart)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is(200)))
                .andExpect(jsonPath("$.data.taskId").exists())
                .andExpect(jsonPath("$.data.status", is("PROCESSING")))
                .andReturn();

        System.out.println("Import response: " + result.getResponse().getContentAsString());
    }
}
