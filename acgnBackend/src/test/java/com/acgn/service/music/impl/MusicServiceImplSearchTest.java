package com.acgn.service.music.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.MusicArtistMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PersonMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.history.HistoryService;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class MusicServiceImplSearchTest {

    @Mock
    private ContentMapper contentMapper;
    @Mock
    private MusicMapper musicMapper;
    @Mock
    private MusicSourceMapper musicSourceMapper;
    @Mock
    private PlaylistMapper playlistMapper;
    @Mock
    private PlaylistTrackMapper playlistTrackMapper;
    @Mock
    private AlbumMapper albumMapper;
    @Mock
    private PersonMapper personMapper;
    @Mock
    private MusicArtistMapper musicArtistMapper;
    @Mock
    private ContentStatsMapper contentStatsMapper;
    @Mock
    private UserActionMapper userActionMapper;
    @Mock
    private FavoriteItemMapper favoriteItemMapper;
    @Mock
    private HistoryService historyService;

    private MusicServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        service = new MusicServiceImpl(
                contentMapper,
                musicMapper,
                musicSourceMapper,
                playlistMapper,
                playlistTrackMapper,
                albumMapper,
                personMapper,
                musicArtistMapper,
                contentStatsMapper,
                userActionMapper,
                favoriteItemMapper,
                historyService
        );
    }

    @Test
    void search_shouldFallbackToChineseKeyword_whenMixedKeywordHasNoDirectHit() {
        MusicSearchQuery query = new MusicSearchQuery();
        query.setKeyword("空气yong");
        query.setPageNo(1);
        query.setPageSize(20);

        when(contentMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(playlistMapper.selectPlaylistsByKeyword("空气yong")).thenReturn(Collections.emptyList());
        when(albumMapper.selectAlbumsByKeyword("空气yong")).thenReturn(Collections.emptyList());
        when(personMapper.search("空气yong", 20)).thenReturn(Collections.emptyList());

        AlbumCardDto fallbackAlbum = AlbumCardDto.builder()
                .id(2028471838506811393L)
                .title("空气蛹 - EP")
                .build();
        when(playlistMapper.selectPlaylistsByKeyword("空气")).thenReturn(Collections.emptyList());
        when(albumMapper.selectAlbumsByKeyword("空气")).thenReturn(Collections.singletonList(fallbackAlbum));
        when(personMapper.search("空气", 20)).thenReturn(Collections.emptyList());

        MusicSearchResultDto result = service.search(query, 100L);

        assertEquals(1, result.getAlbums().size());
        assertEquals("空气蛹 - EP", result.getAlbums().get(0).getTitle());
        verify(albumMapper).selectAlbumsByKeyword("空气");
    }

    @Test
    void search_shouldNotFallback_whenKeywordIsNotMixed() {
        MusicSearchQuery query = new MusicSearchQuery();
        query.setKeyword("空气");
        query.setPageNo(1);
        query.setPageSize(20);

        when(contentMapper.selectList(any())).thenReturn(Collections.emptyList());
        AlbumCardDto album = AlbumCardDto.builder().id(1L).title("空气蛹 - EP").build();
        when(playlistMapper.selectPlaylistsByKeyword("空气")).thenReturn(Collections.emptyList());
        when(albumMapper.selectAlbumsByKeyword("空气")).thenReturn(Collections.singletonList(album));
        when(personMapper.search("空气", 20)).thenReturn(Collections.emptyList());

        MusicSearchResultDto result = service.search(query, 100L);

        assertEquals(1, result.getAlbums().size());
        verify(albumMapper, times(1)).selectAlbumsByKeyword("空气");
    }
}
