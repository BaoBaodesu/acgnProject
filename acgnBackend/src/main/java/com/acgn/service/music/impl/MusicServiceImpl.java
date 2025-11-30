package com.acgn.service.music.impl;

import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Person;
import com.acgn.entity.Playlist;
import com.acgn.entity.PlaylistTrack;
import com.acgn.entity.UserAction;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PersonMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.music.MusicService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MusicServiceImpl implements MusicService {

    private final ContentMapper contentMapper;
    private final MusicMapper musicMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final PersonMapper personMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final UserActionMapper userActionMapper;

    @Override
    public MusicHomeDto getHome(Long currentUserId) {
        List<PlaylistCardDto> recommendPlaylists = playlistMapper.selectList(new QueryWrapper<Playlist>()
                        .eq("type", 0)
                        .eq("is_public", 1)
                        .last("limit 6"))
                .stream().map(this::toPlaylistCard).collect(Collectors.toList());

        List<TrackDto> newTracks = buildTracksByContentIds(fetchContentIdsOrdered("create_time desc", 12));
        List<TrackDto> hotTracks = buildTracksByStats(12);
        List<TrackDto> recent = currentUserId == null ? Collections.emptyList() : buildRecent(currentUserId);

        return MusicHomeDto.builder()
                .recommendPlaylists(defaultList(recommendPlaylists))
                .newTracks(defaultList(newTracks))
                .hotTracks(defaultList(hotTracks))
                .recentPlayed(defaultList(recent))
                .build();
    }

    @Override
    public PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId) {
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || Objects.equals(playlist.getIsDeleted(), 1)) {
            throw new RuntimeException("Playlist not found");
        }
        List<PlaylistTrack> mappings = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", playlistId)
                .orderByAsc("sort_order"));
        List<Long> ids = mappings.stream().map(PlaylistTrack::getContentId).collect(Collectors.toList());
        List<TrackDto> tracks = buildTracksByContentIds(ids);
        int totalDuration = tracks.stream().filter(t -> t.getDurationSeconds() != null)
                .mapToInt(TrackDto::getDurationSeconds).sum();
        return PlaylistDetailDto.builder()
                .id(playlist.getId())
                .title(playlist.getTitle())
                .coverUrl(playlist.getCoverUrl())
                .description(playlist.getDescription())
                .tags(parseTags(playlist.getTagText()))
                .trackCount(tracks.size())
                .totalDurationSeconds(totalDuration)
                .tracks(defaultList(tracks))
                .isPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1)
                .ownerName(playlist.getOwnerName())
                .typeText(null)
                .build();
    }

    @Override
    public TrackDetailDto getTrackDetail(Long contentId, Long currentUserId) {
        TrackDto track = buildTrack(contentId);
        if (track == null) {
            throw new RuntimeException("Track not found");
        }
        Music music = musicMapper.selectById(contentId);
        List<MusicSourceDto> sources = Collections.emptyList();
        if (music != null) {
            sources = musicSourceMapper.selectList(new QueryWrapper<MusicSource>()
                            .eq("music_id", music.getId())
                            .orderByDesc("quality_level"))
                    .stream()
                    .map(this::toSourceDto)
                    .collect(Collectors.toList());
        }
        return TrackDetailDto.builder()
                .contentId(track.getContentId())
                .title(track.getTitle())
                .coverUrl(track.getCoverUrl())
                .primaryArtistName(track.getPrimaryArtistName())
                .albumTitle(track.getAlbumTitle())
                .durationSeconds(track.getDurationSeconds())
                .playCount(track.getPlayCount())
                .sources(defaultList(sources))
                .build();
    }

    @Override
    public AlbumDetailDto getAlbumDetail(Long albumId, Long currentUserId) {
        Album album = albumMapper.selectById(albumId);
        if (album == null || Objects.equals(album.getIsDeleted(), 1)) {
            throw new RuntimeException("Album not found");
        }
        List<Music> albumTracks = musicMapper.selectList(new QueryWrapper<Music>().eq("album_id", albumId));
        List<Long> ids = albumTracks.stream().map(Music::getId).collect(Collectors.toList());
        List<TrackDto> tracks = buildTracksByContentIds(ids);
        int totalDuration = tracks.stream().filter(t -> t.getDurationSeconds() != null)
                .mapToInt(TrackDto::getDurationSeconds).sum();
        return AlbumDetailDto.builder()
                .id(album.getId())
                .title(album.getTitle())
                .coverUrl(album.getCoverUrl())
                .artistName(album.getArtistName())
                .description(album.getDescription())
                .releaseDate(album.getReleaseDate() == null ? null : album.getReleaseDate().toString())
                .trackCount(tracks.size())
                .totalDurationSeconds(totalDuration)
                .tracks(defaultList(tracks))
                .build();
    }

    @Override
    public ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId) {
        Person artist = personMapper.selectById(artistId);
        List<TrackDto> tracks = buildTracksByContentIds(fetchContentIdsOrdered("create_time desc", 20));
        return ArtistDetailDto.builder()
                .artist(null)
                .hotTracks(defaultList(tracks))
                .albums(Collections.emptyList())
                .build();
    }

    @Override
    public MusicSearchResultDto search(MusicSearchQuery query, Long currentUserId) {
        String keyword = query == null ? null : query.getKeyword();
        List<TrackDto> tracks = Collections.emptyList();
        if (keyword != null && !keyword.isEmpty()) {
            List<Long> ids = contentMapper.selectList(new QueryWrapper<Content>()
                            .eq("content_type", 6)
                            .like("title", keyword)
                            .last("limit 20"))
                    .stream().map(Content::getId).collect(Collectors.toList());
            tracks = buildTracksByContentIds(ids);
        }
        return MusicSearchResultDto.builder()
                .tracks(defaultList(tracks))
                .playlists(Collections.emptyList())
                .albums(Collections.emptyList())
                .artists(Collections.emptyList())
                .build();
    }

    @Override
    public void recordPlay(Long contentId, Long currentUserId, Long positionSeconds) {
        if (currentUserId == null || contentId == null) {
            return;
        }
        UserAction action = new UserAction();
        action.setUid(currentUserId);
        action.setContentId(contentId);
        action.setContentType(6);
        action.setAction(1);
        action.setValue(positionSeconds);
        action.setCreatedAt(LocalDateTime.now());
        userActionMapper.insert(action);
        incrementView(contentId);
    }

    @Override
    public void recordPlayProgress(Long contentId, Long currentUserId, Long positionSeconds) {
        recordPlay(contentId, currentUserId, positionSeconds);
    }

    private void incrementView(Long contentId) {
        ContentStats stats = contentStatsMapper.selectById(contentId);
        if (stats == null) {
            stats = new ContentStats();
            stats.setContentId(contentId);
            stats.setContentType(6);
            stats.setViewCount(1L);
            stats.setLastFlushTime(LocalDateTime.now());
            contentStatsMapper.insert(stats);
        } else {
            Long current = stats.getViewCount() == null ? 0L : stats.getViewCount();
            stats.setViewCount(current + 1);
            stats.setLastFlushTime(LocalDateTime.now());
            contentStatsMapper.updateById(stats);
        }
    }

    private List<TrackDto> buildRecent(Long userId) {
        List<UserAction> actions = userActionMapper.selectList(new QueryWrapper<UserAction>()
                .eq("uid", userId)
                .eq("content_type", 6)
                .orderByDesc("created_at")
                .last("limit 5"));
        List<Long> ids = actions.stream().map(UserAction::getContentId).collect(Collectors.toList());
        return buildTracksByContentIds(ids);
    }

    private List<Long> fetchContentIdsOrdered(String order, int limit) {
        return contentMapper.selectList(new QueryWrapper<Content>()
                        .eq("content_type", 6)
                        .eq("is_deleted", 0)
                        .last("order by " + order + " limit " + limit))
                .stream().map(Content::getId).collect(Collectors.toList());
    }

    private List<TrackDto> buildTracksByStats(int limit) {
        List<ContentStats> stats = contentStatsMapper.selectList(new QueryWrapper<ContentStats>()
                .eq("content_type", 6)
                .orderByDesc("view_count")
                .last("limit " + limit));
        List<Long> ids = stats.stream().map(ContentStats::getContentId).collect(Collectors.toList());
        return buildTracksByContentIds(ids);
    }

    private List<TrackDto> buildTracksByContentIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream()
                .map(this::buildTrack)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private TrackDto buildTrack(Long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null || Objects.equals(content.getIsDeleted(), 1)) {
            return null;
        }
        Music music = musicMapper.selectById(contentId);
        ContentStats stats = contentStatsMapper.selectById(contentId);
        return TrackDto.builder()
                .contentId(content.getId())
                .title(content.getTitle())
                .coverUrl(content.getCoverUrl())
                .albumTitle(music == null ? null : music.getAlbum())
                .primaryArtistName(music == null ? null : music.getArtist())
                .durationSeconds(music == null ? null : music.getDurationSeconds())
                .playCount(stats == null ? null : stats.getViewCount())
                .build();
    }

    private PlaylistCardDto toPlaylistCard(Playlist playlist) {
        PlaylistCardDto dto = new PlaylistCardDto();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setDescription(playlist.getDescription());
        dto.setTrackCount(null);
        dto.setViewCount(playlist.getPlayCount());
        dto.setTagText(playlist.getTagText());
        dto.setIsPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1);
        dto.setOwnerName(playlist.getOwnerName());
        return dto;
    }

    private MusicSourceDto toSourceDto(MusicSource source) {
        return MusicSourceDto.builder()
                .id(source.getId())
                .qualityLevel(source.getQualityLevel())
                .codec(source.getCodec())
                .bitrateKbps(source.getBitrateKbps())
                .sampleRate(source.getSampleRate())
                .bitDepth(source.getBitDepth())
                .durationSeconds(source.getDurationSeconds())
                .url(source.getUrl())
                .build();
    }

    private List<String> parseTags(String text) {
        if (text == null || text.isEmpty()) {
            return Collections.emptyList();
        }
        String[] parts = text.split(",");
        List<String> tags = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (!t.isEmpty()) {
                tags.add(t);
            }
        }
        return tags;
    }

    private <T> List<T> defaultList(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
