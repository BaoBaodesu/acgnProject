package com.acgn.controller;

import com.acgn.dto.music.AlbumAdminDto;
import com.acgn.dto.music.AlbumAdminQuery;
import com.acgn.dto.music.AlbumAdminSaveRequest;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.IdListRequest;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.dto.music.PlaylistAdminSaveRequest;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.PlaylistTrackSaveItem;
import com.acgn.dto.music.TrackAdminDto;
import com.acgn.dto.music.TrackAdminQuery;
import com.acgn.dto.music.TrackAdminSaveRequest;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.service.music.MusicAdminService;
import com.acgn.service.music.MusicService;
import com.acgn.common.LoginUserProvider;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
@Transactional
@Rollback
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

    @BeforeEach
    void setupLogin() {
        when(loginUserProvider.getCurrentUserId()).thenReturn(100L);
    }

    private void print(String title, MvcResult result) throws Exception {
        System.out.println("\n========== " + title + " ==========");
        System.out.println(result.getResponse().getContentAsString());
        System.out.println("====================================\n");
    }

    @Test
    @DisplayName("获取音乐首页数据")
    void shouldGetMusicHome() throws Exception {
        MusicHomeDto home = MusicHomeDto.builder()
                .recommendPlaylists(Collections.singletonList(samplePlaylistCard()))
                .newTracks(Collections.singletonList(sampleTrackDto(11L)))
                .hotTracks(Collections.singletonList(sampleTrackDto(12L)))
                .recentPlayed(Collections.singletonList(sampleTrackDto(13L)))
                .build();

        when(musicService.getHome(100L)).thenReturn(home);

        MvcResult res = mockMvc.perform(get("/music"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetMusicHome", res);
    }

    @Test
    @DisplayName("获取歌单详情")
    void shouldGetPlaylistDetail() throws Exception {
        PlaylistDetailDto detail = PlaylistDetailDto.builder()
                .id(21L)
                .title("Favorites")
                .coverUrl("/cover/fav.png")
                .trackCount(2)
                .tracks(Arrays.asList(sampleTrackDto(201L), sampleTrackDto(202L)))
                .build();

        when(musicService.getPlaylistDetail(21L, 100L)).thenReturn(detail);

        MvcResult res = mockMvc.perform(get("/music/playlists/{id}", 21L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetPlaylistDetail", res);
    }

    @Test
    @DisplayName("获取单曲详情")
    void shouldGetTrackDetail() throws Exception {
        TrackDetailDto detail = TrackDetailDto.builder()
                .contentId(31L)
                .title("Sample Track")
                .coverUrl("/cover/track.png")
                .sources(Collections.singletonList(sampleSourceDto(1L)))
                .build();

        when(musicService.getTrackDetail(31L, 100L)).thenReturn(detail);

        MvcResult res = mockMvc.perform(get("/music/tracks/{id}", 31L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetTrackDetail", res);
    }

    @Test
    @DisplayName("获取专辑详情")
    void shouldGetAlbumDetail() throws Exception {
        AlbumDetailDto detail = AlbumDetailDto.builder()
                .id(41L)
                .title("Album Title")
                .coverUrl("/cover/album.png")
                .tracks(Collections.singletonList(sampleTrackDto(411L)))
                .build();

        when(musicService.getAlbumDetail(41L, 100L)).thenReturn(detail);

        MvcResult res = mockMvc.perform(get("/music/albums/{id}", 41L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetAlbumDetail", res);
    }

    @Test
    @DisplayName("获取艺人详情")
    void shouldGetArtistDetail() throws Exception {
        ArtistDetailDto detail = ArtistDetailDto.builder()
                .artist(ArtistDto.builder().id(51L).name("Singer").build())
                .albums(Collections.singletonList(sampleAlbumCard()))
                .hotTracks(Collections.singletonList(sampleTrackDto(512L)))
                .build();

        when(musicService.getArtistDetail(51L, 100L)).thenReturn(detail);

        MvcResult res = mockMvc.perform(get("/music/artists/{id}", 51L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldGetArtistDetail", res);
    }

    @Test
    @DisplayName("搜索音乐")
    void shouldSearchMusic() throws Exception {
        MusicSearchResultDto resultDto = MusicSearchResultDto.builder()
                .tracks(Collections.singletonList(sampleTrackDto(61L)))
                .playlists(Collections.singletonList(samplePlaylistCard()))
                .albums(Collections.singletonList(sampleAlbumCard()))
                .artists(Collections.singletonList(ArtistDto.builder().id(6L).name("Band").build()))
                .build();

        when(musicService.search(any(MusicSearchQuery.class), eq(100L))).thenReturn(resultDto);

        MvcResult res = mockMvc.perform(get("/music/search")
                        .param("keyword", "rock")
                        .param("pageNo", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldSearchMusic", res);
    }

    @Test
    @DisplayName("记录播放行为")
    void shouldRecordPlay() throws Exception {
        doNothing().when(musicService).recordPlay(71L, 100L, 30L);

        MvcResult res = mockMvc.perform(post("/music/play/{id}", 71L)
                        .param("pos", "30"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldRecordPlay", res);
    }

    @Test
    @DisplayName("记录播放进度")
    void shouldRecordPlayProgress() throws Exception {
        doNothing().when(musicService).recordPlayProgress(81L, 100L, 88L);

        MvcResult res = mockMvc.perform(post("/music/play/progress")
                        .param("contentId", "81")
                        .param("pos", "88"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldRecordPlayProgress", res);
    }

    @Test
    @DisplayName("分页获取歌曲（后台）")
    void shouldPageAdminTracks() throws Exception {
        Page<TrackAdminDto> page = new Page<>(1, 10);
        TrackAdminDto dto = new TrackAdminDto();
        dto.setContentId(101L);
        dto.setTitle("Backend Track");
        page.setRecords(Collections.singletonList(dto));

        when(musicAdminService.pageTracks(any(TrackAdminQuery.class))).thenReturn(page);

        MvcResult res = mockMvc.perform(get("/admin/music/tracks")
                        .param("keyword", "Backend")
                        .param("status", "1")
                        .param("albumId", "10")
                        .param("pageNo", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldPageAdminTracks", res);
    }

    @Test
    @DisplayName("创建歌曲（后台）")
    void shouldCreateTrack() throws Exception {
        TrackAdminSaveRequest request = new TrackAdminSaveRequest();
        request.setTitle("New Track");
        request.setAlbumId(9L);
        request.setArtistIds(Arrays.asList("1", "2"));
        request.setDurationSeconds(200);

        when(musicAdminService.createTrack(any(TrackAdminSaveRequest.class))).thenReturn(909L);

        MvcResult res = mockMvc.perform(post("/admin/music/tracks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldCreateTrack", res);
    }

    @Test
    @DisplayName("更新歌曲（后台）")
    void shouldUpdateTrack() throws Exception {
        TrackAdminSaveRequest request = new TrackAdminSaveRequest();
        request.setTitle("Updated Track");
        request.setDurationSeconds(180);

        doNothing().when(musicAdminService).updateTrack(eq(110L), any(TrackAdminSaveRequest.class));

        MvcResult res = mockMvc.perform(put("/admin/music/tracks/{id}", 110L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateTrack", res);
    }

    @Test
    @DisplayName("删除歌曲（后台）")
    void shouldDeleteTrack() throws Exception {
        when(musicAdminService.deleteTrack(120L)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/admin/music/tracks/{id}", 120L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeleteTrack", res);
    }

    @Test
    @DisplayName("批量删除歌曲（后台）")
    void shouldBatchDeleteTracks() throws Exception {
        IdListRequest body = new IdListRequest();
        body.setIds(Arrays.asList(1L, 2L, 3L));

        when(musicAdminService.deleteTracksBatch(body.getIds())).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/admin/music/tracks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldBatchDeleteTracks", res);
    }

    @Test
    @DisplayName("上传母带并转码（后台）")
    void shouldUploadMaster() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "master.flac", "audio/flac", "dummy".getBytes(StandardCharsets.UTF_8));

        List<MusicSourceDto> sources = Collections.singletonList(sampleSourceDto(301L));

        when(musicAdminService.uploadMasterAndTranscode(eq(130L), any(), eq(AudioQualityLevel.LOSSLESS)))
                .thenReturn(sources);

        MvcResult res = mockMvc.perform(multipart("/admin/music/tracks/{id}/sources", 130L)
                        .file(file)
                        .param("masterLevel", String.valueOf(AudioQualityLevel.LOSSLESS.getCode())))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUploadMaster", res);
    }

    @Test
    @DisplayName("分页获取歌单（后台）")
    void shouldPagePlaylists() throws Exception {
        Page<PlaylistAdminDto> page = new Page<>(1, 5);
        PlaylistAdminDto dto = new PlaylistAdminDto();
        dto.setId(210L);
        dto.setTitle("Chill");
        page.setRecords(Collections.singletonList(dto));

        when(musicAdminService.pagePlaylists(any(PlaylistAdminQuery.class))).thenReturn(page);

        MvcResult res = mockMvc.perform(get("/admin/music/playlists")
                        .param("keyword", "Chill")
                        .param("pageNo", "1")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldPagePlaylists", res);
    }

    @Test
    @DisplayName("创建歌单（后台）")
    void shouldCreatePlaylist() throws Exception {
        PlaylistAdminSaveRequest request = new PlaylistAdminSaveRequest();
        request.setTitle("New Playlist");
        request.setCoverUrl("/cover/new-list.png");

        when(musicAdminService.createPlaylist(any(PlaylistAdminSaveRequest.class))).thenReturn(220L);

        MvcResult res = mockMvc.perform(post("/admin/music/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldCreatePlaylist", res);
    }

    @Test
    @DisplayName("更新歌单（后台）")
    void shouldUpdatePlaylist() throws Exception {
        PlaylistAdminSaveRequest request = new PlaylistAdminSaveRequest();
        request.setTitle("Updated Playlist");

        doNothing().when(musicAdminService).updatePlaylist(eq(230L), any(PlaylistAdminSaveRequest.class));

        MvcResult res = mockMvc.perform(put("/admin/music/playlists/{id}", 230L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdatePlaylist", res);
    }

    @Test
    @DisplayName("删除歌单（后台）")
    void shouldDeletePlaylist() throws Exception {
        when(musicAdminService.deletePlaylist(240L)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/admin/music/playlists/{id}", 240L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeletePlaylist", res);
    }

    @Test
    @DisplayName("保存歌单歌曲排序（后台）")
    void shouldSavePlaylistTracks() throws Exception {
        List<PlaylistTrackSaveItem> items = Arrays.asList(
                buildPlaylistItem(1L, 1),
                buildPlaylistItem(2L, 2)
        );

        doNothing().when(musicAdminService).savePlaylistTracks(eq(250L), any(List.class));

        MvcResult res = mockMvc.perform(put("/admin/music/playlists/{id}/tracks", 250L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(items)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldSavePlaylistTracks", res);
    }

    @Test
    @DisplayName("分页获取专辑（后台）")
    void shouldPageAlbums() throws Exception {
        Page<AlbumAdminDto> page = new Page<>(1, 5);
        AlbumAdminDto dto = new AlbumAdminDto();
        dto.setId(310L);
        dto.setTitle("Collection");
        page.setRecords(Collections.singletonList(dto));

        when(musicAdminService.pageAlbums(any(AlbumAdminQuery.class))).thenReturn(page);

        MvcResult res = mockMvc.perform(get("/admin/music/albums")
                        .param("keyword", "Collect")
                        .param("pageNo", "1")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldPageAlbums", res);
    }

    @Test
    @DisplayName("创建专辑（后台）")
    void shouldCreateAlbum() throws Exception {
        AlbumAdminSaveRequest request = new AlbumAdminSaveRequest();
        request.setTitle("New Album");
        request.setArtistName("Someone");

        when(musicAdminService.createAlbum(any(AlbumAdminSaveRequest.class))).thenReturn(320L);

        MvcResult res = mockMvc.perform(post("/admin/music/albums")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldCreateAlbum", res);
    }

    @Test
    @DisplayName("更新专辑（后台）")
    void shouldUpdateAlbum() throws Exception {
        AlbumAdminSaveRequest request = new AlbumAdminSaveRequest();
        request.setTitle("Updated Album");

        doNothing().when(musicAdminService).updateAlbum(eq(330L), any(AlbumAdminSaveRequest.class));

        MvcResult res = mockMvc.perform(put("/admin/music/albums/{id}", 330L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateAlbum", res);
    }

    @Test
    @DisplayName("删除专辑（后台）")
    void shouldDeleteAlbum() throws Exception {
        when(musicAdminService.deleteAlbum(340L)).thenReturn(true);

        MvcResult res = mockMvc.perform(delete("/admin/music/albums/{id}", 340L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldDeleteAlbum", res);
    }

    @Test
    @DisplayName("更新专辑歌曲顺序（后台）")
    void shouldUpdateAlbumTrackOrder() throws Exception {
        List<String> trackIds = Arrays.asList("501", "502", "503");

        doNothing().when(musicAdminService).updateAlbumTrackOrder(eq(350L), any(List.class));

        MvcResult res = mockMvc.perform(put("/admin/music/albums/{id}/tracks/order", 350L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(trackIds)))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldUpdateAlbumTrackOrder", res);
    }

    @Test
    @DisplayName("移除专辑歌曲（后台）")
    void shouldRemoveAlbumTrack() throws Exception {
        doNothing().when(musicAdminService).removeAlbumTrack(360L, 361L);

        MvcResult res = mockMvc.perform(delete("/admin/music/albums/{albumId}/tracks/{trackId}", 360L, 361L))
                .andExpect(status().isOk())
                .andReturn();

        print("shouldRemoveAlbumTrack", res);
    }

    private TrackDto sampleTrackDto(Long id) {
        return TrackDto.builder()
                .contentId(id)
                .title("Track " + id)
                .coverUrl("/cover/" + id + ".png")
                .primaryArtistName("Artist")
                .durationSeconds(180)
                .playCount(1000L)
                .build();
    }

    private PlaylistCardDto samplePlaylistCard() {
        return PlaylistCardDto.builder()
                .id(2L)
                .title("Playlist")
                .coverUrl("/cover/playlist.png")
                .trackCount(10)
                .isPublic(true)
                .build();
    }

    private AlbumCardDto sampleAlbumCard() {
        return AlbumCardDto.builder()
                .id(3L)
                .title("Album")
                .coverUrl("/cover/album-card.png")
                .artistName("Artist")
                .trackCount(8)
                .totalDurationSeconds(2000)
                .build();
    }

    private MusicSourceDto sampleSourceDto(Long id) {
        return MusicSourceDto.builder()
                .id(id)
                .format("MP3")
                .bitrateKbps(320)
                .sizeBytes(123456L)
                .url("/musics/" + id + ".mp3")
                .build();
    }

    private PlaylistTrackSaveItem buildPlaylistItem(Long id, Integer order) {
        PlaylistTrackSaveItem item = new PlaylistTrackSaveItem();
        item.setContentId(id);
        item.setSortOrder(order);
        return item;
    }
}
