package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.config.SecurityConfig;
import com.acgn.config.security.AdminAuthenticationFilter;
import com.acgn.dto.music.*;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.service.music.MusicAdminService;
import com.acgn.service.music.MusicService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {MusicController.class, AdminMusicController.class})
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
class MusicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MusicService musicService;

    @MockBean
    private MusicAdminService musicAdminService;

    @MockBean
    private LoginUserProvider loginUserProvider;

    @MockBean
    private AdminAuthenticationFilter adminAuthenticationFilter;

    @Test
    void homeShouldReturnMusicHome() throws Exception {
        MusicHomeDto dto = MusicHomeDto.builder()
                .hotTracks(Collections.singletonList(TrackDto.builder().title("Hot").build()))
                .newTracks(Collections.emptyList())
                .recentPlayed(Collections.emptyList())
                .recommendPlaylists(Collections.emptyList())
                .build();
        when(loginUserProvider.getCurrentUserId()).thenReturn(1L);
        when(musicService.getHome(1L)).thenReturn(dto);

        mockMvc.perform(get("/music"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.hotTracks[0].title").value("Hot"));

        verify(musicService).getHome(1L);
    }

    @Test
    void playlistDetailShouldReturnData() throws Exception {
        PlaylistDetailDto dto = PlaylistDetailDto.builder().id(2L).title("Playlist").build();
        when(loginUserProvider.getCurrentUserId()).thenReturn(3L);
        when(musicService.getPlaylistDetail(2L, 3L)).thenReturn(dto);

        mockMvc.perform(get("/music/playlists/{id}", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("Playlist"));

        verify(musicService).getPlaylistDetail(2L, 3L);
    }

    @Test
    void trackDetailShouldReturnData() throws Exception {
        TrackDetailDto dto = TrackDetailDto.builder().contentId(4L).title("Track").build();
        when(loginUserProvider.getCurrentUserId()).thenReturn(5L);
        when(musicService.getTrackDetail(4L, 5L)).thenReturn(dto);

        mockMvc.perform(get("/music/tracks/{id}", 4L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Track"));

        verify(musicService).getTrackDetail(4L, 5L);
    }

    @Test
    void albumDetailShouldReturnData() throws Exception {
        AlbumDetailDto dto = AlbumDetailDto.builder().id(6L).title("Album").build();
        when(loginUserProvider.getCurrentUserId()).thenReturn(7L);
        when(musicService.getAlbumDetail(6L, 7L)).thenReturn(dto);

        mockMvc.perform(get("/music/albums/{id}", 6L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Album"));

        verify(musicService).getAlbumDetail(6L, 7L);
    }

    @Test
    void artistDetailShouldReturnData() throws Exception {
        // 构造内部的 ArtistDto（如果没有 @Builder，就用 new ArtistDto() + setter）
        ArtistDto artist = ArtistDto.builder()
                .name("Artist")
                // 如果 ArtistDto 里有 id、artistId 等字段，可以在这里顺便设置
                // .id(8L)
                .build();

        ArtistDetailDto dto = ArtistDetailDto.builder()
                .artist(artist)
                .hotTracks(Collections.emptyList())
                .albums(Collections.emptyList())
                .build();

        when(loginUserProvider.getCurrentUserId()).thenReturn(9L);
        when(musicService.getArtistDetail(8L, 9L)).thenReturn(dto);

        mockMvc.perform(get("/music/artists/{id}", 8L))
                .andExpect(status().isOk())
                // 注意这里改成 $.data.artist.name
                .andExpect(jsonPath("$.data.artist.name").value("Artist"));

        verify(musicService).getArtistDetail(8L, 9L);
    }


    @Test
    void searchShouldMapQueryParams() throws Exception {
        MusicSearchResultDto result = MusicSearchResultDto.builder()
                .tracks(Collections.singletonList(TrackDto.builder().title("Result").build()))
                .build();
        when(loginUserProvider.getCurrentUserId()).thenReturn(10L);
        when(musicService.search(any(MusicSearchQuery.class), eq(10L))).thenReturn(result);

        mockMvc.perform(get("/music/search")
                        .param("keyword", "rock")
                        .param("pageNo", "2")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tracks[0].title").value("Result"));

        ArgumentCaptor<MusicSearchQuery> captor = ArgumentCaptor.forClass(MusicSearchQuery.class);
        verify(musicService).search(captor.capture(), eq(10L));
        MusicSearchQuery query = captor.getValue();
        assertThat(query.getKeyword()).isEqualTo("rock");
        assertThat(query.getPageNo()).isEqualTo(2);
        assertThat(query.getPageSize()).isEqualTo(5);
    }

    @Test
    void recordPlayShouldForwardParameters() throws Exception {
        when(loginUserProvider.getCurrentUserId()).thenReturn(11L);

        mockMvc.perform(post("/music/play/{id}", 12L).param("pos", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicService).recordPlay(12L, 11L, 30L);
    }

    @Test
    void recordPlayProgressShouldForwardParameters() throws Exception {
        when(loginUserProvider.getCurrentUserId()).thenReturn(13L);

        mockMvc.perform(post("/music/play/progress")
                        .param("contentId", "14")
                        .param("pos", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicService).recordPlayProgress(14L, 13L, 120L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldPageTracks() throws Exception {
        TrackAdminDto dto = new TrackAdminDto();
        dto.setTitle("Track Admin");
        Page<TrackAdminDto> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(dto));
        when(musicAdminService.pageTracks(any(TrackAdminQuery.class))).thenReturn(page);

        mockMvc.perform(get("/admin/music/tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].title").value("Track Admin"));

        verify(musicAdminService).pageTracks(any(TrackAdminQuery.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldCreateTrack() throws Exception {
        TrackAdminSaveRequest request = new TrackAdminSaveRequest();
        request.setTitle("New Track");
        when(musicAdminService.createTrack(any(TrackAdminSaveRequest.class))).thenReturn(21L);

        mockMvc.perform(post("/admin/music/tracks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(21L));

        verify(musicAdminService).createTrack(any(TrackAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldUpdateTrack() throws Exception {
        TrackAdminSaveRequest request = new TrackAdminSaveRequest();
        request.setTitle("Updated Track");

        mockMvc.perform(put("/admin/music/tracks/{id}", 22L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).updateTrack(eq(22L), any(TrackAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldDeleteTrack() throws Exception {
        mockMvc.perform(delete("/admin/music/tracks/{id}", 23L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).deleteTrack(23L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldDeleteTracksBatch() throws Exception {
        IdListRequest request = new IdListRequest();
        request.setIds(Arrays.asList(1L, 2L));

        mockMvc.perform(delete("/admin/music/tracks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).deleteTracksBatch(Arrays.asList(1L, 2L));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldUploadMasterAndTranscode() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "audio.flac", "audio/flac", "data".getBytes());
        List<MusicSourceDto> sources = Collections.singletonList(MusicSourceDto.builder().codec("flac").qualityLevel(2).build());
        when(musicAdminService.uploadMasterAndTranscode(eq(24L), any(), eq(AudioQualityLevel.HIGH))).thenReturn(sources);

        mockMvc.perform(multipart("/admin/music/tracks/{id}/sources", 24L)
                        .file(file)
                        .param("masterLevel", String.valueOf(AudioQualityLevel.HIGH.getCode())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].codec").value("flac"));

        verify(musicAdminService).uploadMasterAndTranscode(eq(24L), any(), eq(AudioQualityLevel.HIGH));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldPagePlaylists() throws Exception {
        PlaylistAdminDto dto = new PlaylistAdminDto();
        dto.setTitle("Admin Playlist");
        Page<PlaylistAdminDto> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(dto));
        when(musicAdminService.pagePlaylists(any(PlaylistAdminQuery.class))).thenReturn(page);

        mockMvc.perform(get("/admin/music/playlists"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].title").value("Admin Playlist"));

        verify(musicAdminService).pagePlaylists(any(PlaylistAdminQuery.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldCreatePlaylist() throws Exception {
        PlaylistAdminSaveRequest request = new PlaylistAdminSaveRequest();
        request.setTitle("Playlist Title");
        when(musicAdminService.createPlaylist(any(PlaylistAdminSaveRequest.class))).thenReturn(31L);

        mockMvc.perform(post("/admin/music/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(31L));

        verify(musicAdminService).createPlaylist(any(PlaylistAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldUpdatePlaylist() throws Exception {
        PlaylistAdminSaveRequest request = new PlaylistAdminSaveRequest();
        request.setTitle("Updated Playlist");

        mockMvc.perform(put("/admin/music/playlists/{id}", 32L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).updatePlaylist(eq(32L), any(PlaylistAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldDeletePlaylist() throws Exception {
        mockMvc.perform(delete("/admin/music/playlists/{id}", 33L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).deletePlaylist(33L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldSavePlaylistTracks() throws Exception {
        PlaylistTrackSaveItem item = new PlaylistTrackSaveItem();
        item.setContentId(101L);
        item.setSortOrder(1);
        List<PlaylistTrackSaveItem> items = Collections.singletonList(item);

        mockMvc.perform(put("/admin/music/playlists/{id}/tracks", 34L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(items)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).savePlaylistTracks(eq(34L), eq(items));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldPageAlbums() throws Exception {
        AlbumAdminDto dto = new AlbumAdminDto();
        dto.setTitle("Admin Album");
        Page<AlbumAdminDto> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(dto));
        when(musicAdminService.pageAlbums(any(AlbumAdminQuery.class))).thenReturn(page);

        mockMvc.perform(get("/admin/music/albums"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].title").value("Admin Album"));

        verify(musicAdminService).pageAlbums(any(AlbumAdminQuery.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldCreateAlbum() throws Exception {
        AlbumAdminSaveRequest request = new AlbumAdminSaveRequest();
        request.setTitle("Album Title");
        when(musicAdminService.createAlbum(any(AlbumAdminSaveRequest.class))).thenReturn(41L);

        mockMvc.perform(post("/admin/music/albums")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(41L));

        verify(musicAdminService).createAlbum(any(AlbumAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldUpdateAlbum() throws Exception {
        AlbumAdminSaveRequest request = new AlbumAdminSaveRequest();
        request.setTitle("Updated Album");

        mockMvc.perform(put("/admin/music/albums/{id}", 42L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).updateAlbum(eq(42L), any(AlbumAdminSaveRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminShouldDeleteAlbum() throws Exception {
        mockMvc.perform(delete("/admin/music/albums/{id}", 43L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(musicAdminService).deleteAlbum(43L);
    }
}
