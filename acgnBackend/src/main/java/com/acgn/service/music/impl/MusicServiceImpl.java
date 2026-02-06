package com.acgn.service.music.impl;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicLibraryDto;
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
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Playlist;
import com.acgn.entity.PlaylistTrack;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.entity.enums.FavoriteFolderType;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PersonMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.history.HistoryService;
import com.acgn.service.music.MusicService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

    private static final int STATUS_OFFLINE = 2;
    private static final int STATUS_ONLINE = 1;
    private static final int PLAYLIST_STATUS_OFFLINE = 1;

    private final ContentMapper contentMapper;
    private final MusicMapper musicMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final PersonMapper personMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final UserActionMapper userActionMapper;
    private final FavoriteItemMapper favoriteItemMapper;
    private final HistoryService historyService;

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
    public MusicLibraryDto getLibrary(Long currentUserId) {
        int recentLimit = 6;
        int trackLimit = 50;
        int artistLimit = 12;

        List<PlaylistCardDto> recentPlaylists = defaultList(playlistMapper.selectLibraryPlaylists(recentLimit));
        List<AlbumCardDto> recentAlbums = defaultList(albumMapper.selectLibraryAlbums(currentUserId));
        if (recentAlbums.size() > recentLimit) {
            recentAlbums = recentAlbums.subList(0, recentLimit);
        }
        List<ArtistDto> artists = defaultList(personMapper.selectLibraryArtists(artistLimit));
        List<AlbumCardDto> albums = defaultList(albumMapper.selectLibraryAlbums(currentUserId));
        List<TrackDto> tracks = defaultList(musicMapper.selectNewReleases(trackLimit));

        return MusicLibraryDto.builder()
                .recentPlaylists(recentPlaylists)
                .recentAlbums(recentAlbums)
                .artists(artists)
                .albums(albums)
                .tracks(tracks)
                .build();
    }

    @Override
    public PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId) {
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || Objects.equals(playlist.getIsDeleted(), 1)
                || Objects.equals(playlist.getStatus(), PLAYLIST_STATUS_OFFLINE)) {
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
                            .eq("content_id", music.getId())
                            .eq("status", 1)
                            .orderByDesc("bitrate_kbps"))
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
        List<Music> albumTracks = musicMapper.selectList(new QueryWrapper<Music>()
                .eq("album", album.getTitle())
                .eq("is_deleted", 0));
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
        ArtistDto artist = personMapper.selectArtistDetail(artistId);
        if (artist == null) {
            throw new RuntimeException("Artist not found");
        }
        List<AlbumCardDto> albums = albumMapper.selectAlbumsByArtist(artistId);
        List<TrackDto> tracks = buildTracksByContentIds(fetchContentIdsOrdered("create_time desc", 20));
        return ArtistDetailDto.builder()
                .artist(artist)
                .hotTracks(defaultList(tracks))
                .albums(defaultList(albums))
                .build();
    }

    @Override
    public MusicSearchResultDto search(MusicSearchQuery query, Long currentUserId) {
        String keyword = query == null ? null : query.getKeyword();
        List<TrackDto> tracks = Collections.emptyList();
        List<PlaylistCardDto> playlists = Collections.emptyList();
        List<AlbumCardDto> albums = Collections.emptyList();
        List<ArtistDto> artists = Collections.emptyList();
        if (keyword != null && !keyword.isEmpty()) {
            List<Long> ids = contentMapper.selectList(new QueryWrapper<Content>()
                            .eq("content_type", 6)
                            .eq("is_deleted", 0)
                            .ne("status", STATUS_OFFLINE)
                            .like("title", keyword)
                            .last("limit 20"))
                    .stream().map(Content::getId).collect(Collectors.toList());
            tracks = buildTracksByContentIds(ids);
            playlists = playlistMapper.selectPlaylistsByKeyword(keyword);
            albums = albumMapper.selectAlbumsByKeyword(keyword);
            artists = personMapper.selectArtistsByKeyword(keyword);
        }
        return MusicSearchResultDto.builder()
                .tracks(defaultList(tracks))
                .playlists(defaultList(playlists))
                .albums(defaultList(albums))
                .artists(defaultList(artists))
                .build();
    }

    @Override
    public void recordPlay(Long contentId, Long currentUserId, Long positionSeconds) {
        if (currentUserId == null || contentId == null) {
            return;
        }
        if (!historyService.isPaused(currentUserId)) {
            UserAction action = new UserAction();
            action.setUid(currentUserId);
            action.setContentId(contentId);
            action.setContentType(6);
            action.setAction(1);
            action.setValue(positionSeconds);
            action.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(action);
        }
        incrementView(contentId);
    }

    @Override
    public void recordPlayProgress(Long contentId, Long currentUserId, Long positionSeconds) {
        recordPlay(contentId, currentUserId, positionSeconds);
    }

    @Override
    public PageResult<PlaylistCardDto> pageMyFavoritePlaylists(Long currentUserId, int pageNo, int pageSize) {
        if (currentUserId == null) {
            return PageResult.empty(pageNo, pageSize);
        }
        long favoriteId = buildFavoriteId(currentUserId, FavoriteFolderType.MUSIC);
        Page<FavoriteItem> page = favoriteItemMapper.selectPageByFavoriteId(
                new Page<>(pageNo, pageSize), favoriteId, ContentType.MUSIC.getCode());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageNo, pageSize);
        }
        List<Long> playlistIds = page.getRecords().stream()
                .map(FavoriteItem::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(playlistIds)) {
            return PageResult.empty((int) page.getCurrent(), (int) page.getSize());
        }
        List<Playlist> playlists = playlistMapper.selectBatchIds(playlistIds);
        List<PlaylistCardDto> items = mapPlaylistCardsByOrder(playlistIds, playlists);
        return new PageResult<PlaylistCardDto>()
                .setTotal(page.getTotal())
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setItems(items);
    }

    @Override
    public boolean toggleFavoritePlaylist(Long currentUserId, Long playlistId, boolean favorite) {
        if (currentUserId == null || playlistId == null) {
            return false;
        }
        long favoriteId = buildFavoriteId(currentUserId, FavoriteFolderType.MUSIC);
        if (favorite) {
            addFavoriteItem(favoriteId, playlistId);
        } else {
            removeFavoriteItem(favoriteId, playlistId);
        }
        return favorite;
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
                .eq("action", 1)
                .orderByDesc("created_at")
                .last("limit 30"));
        List<Long> ids = actions.stream()
                .map(UserAction::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
        return buildTracksByContentIds(ids);
    }

    private List<Long> fetchContentIdsOrdered(String order, int limit) {
        return contentMapper.selectList(new QueryWrapper<Content>()
                        .eq("content_type", 6)
                        .eq("is_deleted", 0)
                        .ne("status", STATUS_OFFLINE)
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
        if (content == null || Objects.equals(content.getIsDeleted(), 1)
                || Objects.equals(content.getStatus(), STATUS_OFFLINE)) {
            return null;
        }
        Music music = musicMapper.selectById(contentId);
        if (music != null && Objects.equals(music.getStatus(), STATUS_OFFLINE)) {
            return null;
        }
        ContentStats stats = contentStatsMapper.selectById(contentId);
        String coverUrl = content.getCoverUrl();
        if ((coverUrl == null || coverUrl.trim().isEmpty()) && music != null
                && music.getAlbum() != null && !music.getAlbum().trim().isEmpty()) {
            Album album = albumMapper.selectOne(new QueryWrapper<Album>()
                    .eq("title", music.getAlbum())
                    .eq("is_deleted", 0)
                    .last("limit 1"));
            if (album != null) {
                coverUrl = album.getCoverUrl();
            }
        }

        return TrackDto.builder()
                .contentId(content.getId())
                .title(content.getTitle())
                .coverUrl(coverUrl)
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

    private List<PlaylistCardDto> mapPlaylistCardsByOrder(List<Long> orderedIds, List<Playlist> playlists) {
        if (CollectionUtils.isEmpty(orderedIds) || CollectionUtils.isEmpty(playlists)) {
            return Collections.emptyList();
        }
        return orderedIds.stream()
                .map(id -> playlists.stream()
                        .filter(p -> Objects.equals(p.getId(), id) && !Objects.equals(p.getIsDeleted(), 1))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .map(this::toPlaylistCard)
                .collect(Collectors.toList());
    }

    private void addFavoriteItem(long favoriteId, long playlistId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, ContentType.MUSIC.getCode())
                .eq(FavoriteItem::getTargetId, playlistId)
                .last("LIMIT 1"));
        if (existing == null) {
            FavoriteItem item = new FavoriteItem();
            item.setFavoriteId(favoriteId);
            item.setTargetType(ContentType.MUSIC.getCode());
            item.setTargetId(playlistId);
            item.setIsRemoved(0);
            item.setCreatedAt(LocalDateTime.now());
            favoriteItemMapper.insert(item);
        } else if (existing.getIsRemoved() != null && existing.getIsRemoved() != 0) {
            existing.setIsRemoved(0);
            favoriteItemMapper.updateById(existing);
        }
    }

    private void removeFavoriteItem(long favoriteId, long playlistId) {
        FavoriteItem existing = favoriteItemMapper.selectOne(new LambdaQueryWrapper<FavoriteItem>()
                .eq(FavoriteItem::getFavoriteId, favoriteId)
                .eq(FavoriteItem::getTargetType, ContentType.MUSIC.getCode())
                .eq(FavoriteItem::getTargetId, playlistId)
                .last("LIMIT 1"));
        if (existing != null) {
            existing.setIsRemoved(1);
            favoriteItemMapper.updateById(existing);
        }
    }

    private long buildFavoriteId(long uid, FavoriteFolderType folderType) {
        return uid * 100 + folderType.getCode();
    }

    private MusicSourceDto toSourceDto(MusicSource source) {
        Integer qualityLevel = source.getQualityLevel() != null ? source.getQualityLevel() : resolveQualityLevel(source);
        return MusicSourceDto.builder()
                .id(source.getId())
                .format(source.getFormat())
                .bitrateKbps(source.getBitrateKbps())
                .url(source.getUrl())
                .sizeBytes(source.getSizeBytes())
                .durationSeconds(source.getDurationSeconds())
                .qualityLevel(qualityLevel)
                .build();
    }

    private Integer resolveQualityLevel(MusicSource source) {
        if (source == null) {
            return null;
        }
        Integer bitrate = source.getBitrateKbps();
        if (bitrate != null) {
            if (bitrate >= 256) {
                return AudioQualityLevel.HIGH.getCode();
            }
            if (bitrate <= 128) {
                return AudioQualityLevel.STANDARD.getCode();
            }
        }
        if ("FLAC".equalsIgnoreCase(source.getFormat())) {
            return AudioQualityLevel.LOSSLESS.getCode();
        }
        if ("WAV".equalsIgnoreCase(source.getFormat()) || "AIFF".equalsIgnoreCase(source.getFormat())) {
            return AudioQualityLevel.HIRES.getCode();
        }
        return AudioQualityLevel.STANDARD.getCode();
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
