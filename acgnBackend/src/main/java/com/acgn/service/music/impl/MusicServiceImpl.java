package com.acgn.service.music.impl;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.AlbumDetailDto;
import com.acgn.dto.music.ArtistDetailDto;
import com.acgn.dto.music.MusicDiscoverDto;
import com.acgn.dto.music.MusicHomeDto;
import com.acgn.dto.music.MusicLibraryDto;
import com.acgn.dto.music.PersonalizedCardDto;
import com.acgn.dto.music.MusicSearchQuery;
import com.acgn.dto.music.MusicSearchResultDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.dto.music.TrackLyricsDto;
import com.acgn.dto.music.ArtistDto;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Music;
import com.acgn.entity.MusicArtist;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Person;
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
import com.acgn.mapper.MusicArtistMapper;
import com.acgn.mapper.PersonMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.music.support.LrcParser;
import com.acgn.service.history.HistoryService;
import com.acgn.service.music.MusicService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.DirectoryStream;


@Service
@RequiredArgsConstructor
public class MusicServiceImpl implements MusicService {

    private static final int STATUS_OFFLINE = 2;
    private static final int STATUS_ONLINE = 1;
    private static final int PLAYLIST_STATUS_OFFLINE = 1;
    private static final int PLAYLIST_TYPE_MY = 1;
    private static final int PLAYLIST_TYPE_SPECIAL = 2;

    private final ContentMapper contentMapper;
    private final MusicMapper musicMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final PersonMapper personMapper;
    private final MusicArtistMapper musicArtistMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final UserActionMapper userActionMapper;
    private final FavoriteItemMapper favoriteItemMapper;
    private final HistoryService historyService;

    @Value("${file.upload.audio-path:./FileData/music}")
    private String audioStoreDir;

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
        List<AlbumCardDto> hotAlbums = defaultList(albumMapper.selectHotAlbums(12));
        List<AlbumCardDto> latestAlbums = defaultList(albumMapper.selectNewAlbums(12));

        return MusicHomeDto.builder()
                .recommendPlaylists(defaultList(recommendPlaylists))
                .hotAlbums(hotAlbums)
                .latestAlbums(latestAlbums)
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

        List<PlaylistCardDto> recentPlaylists = Collections.emptyList();
        if (currentUserId != null) {
            recentPlaylists = defaultList(fetchRecentFavoritePlaylists(currentUserId, recentLimit));
        }

        List<AlbumCardDto> recentAlbums = currentUserId == null
                ? Collections.emptyList()
                : defaultList(albumMapper.selectLibraryAlbumsOrderByRecent(currentUserId, recentLimit));

        List<TrackDto> recentTracks = currentUserId == null
                ? Collections.emptyList()
                : defaultList(buildLibraryTracks(currentUserId, recentLimit));

        List<ArtistDto> artists = currentUserId == null
                ? Collections.emptyList()
                : defaultList(personMapper.selectLibraryArtists(currentUserId, artistLimit));
        List<AlbumCardDto> albums = currentUserId == null
                ? Collections.emptyList()
                : defaultList(albumMapper.selectLibraryAlbums(currentUserId));

        List<TrackDto> tracks = currentUserId == null
                ? Collections.emptyList()
                : defaultList(buildLibraryTracks(currentUserId, trackLimit));

