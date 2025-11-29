package com.acgn.service.impl.music;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.Album;
import com.acgn.entity.Playlist;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ArtistMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.music.MusicService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MusicServiceImpl implements MusicService {

    private final MusicMapper musicMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final ArtistMapper artistMapper;
    private final UserActionMapper userActionMapper;
    private final AlbumMapper albumMapper;

    @Override
    public MusicHomeDto getHomeData(Long currentUserId) {
        List<PlaylistCardDto> recommendPlaylists = playlistMapper.selectRecommendPlaylists(6);
        List<TrackDto> newReleases = musicMapper.selectNewReleases(12);
        List<TrackDto> hotTracks = musicMapper.selectHotTracks(12);

        List<TrackDto> recentPlayed = Collections.emptyList();
        if (currentUserId != null) {
            List<Long> recentTrackIds = userActionMapper.selectRecentContentIds(currentUserId, 5);
            if (!CollectionUtils.isEmpty(recentTrackIds)) {
                recentPlayed = musicMapper.selectTracksByContentIds(recentTrackIds);
            }
        }

        return MusicHomeDto.builder()
                .recommendPlaylists(defaultList(recommendPlaylists))
                .newReleases(defaultList(newReleases))
                .hotTracks(defaultList(hotTracks))
                .recentPlayed(defaultList(recentPlayed))
                .build();
    }

    @Override
    public MusicDiscoverDto getDiscoverData(Long currentUserId) {
        List<TrackDto> newTracks = musicMapper.selectNewReleases(20);
        List<PlaylistCardDto> topPlaylists = playlistMapper.selectTopPlaylists(12);
        List<ArtistDto> recommendArtists = artistMapper.selectRecommendArtists(12);
        List<AlbumCardDto> newAlbums = albumMapper.selectNewAlbums(12);

        return MusicDiscoverDto.builder()
                .newTracks(defaultList(newTracks))
                .topPlaylists(defaultList(topPlaylists))
                .recommendArtists(defaultList(recommendArtists))
                .newAlbums(defaultList(newAlbums))
                .build();
    }

    @Override
    public PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId) {
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || Objects.equals(playlist.getIsDeleted(), 1)) {
            throw new RuntimeException("Playlist not found");
        }

        List<Long> contentIds = playlistTrackMapper.selectContentIdsOrderBySort(playlistId);
        List<TrackDto> tracks = CollectionUtils.isEmpty(contentIds)
                ? Collections.emptyList()
                : musicMapper.selectTracksByContentIds(contentIds);

        int trackCount = CollectionUtils.isEmpty(tracks) ? 0 : tracks.size();
        int totalDurationSeconds = CollectionUtils.isEmpty(tracks) ? 0 : tracks.stream()
                .map(TrackDto::getDurationSeconds)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        List<String> tags = Collections.emptyList();
        if (playlist.getTagText() != null) {
            tags = Arrays.stream(playlist.getTagText().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }

        return PlaylistDetailDto.builder()
                .id(playlist.getId())
                .title(playlist.getTitle())
                .description(playlist.getDescription())
                .coverUrl(playlist.getCoverUrl())
                .tags(defaultList(tags))
                .trackCount(trackCount)
                .totalDurationSeconds(totalDurationSeconds)
                .tracks(defaultList(tracks))
                .isPublic(playlist.getIsPublic() == null ? null : playlist.getIsPublic() == 1)
                .ownerName(playlist.getOwnerName())
                .typeText(resolvePlaylistTypeText(playlist.getType()))
                .build();
    }

    @Override
    public ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId) {
        ArtistDto artist = artistMapper.selectArtistById(artistId);
        List<TrackDto> hotTracks = musicMapper.selectHotTracksByArtist(artistId, 20);
        List<AlbumCardDto> albums = albumMapper.selectAlbumsByArtist(artistId);

        return ArtistDetailDto.builder()
                .artist(artist)
                .hotTracks(defaultList(hotTracks))
                .albums(defaultList(albums))
                .build();
    }

    @Override
    public TrackDetailDto getTrackDetail(Long trackId, Long currentUserId) {
        TrackDetailDto detail = musicMapper.selectTrackDetail(trackId);
        List<MusicSourceDto> sources = musicMapper.selectTrackSources(trackId);

        if (detail == null) {
            // TODO 查询 track 基础信息
            detail = TrackDetailDto.builder().id(trackId).build();
        }

        detail.setSources(defaultList(sources));
        return detail;
    }

    @Override
    public MusicSearchResultDto search(String keyword, Long currentUserId) {
        List<TrackDto> tracks = musicMapper.searchTracks(keyword);
        List<PlaylistCardDto> playlists = playlistMapper.selectPlaylistsByKeyword(keyword);
        List<ArtistDto> artists = artistMapper.searchArtists(keyword);

        return MusicSearchResultDto.builder()
                .tracks(defaultList(tracks))
                .playlists(defaultList(playlists))
                .artists(defaultList(artists))
                .build();
    }

    @Override
    public void recordPlay(Long trackId, Long currentUserId) {
        if (currentUserId == null) {
            return;
        }
        // TODO: 向 user_action 表记录播放行为，并更新 content_stats 播放量
        // userActionMapper.insert(...)
        // contentStatsMapper.incrementViewCount(trackId)
    }

    @Override
    public void recordPlayProgress(Long trackId, Long currentUserId, long progressSeconds) {
        if (currentUserId == null) {
            return;
        }
        // TODO: 记录播放进度，覆盖或新增对应的 user_action 行为
        // userActionMapper.upsertPlayProgress(currentUserId, trackId, progressSeconds)
    }

    @Override
    public AlbumDetailDto getAlbumDetail(Long albumId, Long currentUserId) {
        Album album = albumMapper.selectById(albumId);
        if (album == null || Objects.equals(album.getIsDeleted(), 1)) {
            throw new RuntimeException("Album not found");
        }

        List<TrackDto> tracks = defaultList(musicMapper.selectTracksByAlbumId(albumId));
        int trackCount = tracks.size();
        int totalDurationSeconds = tracks.stream()
                .map(TrackDto::getDurationSeconds)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        String releaseDate = null;
        if (album.getReleaseDate() != null) {
            releaseDate = album.getReleaseDate().format(DateTimeFormatter.ISO_DATE);
        }

        return AlbumDetailDto.builder()
                .id(album.getId())
                .title(album.getTitle())
                .coverUrl(album.getCoverUrl())
                .artistName(album.getArtistName())
                .description(album.getDescription())
                .releaseDate(releaseDate)
                .trackCount(trackCount)
                .totalDurationSeconds(totalDurationSeconds)
                .tracks(tracks)
                .build();
    }

    @Override
    public List<AlbumCardDto> listArtistAlbums(Long artistId) {
        return defaultList(albumMapper.selectAlbumsByArtist(artistId));
    }

    @Override
    public List<AlbumCardDto> listLibraryAlbums(Long currentUserId) {
        return defaultList(albumMapper.selectLibraryAlbums(currentUserId));
    }

    private <T> List<T> defaultList(List<T> source) {
        if (CollectionUtils.isEmpty(source)) {
            return Collections.emptyList();
        }
        return source.stream().collect(Collectors.toList());
    }

    private String resolvePlaylistTypeText(Integer type) {
        if (type == null) {
            return null;
        }
        switch (type) {
            case 0:
                return "系统歌单";
            case 1:
                return "用户歌单";
            case 2:
                return "专题歌单";
            default:
                return "歌单";
        }
    }
}
