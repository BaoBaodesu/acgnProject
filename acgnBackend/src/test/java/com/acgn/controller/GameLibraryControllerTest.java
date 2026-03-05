package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.PageResult;
import com.acgn.dto.game.GamePlatformVO;
import com.acgn.service.game.GameLibraryService;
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
class GameLibraryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GameLibraryService gameLibraryService;
    @MockBean
    private LoginUserProvider loginUserProvider;

    @Test
    @DisplayName("我的游戏库接口返回分页结果")
    void shouldPageMyGames() throws Exception {
        when(loginUserProvider.getCurrentUserId()).thenReturn(1L);
        MyGameItemVO item = new MyGameItemVO()
                .setId(3001L)
                .setTitle("Library Game")
                .setReleaseDate(LocalDate.of(2026, 3, 4));
        PageResult<MyGameItemVO> page = new PageResult<MyGameItemVO>()
                .setTotal(1L)
                .setPage(1)
                .setPageSize(10)
                .setItems(Collections.singletonList(item));
        when(gameLibraryService.pageMyGames(any(), any())).thenReturn(page);

        mockMvc.perform(get("/user/library/games").param("status", "all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].title").value("Library Game"));
    }

    @Test
    @DisplayName("我的游戏平台接口返回平台列表")
    void shouldListMyPlatforms() throws Exception {
        when(loginUserProvider.getCurrentUserId()).thenReturn(1L);
        when(gameLibraryService.listUserPlatforms(1L)).thenReturn(
                Collections.singletonList(new GamePlatformVO().setCode("steam").setName("Steam"))
        );

        mockMvc.perform(get("/user/library/games/platforms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].code").value("steam"))
                .andExpect(jsonPath("$.data[0].name").value("Steam"));
    }
}
