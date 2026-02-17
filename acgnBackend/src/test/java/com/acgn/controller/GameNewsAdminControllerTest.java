package com.acgn.controller;

import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.service.game.GameNewsAdminService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsAdminDetailVO;
import com.acgn.vo.game.news.GameNewsAdminListItemVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Transactional
@Rollback
class GameNewsAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GameNewsAdminService gameNewsAdminService;

    @Test
    @DisplayName("新闻分页查询")
    void shouldPageNews() throws Exception {
        GameNewsAdminListItemVO item = new GameNewsAdminListItemVO();
        item.setId(1001L);
        item.setTitle("News A");
        item.setStatus(1);
        PageResponse<GameNewsAdminListItemVO> page = PageResponse.of(
                Collections.singletonList(item), 1L, 1L, 10L
        );
        when(gameNewsAdminService.page(any())).thenReturn(page);

        mockMvc.perform(get("/admin/game/news")
                        .param("page", "1")
                        .param("size", "10")
                        .param("keyword", "News"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(1001L));
    }

    @Test
    @DisplayName("新闻详情查询")
    void shouldGetNewsDetail() throws Exception {
        GameNewsAdminDetailVO detail = new GameNewsAdminDetailVO();
        detail.setId(1001L);
        detail.setTitle("News Detail");
        detail.setContentText("Body");
        when(gameNewsAdminService.detail(1001L)).thenReturn(detail);

        mockMvc.perform(get("/admin/game/news/{id}", 1001L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1001L))
                .andExpect(jsonPath("$.data.title").value("News Detail"));
    }

    @Test
    @DisplayName("新增新闻")
    void shouldCreateNews() throws Exception {
        GameNewsAdminSaveRequest req = new GameNewsAdminSaveRequest();
        req.setTitle("Create News");
        req.setContentText("Create Body");
        req.setStatus(1);
        when(gameNewsAdminService.create(any(GameNewsAdminSaveRequest.class))).thenReturn(2001L);

        mockMvc.perform(post("/admin/game/news")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(2001L));
    }

    @Test
    @DisplayName("更新新闻")
    void shouldUpdateNews() throws Exception {
        GameNewsAdminSaveRequest req = new GameNewsAdminSaveRequest();
        req.setTitle("Update News");
        req.setContentText("Update Body");
        req.setStatus(0);
        doNothing().when(gameNewsAdminService).update(any(GameNewsAdminSaveRequest.class));

        mockMvc.perform(put("/admin/game/news/{id}", 1001L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("更新新闻状态")
    void shouldUpdateNewsStatus() throws Exception {
        doNothing().when(gameNewsAdminService).updateStatus(eq(1001L), eq(1));

        mockMvc.perform(put("/admin/game/news/{id}/status", 1001L)
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("删除新闻")
    void shouldDeleteNews() throws Exception {
        doNothing().when(gameNewsAdminService).remove(1001L);

        mockMvc.perform(delete("/admin/game/news/{id}", 1001L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
