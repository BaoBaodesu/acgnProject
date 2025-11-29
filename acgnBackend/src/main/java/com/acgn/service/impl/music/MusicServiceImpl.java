package com.acgn.service.impl.music;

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
import com.acgn.mapper.ArtistMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.music.MusicService;
import com.acgn.mapper.ContentStatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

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
    private final ContentStatsMapper contentStatsMapper;
    private final UserActionMapper userActionMapper;

    @Override
    public MusicHomeDto getHomeData(Long currentUserId) {
        List<PlaylistCardDto> recommendPlaylists = playlistMapper.selectRecommendPlaylists(6);
        List<TrackDto> newReleases = musicMapper.selectNewReleases(12);
        List<TrackDto> hotTracks = musicMapper.selectHotTracks(12);

        List<TrackDto> recentPlayed = Collections.emptyList();
        if (currentUserId != null) {
            List<Long> recentTrackIds = userActionMapper.selectRecentContentIds(currentUserId, 5);
            if (!CollectionUtils.isEmpty(recentTrackIds)) {
                recentPlayed = musicMapper.selectTracksByIds(recentTrackIds);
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

        return MusicDiscoverDto.builder()
                .newTracks(defaultList(newTracks))
                .topPlaylists(defaultList(topPlaylists))
                .recommendArtists(defaultList(recommendArtists))
                .build();
    }

    @Override
    public PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId) {
        PlaylistDetailDto baseInfo = playlistMapper.selectPlaylistDetail(playlistId);
        List<TrackDto> tracks = playlistTrackMapper.selectTracksByPlaylistId(playlistId);

        int trackCount = CollectionUtils.isEmpty(tracks) ? 0 : tracks.size();
        int totalDurationSeconds = CollectionUtils.isEmpty(tracks) ? 0 : tracks.stream()
                .map(TrackDto::getDurationSeconds)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        PlaylistDetailDto.PlaylistDetailDtoBuilder builder = PlaylistDetailDto.builder();
        if (baseInfo != null) {
            builder.id(baseInfo.getId())
                    .title(baseInfo.getTitle())
                    .description(baseInfo.getDescription())
                    .coverUrl(baseInfo.getCoverUrl())
                    .tags(baseInfo.getTags());
        } else {
            // TODO 从 playlist 表查询基础信息
            builder.id(playlistId);
        }

        return builder.trackCount(trackCount)
                .totalDurationSeconds(totalDurationSeconds)
                .tracks(defaultList(tracks))
                .build();
    }

    @Override
    public ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId) {
        ArtistDto artist = artistMapper.selectArtistById(artistId);
        List<TrackDto> hotTracks = musicMapper.selectHotTracksByArtist(artistId, 20);
        List<PlaylistCardDto> albums = artistMapper.selectAlbumsByArtist(artistId);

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
        List<PlaylistCardDto> playlists = playlistMapper.searchPlaylists(keyword);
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

    private <T> List<T> defaultList(List<T> source) {
        if (CollectionUtils.isEmpty(source)) {
            return Collections.emptyList();
        }
        return source.stream().collect(Collectors.toList());
    }
}
