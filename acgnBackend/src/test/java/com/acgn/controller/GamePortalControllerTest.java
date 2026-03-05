package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.service.game.GameLibraryService;
import com.acgn.service.game.GameNewsService;
import com.acgn.service.game.GameQueryService;
import java.time.LocalDate;
import java.util.Collections;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
class GamePortalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GameQueryService gameQueryService;
    @MockBean
    private GameNewsService gameNewsService;
    @MockBean
    private GameLibraryService gameLibraryService;
    @MockBean
    private LoginUserProvider loginUserProvider;

    @Test
    @DisplayName("游戏搜索接口返回分页结果")
    void shouldSearchGames() throws Exception {
        GameBriefVO item = new GameBriefVO()
                .setId(1001L)
                .setTitle("Test Game")
                .setReleaseDate(LocalDate.of(2026, 3, 4));
        PageResult<GameBriefVO> page = new PageResult<GameBriefVO>()
                .setTotal(1L)
                .setPage(1)
                .setPageSize(20)
                .setItems(Collections.singletonList(item));
        when(gameQueryService.searchGames(any())).thenReturn(page);

        mockMvc.perform(get("/game/search").param("keyword", "Test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].title").value("Test Game"));
    }

    @Test
    @DisplayName("新闻 Top 接口按分类返回结果")
    void shouldReturnTopNews() throws Exception {
        GameNewsItemVO item = new GameNewsItemVO()
                .setId(2001L)
                .setTitle("Top News")
                .setCategory("official");
        when(gameNewsService.listTopNews("official")).thenReturn(Collections.singletonList(item));

        mockMvc.perform(get("/game/news/top").param("category", "official"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value(2001L))
                .andExpect(jsonPath("$.data[0].category").value("official"));
    }

    @Test
    @DisplayName("游戏平台列表接口返回真实平台配置")
    void shouldReturnPlatforms() throws Exception {
        mockMvc.perform(get("/game/platform/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].code").value("pc"))
                .andExpect(jsonPath("$.data[0].name").value("PC"));
    }
}