        return MusicLibraryDto.builder()
                .recentPlaylists(recentPlaylists)
                .recentAlbums(recentAlbums)
                .recentTracks(recentTracks)
                .artists(artists)
                .albums(albums)
                .tracks(tracks)
                .build();
    }

    private List<PlaylistCardDto> fetchRecentFavoritePlaylists(Long uid, int limit) {
        long favoriteId = buildFavoriteId(uid, FavoriteFolderType.MUSIC);
        Page<FavoriteItem> page = favoriteItemMapper.selectPageByFavoriteId(new Page<>(1, limit), favoriteId, ContentType.MUSIC.getCode());
        if (page == null || CollectionUtils.isEmpty(page.getRecords())) {
            return Collections.emptyList();
        }
        List<Long> playlistIds = page.getRecords().stream()
                .map(FavoriteItem::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(playlistIds)) {
            return Collections.emptyList();
        }
        List<Playlist> playlists = playlistMapper.selectBatchIds(playlistIds);
        return mapPlaylistCardsByOrder(playlistIds, playlists);
    }

    private List<TrackDto> buildLibraryTracks(Long uid, int limit) {
        List<UserAction> actions = userActionMapper.selectList(new QueryWrapper<UserAction>()
                .eq("uid", uid)
                .eq("content_type", 6)
                .eq("action", 3)
                .orderByDesc("created_at")
                .last("limit " + limit));
        List<Long> ids = actions.stream().map(UserAction::getContentId).collect(Collectors.toList());
        return buildTracksByContentIds(ids);
    }

    @Override
    public List<PlaylistCardDto> listMyPlaylists(Long currentUserId) {
        if (currentUserId == null) return Collections.emptyList();
        ensureFavoriteSongsPlaylist(currentUserId);
        List<Playlist> list = playlistMapper.selectList(new QueryWrapper<Playlist>()
                .eq("owner_id", currentUserId)
                .in("type", PLAYLIST_TYPE_MY, PLAYLIST_TYPE_SPECIAL)
                .orderByDesc("update_time"));
        // 只保留一个「喜爱歌曲」：优先 short_name='favorite'，避免侧栏出现多个
        List<Playlist> favoriteOnly = list.stream()
                .filter(p -> "喜爱歌曲".equals(p.getTitle()) || "favorite".equals(p.getShortName()))
                .collect(Collectors.toList());
        Long keepFavoriteId = null;
        if (!favoriteOnly.isEmpty()) {
            Playlist preferred = favoriteOnly.stream()
                    .filter(p -> "favorite".equals(p.getShortName()))
                    .findFirst()
                    .orElse(favoriteOnly.get(0));
            keepFavoriteId = preferred.getId();
        }
        final Long singleFavoriteId = keepFavoriteId;
        List<Playlist> deduped = list.stream()
                .filter(p -> {
                    boolean isFav = "喜爱歌曲".equals(p.getTitle()) || "favorite".equals(p.getShortName());
                    if (!isFav) return true;
                    return singleFavoriteId != null && p.getId().equals(singleFavoriteId);
                })
                .collect(Collectors.toList());
        return deduped.stream().map(this::toPlaylistCard).collect(Collectors.toList());
    }

    @Override
    public Long createMyPlaylist(Long currentUserId, String title, String coverUrl, String description, Boolean isPublic) {
        if (currentUserId == null) return null;
        if (title == null || title.trim().isEmpty()) {
            throw new RuntimeException("title required");
        }
        Playlist p = new Playlist();
        p.setTitle(title.trim());
        p.setCoverUrl(coverUrl);
        p.setDescription(description);
        p.setOwnerId(currentUserId);
        p.setType(PLAYLIST_TYPE_MY);
        p.setIsPublic(Boolean.TRUE.equals(isPublic) ? 1 : 0);
        p.setStatus(0);
        p.setShortName(null);
        try {
            playlistMapper.insert(p);
            return p.getId();
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            // 对 owner_id + short_name 唯一约束做兼容，避免 short_name=null 写入导致无法创建用户歌单
            p.setShortName("");
            playlistMapper.insert(p);
            return p.getId();
        }
    }

    @Override
    public int addTracksToPlaylist(Long currentUserId, Long playlistId, List<Long> contentIds) {
        if (currentUserId == null || playlistId == null || CollectionUtils.isEmpty(contentIds)) return 0;

        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || !Objects.equals(playlist.getOwnerId(), currentUserId)) {
            throw new RuntimeException("playlist not found");
        }

        PlaylistTrack last = playlistTrackMapper.selectOne(new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", playlistId)
                .orderByDesc("sort_order")
                .last("limit 1"));
        int sort = last == null || last.getSortOrder() == null ? 1 : (last.getSortOrder() + 1);

        int added = 0;
        for (Long cid : contentIds) {
            if (cid == null) continue;

            Integer exists = playlistTrackMapper.selectCount(new QueryWrapper<PlaylistTrack>()
                    .eq("playlist_id", playlistId)
                    .eq("content_id", cid));
            if (exists != null && exists > 0) {
                continue;
            }

            PlaylistTrack pt = new PlaylistTrack();
            pt.setPlaylistId(playlistId);
            pt.setContentId(cid);
            pt.setSortOrder(sort++);
            try {
                playlistTrackMapper.insert(pt);
                added++;
            } catch (org.springframework.dao.DuplicateKeyException ex) {
                // uq_playlist_track 命中：说明已经在歌单里了，按幂等处理即可
            }

        }
        return added;
    }

    @Override
    public int removeTracksFromPlaylist(Long currentUserId, Long playlistId, List<Long> contentIds) {
        if (currentUserId == null || playlistId == null || CollectionUtils.isEmpty(contentIds)) return 0;

        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || !Objects.equals(playlist.getOwnerId(), currentUserId)) {
            throw new RuntimeException("playlist not found");
        }

        List<Long> normalizedIds = contentIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(normalizedIds)) {
            return 0;
        }

        QueryWrapper<PlaylistTrack> wrapper = new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", playlistId)
                .in("content_id", normalizedIds);
        return playlistTrackMapper.delete(wrapper);
    }

    @Override
    public boolean addTracksToLibrary(Long currentUserId, List<Long> contentIds) {
        if (currentUserId == null || CollectionUtils.isEmpty(contentIds)) return false;
        boolean any = false;
        for (Long cid : contentIds) {
            if (cid == null) continue;

            Integer exists = userActionMapper.selectCount(new QueryWrapper<UserAction>()
                    .eq("uid", currentUserId)
                    .eq("content_id", cid)
                    .eq("content_type", 6)
                    .eq("action", 3));
            if (exists != null && exists > 0) {
                continue;
            }

            UserAction action = new UserAction();
            action.setUid(currentUserId);
            action.setContentId(cid);
            action.setContentType(6);
            action.setAction(3);
            action.setValue(0L);
            action.setCreatedAt(LocalDateTime.now());
            userActionMapper.insert(action);

            ensureMusicArtistsFromArtistName(cid);
            incrementCollect(cid);
            any = true;
        }
        return any;
    }

    /**
     * 根据曲目 artist 字段（如 "A / B"）补齐 music_artist 表，使资料库艺人列表能显示所有艺人。
     */
    private void ensureMusicArtistsFromArtistName(Long contentId) {
        if (contentId == null) return;
        Music music = musicMapper.selectById(contentId);
        if (music == null || music.getArtist() == null || !music.getArtist().contains(" / ")) return;
        String[] parts = music.getArtist().split(" / ");
        int sortOrder = 0;
        LocalDateTime now = LocalDateTime.now();
        for (String part : parts) {
            String name = part.trim();
            if (name.isEmpty()) continue;
            Person p = personMapper.selectOne(new QueryWrapper<Person>().eq("name", name).last("limit 1"));
            if (p == null || p.getId() == null) continue;
            Long artistId = p.getId();
            Integer exists = musicArtistMapper.selectCount(new QueryWrapper<MusicArtist>()
                    .eq("music_id", contentId)
                    .eq("artist_id", artistId));
            if (exists != null && exists > 0) continue;
            MusicArtist ma = new MusicArtist();
            ma.setMusicId(contentId);
            ma.setArtistId(artistId);
            ma.setSortOrder(sortOrder++);
            ma.setCreateTime(now);
            musicArtistMapper.insert(ma);
        }
    }

    @Override
    public List<Long> getLibraryTrackIds(Long currentUserId) {
        if (currentUserId == null) return Collections.emptyList();
        List<UserAction> actions = userActionMapper.selectList(new QueryWrapper<UserAction>()
                .eq("uid", currentUserId)
                .eq("content_type", 6)
                .eq("action", 3));
        return actions.stream().map(UserAction::getContentId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    @Override
    public boolean removeTracksFromLibrary(Long currentUserId, List<Long> contentIds) {
        if (currentUserId == null || CollectionUtils.isEmpty(contentIds)) return false;
        List<Long> normalized = contentIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (normalized.isEmpty()) return false;
        int n = userActionMapper.delete(new QueryWrapper<UserAction>()
                .eq("uid", currentUserId)
                .eq("content_type", 6)
                .eq("action", 3)
                .in("content_id", normalized));
        return n > 0;
    }

    @Override
    public boolean unfavoriteTracks(Long currentUserId, List<Long> contentIds) {
        if (currentUserId == null || CollectionUtils.isEmpty(contentIds)) return false;
        Long favId = ensureFavoriteSongsPlaylist(currentUserId);
        if (favId == null) return false;
        List<Long> normalized = contentIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (normalized.isEmpty()) return false;
        int removed = removeTracksFromPlaylist(currentUserId, favId, normalized);
        return removed > 0;
    }

    @Override
    public boolean favoriteTracks(Long currentUserId, List<Long> contentIds) {
        if (currentUserId == null || CollectionUtils.isEmpty(contentIds)) return false;

        List<Long> normalizedIds = contentIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(normalizedIds)) {
            return false;
        }

        // Apple Music 逻辑：喜爱 = 加入喜爱歌曲播放列表 + 自动加入资料库
        addTracksToLibrary(currentUserId, normalizedIds);

        Long favPlaylistId = ensureFavoriteSongsPlaylist(currentUserId);
        addTracksToPlaylist(currentUserId, favPlaylistId, normalizedIds);
        return true;
    }

    private Long ensureFavoriteSongsPlaylist(Long uid) {
        // 优先按 short_name='favorite' 查询
        Playlist existByShortName = playlistMapper.selectOne(new QueryWrapper<Playlist>()
                .eq("owner_id", uid)
                .eq("short_name", "favorite"));
        if (existByShortName != null) {
            return existByShortName.getId();
        }

        // 兼容老数据：type=2 AND title='喜爱歌曲'
        List<Playlist> exist = playlistMapper.selectList(new QueryWrapper<Playlist>()
                .eq("owner_id", uid)
                .eq("type", PLAYLIST_TYPE_SPECIAL)
                .eq("title", "喜爱歌曲"));
        if (!CollectionUtils.isEmpty(exist)) {
            Playlist primary = exist.stream()
                    .filter(Objects::nonNull)
                    .sorted((a, b) -> {
                        LocalDateTime at = a.getCreateTime();
                        LocalDateTime bt = b.getCreateTime();
                        if (at != null && bt != null) {
                            int cmp = at.compareTo(bt);
                            if (cmp != 0) return cmp;
                        } else if (at != null) {
                            return -1;
                        } else if (bt != null) {
                            return 1;
                        }
                        Long aid = a.getId();
                        Long bid = b.getId();
                        if (aid == null && bid == null) return 0;
                        if (aid == null) return 1;
                        if (bid == null) return -1;
                        return aid.compareTo(bid);
                    })
                    .findFirst()
                    .orElse(null);
            if (primary != null) {
                List<Playlist> duplicates = exist.stream()
                        .filter(item -> item != null && !Objects.equals(item.getId(), primary.getId()))
                        .collect(Collectors.toList());
                if (!duplicates.isEmpty()) {
                    mergeFavoritePlaylists(primary, duplicates);
                }
                // 补齐 short_name
                primary.setShortName("favorite");
                playlistMapper.updateById(primary);
                return primary.getId();
            }
        }

        // 创建新的喜爱歌单，写入 short_name
        Playlist p = new Playlist();
        p.setTitle("喜爱歌曲");
        p.setDescription("系统自动创建");
        p.setOwnerId(uid);
        p.setType(PLAYLIST_TYPE_SPECIAL);
        p.setShortName("favorite");
        p.setIsPublic(0);
        p.setStatus(0);
        try {
            playlistMapper.insert(p);
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            // 并发场景：可能已被其他线程创建，重新查询
            Playlist retry = playlistMapper.selectOne(new QueryWrapper<Playlist>()
                    .eq("owner_id", uid)
                    .eq("short_name", "favorite"));
            return retry != null ? retry.getId() : null;
        }
        return p.getId();
    }

    private List<Long> getLikedTrackIds(Long uid) {
        if (uid == null) return Collections.emptyList();
        Long favId = ensureFavoriteSongsPlaylist(uid);
        if (favId == null) return Collections.emptyList();
        List<PlaylistTrack> list = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", favId)
                .orderByAsc("sort_order"));
        return list.stream().map(PlaylistTrack::getContentId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    private void mergeFavoritePlaylists(Playlist primary, List<Playlist> duplicates) {
        if (primary == null || CollectionUtils.isEmpty(duplicates)) {
            return;
        }
        Long primaryId = primary.getId();
        if (primaryId == null) {
            return;
        }
        PlaylistTrack last = playlistTrackMapper.selectOne(new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", primaryId)
                .orderByDesc("sort_order")
                .last("limit 1"));
        int sort = last == null || last.getSortOrder() == null ? 1 : last.getSortOrder() + 1;

        for (Playlist duplicate : duplicates) {
            if (duplicate == null || duplicate.getId() == null) {
                continue;
            }
            List<PlaylistTrack> tracks = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                    .eq("playlist_id", duplicate.getId())
                    .orderByAsc("sort_order"));
            for (PlaylistTrack track : tracks) {
                if (track == null || track.getContentId() == null) {
                    continue;
                }
                Integer exists = playlistTrackMapper.selectCount(new QueryWrapper<PlaylistTrack>()
                        .eq("playlist_id", primaryId)
                        .eq("content_id", track.getContentId()));
                if (exists != null && exists > 0) {
                    continue;
                }
                PlaylistTrack merged = new PlaylistTrack();
                merged.setPlaylistId(primaryId);
                merged.setContentId(track.getContentId());
                merged.setSortOrder(sort++);
                try {
                    playlistTrackMapper.insert(merged);
                } catch (org.springframework.dao.DuplicateKeyException ex) {
                    // 幂等处理
                }
            }
            duplicate.setIsDeleted(1);
            playlistMapper.updateById(duplicate);
        }
    }

    private void incrementCollect(Long contentId) {
        ContentStats stats = contentStatsMapper.selectById(contentId);
        if (stats == null) {
            stats = new ContentStats();
            stats.setContentId(contentId);
            stats.setContentType(6);
            stats.setCollectCount(1L);
            stats.setLastFlushTime(LocalDateTime.now());
            contentStatsMapper.insert(stats);
        } else {
            Long cur = stats.getCollectCount() == null ? 0L : stats.getCollectCount();
            stats.setCollectCount(cur + 1);
            stats.setLastFlushTime(LocalDateTime.now());
            contentStatsMapper.updateById(stats);
        }
    }


    @Override
    public PlaylistDetailDto getPlaylistDetail(Long playlistId, Long currentUserId) {
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || Objects.equals(playlist.getStatus(), PLAYLIST_STATUS_OFFLINE)) {
            throw new RuntimeException("Playlist not found");
        }
        List<PlaylistTrack> mappings = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                .eq("playlist_id", playlistId)
                .orderByAsc("sort_order"));
        List<Long> ids = mappings.stream().map(PlaylistTrack::getContentId).collect(Collectors.toList());
        List<TrackDto> tracks = buildTracksByContentIds(ids);
        int totalDuration = tracks.stream().filter(t -> t.getDurationSeconds() != null)
                .mapToInt(TrackDto::getDurationSeconds).sum();
        List<Long> libraryIds = currentUserId != null ? getLibraryTrackIds(currentUserId) : Collections.emptyList();
        List<Long> likedIds = currentUserId != null ? getLikedTrackIds(currentUserId) : Collections.emptyList();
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
                .libraryTrackIds(libraryIds)
                .likedTrackIds(likedIds)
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
                            .ne("status", 2))
                    .stream()
                    .map(this::toSourceDto)
                    .sorted(trackSourceComparator())
                    .collect(Collectors.toList());
        }
        return TrackDetailDto.builder()
                .contentId(track.getContentId())
                .title(track.getTitle())
                .coverUrl(track.getCoverUrl())
                .primaryArtistName(track.getPrimaryArtistName())
                .albumId(track.getAlbumId())
                .albumContentId(track.getAlbumContentId())
                .albumTitle(track.getAlbumTitle())
                .durationSeconds(track.getDurationSeconds())
                .playCount(track.getPlayCount())
                .sources(defaultList(sources))
                .build();
    }

    @Override
    public TrackLyricsDto getTrackLyrics(Long contentId) {
        if (contentId == null) {
            return TrackLyricsDto.builder()
                    .trackId(null)
                    .title(null)
                    .artistName(null)
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
        Content content = contentMapper.selectById(contentId);
        if (content == null || content.getIsDeleted() != null && content.getIsDeleted() == 1
                || !ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
            return TrackLyricsDto.builder()
                    .trackId(contentId)
                    .title(null)
                    .artistName(null)
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
        Music music = musicMapper.selectById(contentId);
        Path dir = Paths.get(audioStoreDir, String.valueOf(contentId));
        if (!Files.exists(dir)) {
            return TrackLyricsDto.builder()
                    .trackId(contentId)
                    .title(content.getTitle())
                    .artistName(music == null ? null : music.getArtist())
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
        Path lrcPath = null;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.lrc")) {
            for (Path p : stream) {
                lrcPath = p;
                break;
            }
        } catch (IOException ignored) {
        }
        if (lrcPath == null) {
            return TrackLyricsDto.builder()
                    .trackId(contentId)
                    .title(content.getTitle())
                    .artistName(music == null ? null : music.getArtist())
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
        try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(lrcPath), StandardCharsets.UTF_8)) {
            return LrcParser.parse(contentId, content.getTitle(), music == null ? null : music.getArtist(), reader);
        } catch (IOException e) {
            return TrackLyricsDto.builder()
                    .trackId(contentId)
                    .title(content.getTitle())
                    .artistName(music == null ? null : music.getArtist())
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
    }

    @Override
    public AlbumDetailDto getAlbumDetail(Long contentId, Long currentUserId) {
        Content content = contentMapper.selectById(contentId);
        Album album = albumMapper.selectOne(new QueryWrapper<Album>()
                .eq("content_id", contentId)
                .eq("is_deleted", 0));
        if ((content == null || !ContentType.isAnyOf(content.getContentType(), ContentType.ALBUM))
                && (album == null || Objects.equals(album.getIsDeleted(), 1))) {
            Album albumById = albumMapper.selectById(contentId);
            if (albumById != null && !Objects.equals(albumById.getIsDeleted(), 1)) {
                album = albumById;
                content = contentMapper.selectById(albumById.getContentId());
            } else if (content != null && ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
                Music music = musicMapper.selectById(content.getId());
                if (music != null && music.getAlbumId() != null) {
                    Album linkedAlbum = albumMapper.selectById(music.getAlbumId());
                    if (linkedAlbum != null && !Objects.equals(linkedAlbum.getIsDeleted(), 1)) {
                        album = linkedAlbum;
                        content = contentMapper.selectById(linkedAlbum.getContentId());
                    }
                }
            }
        }

        // 兼容历史数据：
        // - content 记录存在且类型为 ALBUM，但 album 表中没有对应 content_id 的记录
        // 此时不再直接抛出 404，而是用 content 信息构造一个“虚拟专辑”对象，保证详情页可以正常打开。
        if (content == null || !ContentType.isAnyOf(content.getContentType(), ContentType.ALBUM)) {
            throw new NoSuchElementException("专辑不存在");
        }
        if (album == null || Objects.equals(album.getIsDeleted(), 1)) {
            album = new Album();
            album.setId(content.getId());
            album.setContentId(content.getId());
            album.setTitle(content.getTitle());
            album.setCoverUrl(content.getCoverUrl());
            // 其他字段保持默认值，主要用于保证后续查询和 DTO 构造不抛异常
        }
        List<Music> albumTracks = musicMapper.selectList(new QueryWrapper<Music>()
                .eq("album_id", album.getId())
                .eq("is_deleted", 0)
                .orderByAsc("album_sort_order", "id"));
        List<Long> ids = albumTracks.stream().map(Music::getId).collect(Collectors.toList());
        List<TrackDto> tracks = buildTracksByContentIds(ids);
        int totalDuration = tracks.stream().filter(t -> t.getDurationSeconds() != null)
                .mapToInt(TrackDto::getDurationSeconds).sum();
        List<Long> libraryIds = currentUserId != null ? getLibraryTrackIds(currentUserId) : Collections.emptyList();
        List<Long> likedIds = currentUserId != null ? getLikedTrackIds(currentUserId) : Collections.emptyList();
        return AlbumDetailDto.builder()
                .id(content.getId())
                .contentId(content.getId())
                .albumId(album.getId())
                .title(content.getTitle())
                .coverUrl(content.getCoverUrl())
                .status(content.getStatus())
                .artistName(album.getArtistName())
                .primaryArtistId(album.getPrimaryArtistId())
                .description(album.getDescription())
                .releaseDate(album.getReleaseDate() == null ? null : album.getReleaseDate().toString())
                .trackCount(tracks.size())
                .totalDurationSeconds(totalDuration)
                .tracks(defaultList(tracks))
                .libraryTrackIds(libraryIds)
                .likedTrackIds(likedIds)
                .build();
    }

    @Override
    public ArtistDetailDto getArtistDetail(Long artistId, Long currentUserId) {
        ArtistDto artist = personMapper.getById(artistId);
        if (artist == null) {
            throw new RuntimeException("Artist not found");
        }
        String artistName = artist.getName();
        List<AlbumCardDto> albumsByPrimary = defaultList(albumMapper.selectAlbumsByArtist(artistId));
        List<AlbumCardDto> albumsByRelation = defaultList(albumMapper.selectAlbumsByArtistIdInMusicArtist(artistId));
        List<AlbumCardDto> albums = mergeAlbumsWithoutDuplicate(albumsByPrimary, albumsByRelation);
        if (CollectionUtils.isEmpty(albums) && hasArtistName(artistName)) {
            albums = defaultList(albumMapper.selectAlbumsByArtistName(artistName));
        }
        List<TrackDto> rawTracks = buildArtistTracks(artistId, artistName, 10);
        List<Long> contentIds = rawTracks.stream().map(TrackDto::getContentId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<TrackDto> tracks = buildTracksByContentIds(contentIds);
        tracks.sort((a, b) -> Long.compare(
                b.getPlayCount() == null ? 0L : b.getPlayCount(),
                a.getPlayCount() == null ? 0L : a.getPlayCount()));
        if (tracks.size() > 10) {
            tracks = tracks.subList(0, 10);
        }
        return ArtistDetailDto.builder()
                .artist(artist)
                .hotTracks(tracks)
                .albums(defaultList(albums))
                .build();
    }

    private List<AlbumCardDto> mergeAlbumsWithoutDuplicate(List<AlbumCardDto> a, List<AlbumCardDto> b) {
        if (CollectionUtils.isEmpty(a)) return b != null ? b : Collections.emptyList();
        if (CollectionUtils.isEmpty(b)) return a;
        java.util.Map<Long, AlbumCardDto> byId = new java.util.LinkedHashMap<>();
        for (AlbumCardDto dto : a) {
            if (dto.getId() != null) byId.put(dto.getId(), dto);
        }
        for (AlbumCardDto dto : b) {
            if (dto.getId() != null && !byId.containsKey(dto.getId())) byId.put(dto.getId(), dto);
        }
        return new ArrayList<>(byId.values());
    }

    @Override
    public List<AlbumCardDto> getArtistAlbums(Long artistId, Long currentUserId) {
        if (artistId == null) {
            return Collections.emptyList();
        }
        List<AlbumCardDto> albumsByPrimary = defaultList(albumMapper.selectAlbumsByArtist(artistId));
        List<AlbumCardDto> albumsByRelation = defaultList(albumMapper.selectAlbumsByArtistIdInMusicArtist(artistId));
        List<AlbumCardDto> albums = mergeAlbumsWithoutDuplicate(albumsByPrimary, albumsByRelation);
        if (!CollectionUtils.isEmpty(albums)) {
            return albums;
        }
        ArtistDto artist = personMapper.getById(artistId);
        if (artist == null || !hasArtistName(artist.getName())) {
            return Collections.emptyList();
        }
        return defaultList(albumMapper.selectAlbumsByArtistName(artist.getName()));
    }

    @Override
    public List<TrackDto> getArtistTracks(Long artistId, Long currentUserId) {
        if (artistId == null) {
            return Collections.emptyList();
        }
        ArtistDto artist = personMapper.getById(artistId);
        String artistName = artist == null ? null : artist.getName();
        return defaultList(buildArtistTracks(artistId, artistName, null));
    }

    private List<TrackDto> buildArtistTracks(Long artistId, String artistName, Integer limit) {
        if (artistId == null && !hasArtistName(artistName)) {
            return Collections.emptyList();
        }
        Integer queryLimit = limit == null ? null : Math.max(limit, 20);
        List<TrackDto> tracks = new ArrayList<>();
        if (artistId != null) {
            tracks.addAll(defaultList(musicMapper.selectTracksByPrimaryArtistId(artistId, queryLimit)));
        }
        List<Long> relatedMusicIds = artistId == null ? Collections.emptyList()
                : musicArtistMapper.getMusicIdsByArtistId(artistId);
        if (!CollectionUtils.isEmpty(relatedMusicIds)) {
            tracks.addAll(defaultList(musicMapper.selectTracksByIds(relatedMusicIds)));
        }
        if (tracks.isEmpty() && hasArtistName(artistName)) {
            tracks.addAll(defaultList(musicMapper.selectTracksByArtistName(artistName, queryLimit)));
        }
        if (tracks.isEmpty()) {
            return Collections.emptyList();
        }
        List<TrackDto> deduped = new ArrayList<>(tracks.stream()
                .filter(item -> item.getContentId() != null)
                .collect(Collectors.toMap(TrackDto::getContentId, item -> item, (a, b) -> a))
                .values());
        deduped.sort((a, b) -> Long.compare(
                b.getPlayCount() == null ? 0L : b.getPlayCount(),
                a.getPlayCount() == null ? 0L : a.getPlayCount()));
        if (limit != null && deduped.size() > limit) {
            return deduped.subList(0, limit);
        }
        return deduped;
    }

    private boolean hasArtistName(String artistName) {
        return artistName != null && !artistName.trim().isEmpty();
    }

    @Override
    public MusicSearchResultDto search(MusicSearchQuery query, Long currentUserId) {
        String keyword = query == null ? null : query.getKeyword();
        String normalizedKeyword = normalizeMixedKeyword(keyword);
        int pageNo = query == null || query.getPageNo() == null || query.getPageNo() <= 0 ? 1 : query.getPageNo();
        int pageSize = query == null || query.getPageSize() == null || query.getPageSize() <= 0 ? 20 : query.getPageSize();
        int offset = (pageNo - 1) * pageSize;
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
                            .orderByDesc("update_time")
                            .last("limit " + offset + "," + pageSize))
                    .stream().map(Content::getId).collect(Collectors.toList());
            tracks = buildTracksByContentIds(ids);
            playlists = playlistMapper.selectPlaylistsByKeyword(keyword);
            albums = albumMapper.selectAlbumsByKeyword(keyword);
            artists = personMapper.search(keyword, 20);

            if (isSearchEmpty(tracks, playlists, albums, artists)
                    && org.springframework.util.StringUtils.hasText(normalizedKeyword)
                    && !normalizedKeyword.equals(keyword)) {
                List<Long> fallbackIds = contentMapper.selectList(new QueryWrapper<Content>()
                                .eq("content_type", 6)
                                .eq("is_deleted", 0)
                                .ne("status", STATUS_OFFLINE)
                                .like("title", normalizedKeyword)
                                .orderByDesc("update_time")
                                .last("limit " + offset + "," + pageSize))
                        .stream().map(Content::getId).collect(Collectors.toList());
                tracks = buildTracksByContentIds(fallbackIds);
                playlists = playlistMapper.selectPlaylistsByKeyword(normalizedKeyword);
                albums = albumMapper.selectAlbumsByKeyword(normalizedKeyword);
                artists = personMapper.search(normalizedKeyword, 20);
            }
        }
        return MusicSearchResultDto.builder()
                .tracks(defaultList(tracks))
                .playlists(defaultList(playlists))
                .albums(defaultList(albums))
                .artists(defaultList(artists))
                .build();
    }

    private boolean isSearchEmpty(List<TrackDto> tracks,
                                  List<PlaylistCardDto> playlists,
                                  List<AlbumCardDto> albums,
                                  List<ArtistDto> artists) {
        return CollectionUtils.isEmpty(tracks)
                && CollectionUtils.isEmpty(playlists)
                && CollectionUtils.isEmpty(albums)
                && CollectionUtils.isEmpty(artists);
    }

    private String normalizeMixedKeyword(String keyword) {
        if (!org.springframework.util.StringUtils.hasText(keyword)) {
            return keyword;
        }
        String source = keyword.trim();
        boolean hasHan = source.codePoints().anyMatch(cp -> cp >= 0x4E00 && cp <= 0x9FFF);
        boolean hasLatin = source.codePoints().anyMatch(cp -> (cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z'));
        if (!hasHan || !hasLatin) {
            return source;
        }
        String trimmed = source.replaceAll("[A-Za-z]+$", "").trim();
        return org.springframework.util.StringUtils.hasText(trimmed) ? trimmed : source;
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
    public PageResult<AlbumCardDto> pageAllAlbums(int pageNo, int pageSize) {
        int safePageNo = pageNo <= 0 ? 1 : pageNo;
        int safePageSize = pageSize <= 0 ? 24 : pageSize;
        int offset = (safePageNo - 1) * safePageSize;
        List<AlbumCardDto> albums = defaultList(albumMapper.selectAllPublishedAlbums(offset, safePageSize));
        long total = albumMapper.countAllPublishedAlbums();
        return new PageResult<AlbumCardDto>()
                .setPage(safePageNo)
                .setPageSize(safePageSize)
                .setTotal(total)
                .setItems(albums);
    }

    @Override
    public PageResult<ArtistDto> pageAllArtists(int pageNo, int pageSize) {
        int safePageNo = pageNo <= 0 ? 1 : pageNo;
        int safePageSize = pageSize <= 0 ? 24 : pageSize;
        Page<Person> page = personMapper.selectPage(
                new Page<>(safePageNo, safePageSize),
                Wrappers.<Person>lambdaQuery()
                        .eq(Person::getIsDeleted, 0)
                        .orderByDesc(Person::getId));
        List<ArtistDto> items = page.getRecords().stream()
                .map(p -> ArtistDto.builder()
                        .id(p.getId())
                        .name(p.getName())
                        .avatarUrl(p.getAvatar())
                        .description(p.getDescription())
                        .build())
                .collect(Collectors.toList());
        return new PageResult<ArtistDto>()
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setTotal(page.getTotal())
                .setItems(items);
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
                .last("limit 5"));
        List<Long> ids = actions.stream()
                .map(UserAction::getContentId)
                .filter(Objects::nonNull)
                .distinct()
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
        String albumTitle = music == null ? null : music.getAlbum();
        Long albumId = null;
        Long albumContentId = null;
        Album album = null;
        if (music != null && music.getAlbumId() != null) {
            album = albumMapper.selectById(music.getAlbumId());
        }
        if (album == null && albumTitle != null && !albumTitle.trim().isEmpty()) {
            album = albumMapper.selectOne(new QueryWrapper<Album>()
                    .eq("title", albumTitle)
                    .eq("is_deleted", 0)
                    .last("limit 1"));
        }
        if (album != null) {
            albumId = album.getId();
            albumContentId = album.getContentId();
        }
        Integer sourceCount = musicSourceMapper.selectCount(new QueryWrapper<MusicSource>()
                .eq("content_id", contentId)
                .ne("status", 2));
        boolean hasSource = sourceCount != null && sourceCount > 0;
        List<ArtistDto> artists = null;
        if (music != null) {
            List<Long> artistIds = musicArtistMapper.getArtistIdsByMusicId(contentId);
            if (artistIds != null && !artistIds.isEmpty()) {
                artists = new ArrayList<>(artistIds.size());
                for (Long aid : artistIds) {
                    Person p = personMapper.selectById(aid);
                    artists.add(ArtistDto.builder()
                            .id(aid)
                            .name(p != null ? p.getName() : null)
                            .build());
                }
            }
            // 当无关联艺人且艺人名字符串含 " / " 时，按 " / " 拆成多人，便于前端每人单独链接
            if ((artists == null || artists.isEmpty()) && music.getArtist() != null && music.getArtist().contains(" / ")) {
                String[] parts = music.getArtist().split(" / ");
                artists = new ArrayList<>(parts.length);
                for (String part : parts) {
                    String name = part == null ? null : part.trim();
                    if (name == null || name.isEmpty()) continue;
                    Person p = personMapper.selectOne(new QueryWrapper<Person>().eq("name", name).last("limit 1"));
                    artists.add(ArtistDto.builder()
                            .id(p != null ? p.getId() : null)
                            .name(name)
                            .build());
                }
            }
        }
        return TrackDto.builder()
                .contentId(content.getId())
                .title(content.getTitle())
                .coverUrl(content.getCoverUrl())
                .albumId(albumId)
                .albumTitle(albumTitle)
                .albumContentId(albumContentId)
                .primaryArtistName(music == null ? null : music.getArtist())
                .primaryArtistId(music == null ? null : music.getPrimaryArtistId())
                .artists(artists)
                .durationSeconds(music == null ? null : music.getDurationSeconds())
                .playCount(stats == null ? null : stats.getViewCount())
                .hasSource(hasSource)
                .build();
    }

    private PlaylistCardDto toPlaylistCard(Playlist playlist) {
        PlaylistCardDto dto = new PlaylistCardDto();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setDescription(playlist.getDescription());
        dto.setType(playlist.getType());
        dto.setTrackCount(null);
        dto.setViewCount(playlist.getPlayCount());
        dto.setTagText(playlist.getTagText());
        dto.setIsPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1);
        dto.setOwnerName(playlist.getOwnerName());
        dto.setShortName(playlist.getShortName());
        return dto;
    }

    private List<PlaylistCardDto> mapPlaylistCardsByOrder(List<Long> orderedIds, List<Playlist> playlists) {
        if (CollectionUtils.isEmpty(orderedIds) || CollectionUtils.isEmpty(playlists)) {
            return Collections.emptyList();
        }
        return orderedIds.stream()
                .map(id -> playlists.stream()
                        .filter(p -> Objects.equals(p.getId(), id))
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
        Integer isPrimary = (source.getStatus() != null && source.getStatus() == 1) ? 1 : 0;
        return MusicSourceDto.builder()
                .id(source.getId())
                .format(source.getFormat())
                .bitrateKbps(source.getBitrateKbps())
                .url(normalizeMusicSourceUrl(source.getUrl()))
                .sizeBytes(source.getSizeBytes())
                .durationSeconds(source.getDurationSeconds())
                .qualityLevel(qualityLevel)
                .isPrimary(isPrimary)
                .build();
    }

    private String normalizeMusicSourceUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return rawUrl;
        }
        String normalized = rawUrl.replace("/music/", "/musics/");
        if ("/music".equals(normalized)) {
            return "/musics";
        }
        return normalized;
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

    private Comparator<MusicSourceDto> trackSourceComparator() {
        return Comparator
                .comparingInt((MusicSourceDto source) -> safeInt(source.getIsPrimary())).reversed()
                .thenComparingInt((MusicSourceDto source) -> qualityPriority(source)).reversed()
                .thenComparingInt((MusicSourceDto source) -> safeInt(source.getBitrateKbps())).reversed()
                .thenComparing(source -> source.getId() == null ? Long.MAX_VALUE : source.getId());
    }

    private int qualityPriority(MusicSourceDto source) {
        if (source == null) {
            return 0;
        }
        if ("FLAC".equalsIgnoreCase(source.getFormat())) {
            return 5;
        }
        Integer qualityLevel = source.getQualityLevel();
        if (qualityLevel != null) {
            if (qualityLevel.equals(AudioQualityLevel.HIGH.getCode())) {
                return 4;
            }
            if (qualityLevel.equals(AudioQualityLevel.LOSSLESS.getCode())) {
                return 3;
            }
            if (qualityLevel.equals(AudioQualityLevel.HIRES.getCode())) {
                return 2;
            }
            if (qualityLevel.equals(AudioQualityLevel.STANDARD.getCode())) {
                return 1;
            }
        }
        return 0;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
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

    private static final int DISCOVER_ALBUM_LIMIT = 12;
    private static final int DISCOVER_TRACK_LIMIT = 12;
    private static final int DAILY_TRACK_LIMIT = 10;
    private static final int SIMILAR_MIX_TRACK_LIMIT = 25;
    private static final int NEW_RELEASES_ALBUM_LIMIT = 4;

    @Override
    public MusicDiscoverDto getDiscover() {
        List<AlbumCardDto> featuredAlbums = new ArrayList<>();
        List<Album> featuredList = albumMapper.selectList(new QueryWrapper<Album>()
                .eq("is_featured", 1)
                .eq("is_deleted", 0)
                .eq("status", 1)
                .orderByDesc("featured_at")
                .orderByDesc("release_date")
                .orderByDesc("create_time")
                .last("limit 2"));
        for (Album fa : featuredList) {
            if (fa == null) {
                continue;
            }
            AlbumCardDto card = AlbumCardDto.builder()
                    .id(fa.getContentId())
                    .title(fa.getTitle())
                    .coverUrl(fa.getCoverUrl())
                    .artistName(fa.getArtistName())
                    .trackCount(fa.getTotalTracks())
                    .totalDurationSeconds(fa.getTotalDuration())
                    .region(fa.getRegion())
                    .releaseDate(fa.getReleaseDate() != null ? fa.getReleaseDate().toString() : null)
                    .build();
            featuredAlbums.add(card);
        }

        List<AlbumCardDto> newAlbums = defaultList(albumMapper.selectNewAlbums(DISCOVER_ALBUM_LIMIT));
        List<TrackDto> newTracks = buildTracksByContentIds(fetchContentIdsOrdered("create_time desc", DISCOVER_TRACK_LIMIT));

        return MusicDiscoverDto.builder()
                .featuredPlaylist(null)
                .featuredAlbum(featuredAlbums.isEmpty() ? null : featuredAlbums.get(0))
                .featuredAlbums(featuredAlbums)
                .newAlbums(newAlbums)
                .newTracks(defaultList(newTracks))
                .build();
    }

    @Override
    public List<TrackDto> getTracksByIds(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyList();
        }
        return buildTracksByContentIds(contentIds);
    }

    @Override
    public List<PersonalizedCardDto> getPersonalizedRecommend(Long currentUserId) {
        List<PersonalizedCardDto> cards = new ArrayList<>(4);
        LocalDateTime now = LocalDateTime.now();

        // 1. 每日推荐
        cards.add(buildDailyCard(currentUserId, now));

        // 2. 心仪艺人作品集
        cards.add(buildArtistCollectionCard(currentUserId, now));

        // 3. 与你常听相似的音源
        cards.add(buildSimilarMixCard(currentUserId, now));

        // 4. 新专辑/新单曲
        cards.add(buildNewReleasesCard(now));

        return cards;
    }

    private PersonalizedCardDto buildDailyCard(Long userId, LocalDateTime updatedAt) {
        List<Long> trackIds = null;
        String coverUrl = null;
        if (userId != null) {
            List<ArtistDto> topArtists = personMapper.selectTopArtistsByPlayCount(userId, 5);
            if (!CollectionUtils.isEmpty(topArtists)) {
                List<Long> fromArtists = new ArrayList<>();
                for (ArtistDto a : topArtists) {
                    if (a.getId() == null) continue;
                    List<TrackDto> artistTracks = buildArtistTracks(a.getId(), a.getName(), 4);
                    for (TrackDto t : artistTracks) {
                        if (t.getContentId() != null) fromArtists.add(t.getContentId());
                    }
                }
                List<Long> newIds = fetchContentIdsOrdered("create_time desc", 20);
                fromArtists = fromArtists.stream().distinct().collect(Collectors.toList());
                trackIds = new ArrayList<>(fromArtists);
                for (Long id : newIds) {
                    if (!trackIds.contains(id) && trackIds.size() < DAILY_TRACK_LIMIT) trackIds.add(id);
                }
                if (trackIds.size() > DAILY_TRACK_LIMIT) trackIds = trackIds.subList(0, DAILY_TRACK_LIMIT);
                if (!trackIds.isEmpty() && contentMapper.selectById(trackIds.get(0)) != null) {
                    coverUrl = contentMapper.selectById(trackIds.get(0)).getCoverUrl();
                }
            } else {
                trackIds = fetchContentIdsOrdered("create_time desc", DAILY_TRACK_LIMIT);
                if (!trackIds.isEmpty() && contentMapper.selectById(trackIds.get(0)) != null) {
                    coverUrl = contentMapper.selectById(trackIds.get(0)).getCoverUrl();
                }
            }
        }
        if (trackIds == null || trackIds.isEmpty()) {
            trackIds = contentStatsMapper.selectList(new QueryWrapper<ContentStats>()
                            .eq("content_type", 6)
                            .orderByDesc("view_count")
                            .last("limit " + DAILY_TRACK_LIMIT))
                    .stream().map(ContentStats::getContentId).collect(Collectors.toList());
            if (!trackIds.isEmpty() && contentMapper.selectById(trackIds.get(0)) != null) {
                coverUrl = contentMapper.selectById(trackIds.get(0)).getCoverUrl();
            }
        }
        return PersonalizedCardDto.builder()
                .id("daily_mix")
                .type("daily")
                .title("每日推荐")
                .subtitle("为你选出的 10 首新歌")
                .description("基于最近常听艺人与风格，每天更新")
                .coverUrl(coverUrl)
                .targetType("mix")
                .trackIds(trackIds != null ? trackIds.stream().map(String::valueOf).collect(Collectors.toList()) : Collections.emptyList())
                .badge("每日更新")
                .updatedAt(updatedAt)
                .build();
    }

    private PersonalizedCardDto buildArtistCollectionCard(Long userId, LocalDateTime updatedAt) {
        List<ArtistDto> artists = userId != null
                ? personMapper.selectTopArtistsByPlayCount(userId, 1)
                : personMapper.selectTopArtistsGlobal(1);
        if (CollectionUtils.isEmpty(artists)) {
            artists = personMapper.selectTopArtistsGlobal(1);
        }
        ArtistDto artist = artists.isEmpty() ? null : artists.get(0);
        if (artist == null || artist.getId() == null) {
            return PersonalizedCardDto.builder()
                    .id("artist_collection")
                    .type("artist_collection")
                    .title("心仪艺人作品集")
                    .subtitle("根据你的常听艺人")
                    .description("暂无数据，多听听歌再来看")
                    .coverUrl(null)
                    .targetType("artist")
                    .badge("为你推荐")
                    .updatedAt(updatedAt)
                    .build();
        }
        return PersonalizedCardDto.builder()
                .id("artist_collection")
                .type("artist_collection")
                .title(artist.getName() + " 精选集")
                .subtitle("根据你的常听艺人")
                .description("收录代表作与最新单曲")
                .coverUrl(artist.getAvatarUrl())
                .targetType("artist")
                .targetId(artist.getId())
                .badge("为你推荐")
                .updatedAt(updatedAt)
                .build();
    }

    private PersonalizedCardDto buildSimilarMixCard(Long userId, LocalDateTime updatedAt) {
        List<Long> trackIds = new ArrayList<>();
        String subtitle = "与你常听相似的音源";
        String coverUrl = null;
        if (userId != null) {
            List<ArtistDto> topArtists = personMapper.selectTopArtistsByPlayCount(userId, 3);
            if (!CollectionUtils.isEmpty(topArtists)) {
                Map<Long, TrackDto> dedup = new LinkedHashMap<>();
                for (ArtistDto a : topArtists) {
                    if (a.getId() == null) continue;
                    List<TrackDto> list = buildArtistTracks(a.getId(), a.getName(), 10);
                    for (TrackDto t : list) {
                        if (t.getContentId() != null) dedup.put(t.getContentId(), t);
                    }
                }
                trackIds = new ArrayList<>(dedup.keySet());
                if (trackIds.size() > SIMILAR_MIX_TRACK_LIMIT) {
                    trackIds = trackIds.subList(0, SIMILAR_MIX_TRACK_LIMIT);
                }
                if (!topArtists.isEmpty() && topArtists.get(0).getName() != null) {
                    subtitle = "因为你常听 " + topArtists.get(0).getName() + " 等";
                }
                if (!trackIds.isEmpty()) {
                    Content c = contentMapper.selectById(trackIds.get(0));
                    if (c != null) coverUrl = c.getCoverUrl();
                }
            }
        }
        if (trackIds.isEmpty()) {
            List<Playlist> publicList = playlistMapper.selectList(new QueryWrapper<Playlist>()
                    .eq("type", 0)
                    .eq("is_public", 1)
                    .last("limit 1"));
            if (!CollectionUtils.isEmpty(publicList)) {
                Playlist pl = publicList.get(0);
                List<PlaylistTrack> pts = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                        .eq("playlist_id", pl.getId())
                        .orderByAsc("sort_order")
                        .last("limit " + SIMILAR_MIX_TRACK_LIMIT));
                trackIds = pts.stream().map(PlaylistTrack::getContentId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
                return PersonalizedCardDto.builder()
                        .id("similar_mix")
                        .type("similar_mix")
                        .title("与你常听相似的音源")
                        .subtitle("ACGN 人气歌单")
                        .description("试试这些风格相近的创作者")
                        .coverUrl(pl.getCoverUrl())
                        .targetType("playlist")
                        .targetId(pl.getId())
                        .badge("发现")
                        .updatedAt(updatedAt)
                        .build();
            }
        }
        return PersonalizedCardDto.builder()
                .id("similar_mix")
                .type("similar_mix")
                .title("与你常听相似的音源")
                .subtitle(subtitle)
                .description("试试这些风格相近的创作者")
                .coverUrl(coverUrl)
                .targetType("mix")
                .trackIds(trackIds.stream().map(String::valueOf).collect(Collectors.toList()))
                .badge("发现")
                .updatedAt(updatedAt)
                .build();
    }

    private PersonalizedCardDto buildNewReleasesCard(LocalDateTime updatedAt) {
        List<AlbumCardDto> albums = defaultList(albumMapper.selectNewAlbums(NEW_RELEASES_ALBUM_LIMIT));
        Long firstId = null;
        String coverUrl = null;
        List<Long> targetIds = new ArrayList<>();
        for (AlbumCardDto a : albums) {
            if (a.getId() != null) targetIds.add(a.getId());
            if (firstId == null && a.getId() != null) {
                firstId = a.getId();
                coverUrl = a.getCoverUrl();
            }
        }
        return PersonalizedCardDto.builder()
                .id("new_releases")
                .type("new_releases")
                .title("新鲜上架")
                .subtitle("为你挑选最近发布的专辑与单曲")
                .description("根据常听风格与全站热度推荐")
                .coverUrl(coverUrl)
                .targetType("album")
                .targetId(firstId)
                .targetIds(targetIds.isEmpty() ? null : targetIds)
                .badge("新碟")
                .updatedAt(updatedAt)
                .build();
    }
}
