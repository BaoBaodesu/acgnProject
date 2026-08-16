package com.acgn.service.music.impl;

import com.acgn.common.ContentType;
import com.acgn.dto.music.*;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Music;
import com.acgn.entity.MusicArtist;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Playlist;
import com.acgn.entity.PlaylistTrack;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
import com.acgn.entity.Person;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicArtistMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PersonMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.mapper.TagMapper;
import com.acgn.service.music.MusicAdminService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.storage.audio.AudioTranscodeService;
import com.acgn.config.StorageProperties;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import com.acgn.service.tag.ContentTagService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.DirectoryStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MusicAdminServiceImpl implements MusicAdminService {

    private static final Set<String> ALLOWED_IMAGE_EXT = new HashSet<>(Arrays.asList("jpg", "jpeg", "png", "webp"));
    private static final int STATUS_OFFLINE = 2;

    private final ContentMapper contentMapper;
    private final MusicMapper musicMapper;
    private final MusicArtistMapper musicArtistMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final PersonMapper personMapper;
    private final AudioTranscodeService audioTranscodeService;
    private final StorageProperties storageProperties;
    private final LocalStorageService localStorageService;
    private final ContentTagService contentTagService;
    private final ContentTagMapper contentTagMapper;
    private final TagMapper tagMapper;
    private final StorageService storageService;

    @Value("${file.upload.audio-path:./FileData/music}")
    private String audioStoreDir;

    @Override
    public Page<TrackAdminDto> pageTracks(TrackAdminQuery query) {
        int pageNo = query.getPageNo() == null ? 1 : query.getPageNo();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        Page<Content> page = new Page<>(pageNo, pageSize);

        QueryWrapper<Content> wrapper = new QueryWrapper<>();
        wrapper.eq("content_type", ContentType.MUSIC.getCode());
        wrapper.eq("is_deleted", 0);
        wrapper.orderByDesc("create_time").orderByDesc("id");
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        if (query.getAlbumId() != null) {
            Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", query.getAlbumId()).eq("is_deleted", 0));
            if (album == null) {
                album = albumMapper.selectById(query.getAlbumId());
            }
            if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
                return new Page<>(pageNo, pageSize, 0);
            }
            List<Long> albumTrackIds = musicMapper.selectList(new QueryWrapper<Music>()
                             .eq("album_id", album.getId())
                            .eq("is_deleted", 0))
                    .stream()
                    .map(Music::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (albumTrackIds.isEmpty()) {
                return new Page<>(pageNo, pageSize, 0);
            }
            wrapper.in("id", albumTrackIds);
        }

        String keyword = query.getKeyword();
        if (StringUtils.hasText(keyword)) {
            List<Long> matchedMusicIds = musicMapper.selectList(new QueryWrapper<Music>()
                            .like("artist", keyword)
                            .or()
                            .like("album", keyword))
                    .stream()
                    .map(Music::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (matchedMusicIds.isEmpty()) {
                wrapper.like("title", keyword);
            } else {
                wrapper.and(w -> w.like("title", keyword).or().in("id", matchedMusicIds));
            }
        }

        Page<Content> result = contentMapper.selectPage(page, wrapper);
        List<Long> contentIds = result.getRecords().stream()
                .map(Content::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Music> musicMap = contentIds.isEmpty()
                ? Collections.emptyMap()
                : musicMapper.selectBatchIds(contentIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Music::getId, Function.identity(), (a, b) -> a));
        Map<String, Album> albumMap = loadAlbumMapByTitle(musicMap.values().stream()
                .map(Music::getAlbum)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList()));
        Map<Long, List<Long>> tagIdsMap = loadTagIdsMap(contentIds);
        Map<Long, List<String>> tagNamesMap = loadTagNamesMap(tagIdsMap);

        Page<TrackAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream()
                .map(content -> toTrackAdmin(content, musicMap.get(content.getId()), albumMap,
                        tagIdsMap.getOrDefault(content.getId(), Collections.emptyList()),
                        tagNamesMap.getOrDefault(content.getId(), Collections.emptyList())))
                .collect(Collectors.toList()));
        return dtoPage;
    }

    @Override
    public Long createTrack(TrackAdminSaveRequest request) {
        if (request == null || !org.springframework.util.StringUtils.hasText(request.getTitle())) {
            throw new IllegalArgumentException("歌曲标题不能为空");
        }
        Album album = resolveAlbum(request);
        String albumName = resolveAlbumName(request, album);
        Long primaryArtistId = resolvePrimaryArtistId(request, album);
        List<Long> artistIds = resolveArtistIds(request, primaryArtistId);
        String artistName = resolveArtistName(request, album, artistIds);
        Integer status = request.getStatus() == null ? 0 : request.getStatus();
        Content content = new Content();
        content.setContentType(ContentType.MUSIC.getCode());
        content.setTitle(request.getTitle());
        content.setCoverUrl(request.getCoverUrl());
        content.setStatus(status);
        contentMapper.insert(content);

        Music music = new Music();
        music.setId(content.getId());
        music.setAlbum(albumName);
        music.setAlbumId(album == null ? null : album.getId());
        music.setAlbumSortOrder(resolveNextAlbumSortOrder(album == null ? null : album.getId()));
        music.setArtist(artistName);
        music.setPrimaryArtistId(primaryArtistId);
        music.setDurationSeconds(request.getDurationSeconds());
        music.setStatus(status);
        musicMapper.insert(music);

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(ContentType.MUSIC.getCode());
        stats.setViewCount(0L);
        contentStatsMapper.insert(stats);

        bindTrackTags(content.getId(), request.getTagIdsAsLong());
        if (artistIds != null) {
            setTrackArtists(content.getId(), artistIds);
        }
        return content.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTrack(Long id, TrackAdminSaveRequest request) {
        Content content = contentMapper.selectById(id);
        if (content == null || (content.getIsDeleted() != null && content.getIsDeleted() == 1)) {
            throw new IllegalArgumentException("歌曲不存在或已删除");
        }
        if (!ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
            throw new IllegalArgumentException("内容类型不匹配");
        }
        if (StringUtils.hasText(request.getTitle())) {
            content.setTitle(request.getTitle());
        }
        if (request.getCoverUrl() != null) {
            content.setCoverUrl(request.getCoverUrl());
        }
        if (request.getStatus() != null) {
            content.setStatus(request.getStatus());
        }
        contentMapper.updateById(content);

        Music music = musicMapper.selectById(id);
        if (music == null || (music.getIsDeleted() != null && music.getIsDeleted() == 1)) {
            throw new IllegalArgumentException("歌曲扩展信息不存在或已删除");
        }
        Album album = null;
        if (request.getAlbumId() != null || StringUtils.hasText(request.getAlbumName())) {
            album = resolveAlbum(request);
            music.setAlbum(resolveAlbumName(request, album));
            music.setAlbumId(album == null ? null : album.getId());
            music.setAlbumSortOrder(resolveNextAlbumSortOrder(album == null ? null : album.getId(), id));
        }
        boolean shouldUpdateArtist = StringUtils.hasText(request.getArtistName())
                || request.getArtistIds() != null;
        if (!shouldUpdateArtist && (request.getAlbumId() != null || StringUtils.hasText(request.getAlbumName()))) {
            shouldUpdateArtist = true;
        }
        if (shouldUpdateArtist) {
            boolean shouldUpdatePrimary = request.getArtistIds() != null || album != null;
            Long primaryArtistId = shouldUpdatePrimary ? resolvePrimaryArtistId(request, album) : music.getPrimaryArtistId();
            List<Long> artistIds = resolveArtistIds(request, primaryArtistId);
            music.setArtist(resolveArtistName(request, album, artistIds));
            if (shouldUpdatePrimary) {
                music.setPrimaryArtistId(primaryArtistId);
            }
        }
        if (request.getDurationSeconds() != null) {
            music.setDurationSeconds(request.getDurationSeconds());
        }
        if (request.getStatus() != null) {
            music.setStatus(request.getStatus());
        }
        musicMapper.updateById(music);

        if (request.getTagIds() != null) {
            bindTrackTags(id, request.getTagIdsAsLong());
        }
        if (request.getArtistIds() != null) {
            setTrackArtists(id, request.getArtistIdsAsLong());
        }
        if (request.getStatus() != null) {
            syncTrackSourceStatus(id, request.getStatus());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setTrackArtists(Long trackId, List<Long> artistIds) {
        if (trackId == null) {
            return;
        }
        musicArtistMapper.deleteByMusicId(trackId);
        List<Long> resolvedIds = artistIds == null ? Collections.emptyList()
                : artistIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(resolvedIds)) {
            Music music = musicMapper.selectById(trackId);
            if (music != null) {
                music.setPrimaryArtistId(null);
                music.setArtist(null);
                musicMapper.updateById(music);
            }
            return;
        }
        List<MusicArtist> relations = new ArrayList<>();
        int index = 0;
        for (Long artistId : resolvedIds) {
            if (artistId == null) {
                continue;
            }
            MusicArtist relation = new MusicArtist();
            relation.setMusicId(trackId);
            relation.setArtistId(artistId);
            relation.setRole(index == 0 ? "primary" : "featured");
            relation.setSortOrder(index);
            relations.add(relation);
            index++;
        }
        if (!relations.isEmpty()) {
            musicArtistMapper.batchInsert(relations);
        }
        Music music = musicMapper.selectById(trackId);
        if (music != null) {
            music.setPrimaryArtistId(resolvedIds.get(0));
            music.setArtist(resolveArtistNamesByIds(resolvedIds));
            musicMapper.updateById(music);
        }
    }

    @Override
    public List<ArtistDto> getTrackArtists(Long trackId) {
        if (trackId == null) {
            return Collections.emptyList();
        }
        List<Long> artistIds = musicArtistMapper.getArtistIdsByMusicId(trackId);
        if (CollectionUtils.isEmpty(artistIds)) {
            return Collections.emptyList();
        }
        List<Person> people = personMapper.selectBatchIds(artistIds);
        Map<Long, Person> personMap = people.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Person::getId, item -> item, (a, b) -> a));
        return artistIds.stream()
                .map(personMap::get)
                .filter(Objects::nonNull)
                .map(person -> ArtistDto.builder()
                        .id(person.getId())
                        .name(person.getName())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTrack(Long id) {
        if (id == null) {
            return false;
        }
        Content content = contentMapper.selectById(id);
        if (content != null && !ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
            return false;
        }
        return physicalDeleteTracks(Collections.singletonList(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTracksBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        List<Long> validIds = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (validIds.isEmpty()) {
            return false;
        }
        List<Long> musicIds = contentMapper.selectList(new QueryWrapper<Content>()
                        .in("id", validIds)
                        .eq("content_type", ContentType.MUSIC.getCode()))
                .stream()
                .map(Content::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (musicIds.isEmpty()) {
            return false;
        }
        return physicalDeleteTracks(musicIds);
    }

    private boolean logicDeleteTrack(Long id) {
        int affected = musicMapper.logicDeleteTrack(id);
        if (affected == 0) {
            return false;
        }
        updateMusicSourcesStatus(Collections.singletonList(id));
        return true;
    }

    private boolean logicDeleteTracks(List<Long> ids) {
        int affected = musicMapper.logicDeleteTracksBatch(ids);
        if (affected == 0) {
            return false;
        }
        updateMusicSourcesStatus(ids);
        return true;
    }

    private boolean physicalDeleteTracks(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return false;
        }
        List<String> sourceUrls = musicSourceMapper.selectList(new QueryWrapper<MusicSource>().in("content_id", ids))
                .stream()
                .map(MusicSource::getUrl)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());

        int contentAffected = contentMapper.deleteBatchIds(ids);
        int musicAffected = musicMapper.deleteBatchIds(ids);
        if (contentAffected == 0 && musicAffected == 0) {
            return false;
        }
        cleanupTrackRelations(ids);
        deleteAudioFiles(ids, sourceUrls);
        return true;
    }

    private void cleanupTrackRelations(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        musicSourceMapper.delete(new QueryWrapper<MusicSource>().in("content_id", ids));
        playlistTrackMapper.delete(new QueryWrapper<PlaylistTrack>().in("content_id", ids));
        contentTagMapper.delete(new QueryWrapper<ContentTag>()
                .eq("content_type", ContentType.MUSIC.getCode())
                .in("content_id", ids));
        contentStatsMapper.delete(new QueryWrapper<ContentStats>()
                .eq("content_type", ContentType.MUSIC.getCode())
                .in("content_id", ids));
    }

    private void updateMusicSourcesStatus(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        MusicSource update = new MusicSource();
        update.setStatus(0);
        musicSourceMapper.update(update, new QueryWrapper<MusicSource>().in("content_id", ids));
    }

    private void syncTrackSourceStatus(Long id, Integer trackStatus) {
        if (id == null || trackStatus == null) {
            return;
        }
        int sourceStatus = Objects.equals(trackStatus, STATUS_OFFLINE) ? 0 : 1;
        MusicSource update = new MusicSource();
        update.setStatus(sourceStatus);
        musicSourceMapper.update(update, new QueryWrapper<MusicSource>().eq("content_id", id));
    }

    private void deleteAudioFiles(List<Long> ids, List<String> sourceUrls) {
        if (!CollectionUtils.isEmpty(sourceUrls)) {
            sourceUrls.forEach(this::deleteAudioByUrlQuietly);
        }
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            Path dir = Paths.get(audioStoreDir, String.valueOf(id));
            if (!Files.exists(dir)) {
                continue;
            }
            try {
                Files.walk(dir)
                        .sorted((a, b) -> b.compareTo(a))
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException ex) {
                                throw new RuntimeException(ex);
                            }
                        });
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    private void deleteAudioByUrlQuietly(String url) {
        String relative = resolveAudioRelativePath(url);
        if (!StringUtils.hasText(relative)) {
            return;
        }
        try {
            localStorageService.delete(relative);
        } catch (IOException ignored) {
        }
    }

    private String resolveAudioRelativePath(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String value = url.trim().replace("\\", "/");
        if (!value.startsWith("/")) {
            value = "/" + value;
        }
        String normalized = value;
        int q = normalized.indexOf('?');
        if (q >= 0) {
            normalized = normalized.substring(0, q);
        }

        String[] prefixes = {"/music/", "/musics/", "/media/music/", "/media/musics/"};
        for (String prefix : prefixes) {
            if (normalized.startsWith(prefix)) {
                String rel = normalized.substring(prefix.length());
                if (StringUtils.hasText(rel)) {
                    return "/music/" + rel;
                }
            }
        }
        return null;
    }

    @Override
    public List<MusicSourceDto> uploadMasterAndTranscode(Long musicId, MultipartFile file, AudioQualityLevel masterLevel) {
        if (file == null || file.isEmpty()) {
            return Collections.emptyList();
        }
        AudioQualityLevel resolvedLevel = resolveMasterLevel(file, masterLevel);
        String fileNameHint = buildAudioFileNameHint(musicId);
        String originalFilename = file.getOriginalFilename();
        String suffix = ".tmp";
        if (originalFilename != null) {
            int dotIndex = originalFilename.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < originalFilename.length() - 1) {
                suffix = originalFilename.substring(dotIndex);
            }
        }
        File temp = null;
        try {
            temp = File.createTempFile("music-master-", suffix);
            file.transferTo(temp);
            List<MusicSource> sources = audioTranscodeService.generateSources(musicId, temp, resolvedLevel, fileNameHint);
            syncMusicDurationIfNeeded(musicId, sources);
            autoSetPrimarySource(musicId, sources);
            List<MusicSourceDto> result = new ArrayList<>();
            for (int i = 0; i < sources.size(); i++) {
                MusicSource s = sources.get(i);
                AudioQualityLevel level = (i == 0) ? resolvedLevel : resolveQualityFromSource(s);
                result.add(MusicSourceDto.builder()
                        .id(s.getId())
                        .format(s.getFormat())
                        .bitrateKbps(s.getBitrateKbps())
                        .url(s.getUrl())
                        .sizeBytes(s.getSizeBytes())
                        .durationSeconds(s.getDurationSeconds())
                        .qualityLevel(level == null ? null : level.getCode())
                        .build());
            }
            return result;
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            if (temp != null && temp.exists()) {
                temp.delete();
            }
        }
    }

    /**
     * 自动设置主音源：优先最高码率 FLAC，否则最高码率音源
     */
    private void autoSetPrimarySource(Long musicId, List<MusicSource> sources) {
        if (musicId == null || CollectionUtils.isEmpty(sources)) {
            return;
        }
        MusicSource flac = sources.stream()
                .filter(s -> s != null && "flac".equalsIgnoreCase(s.getFormat()))
                .max((a, b) -> Integer.compare(
                        a.getBitrateKbps() != null ? a.getBitrateKbps() : 0,
                        b.getBitrateKbps() != null ? b.getBitrateKbps() : 0))
                .orElse(null);
        MusicSource chosen = flac;
        if (chosen == null) {
            chosen = sources.stream()
                    .filter(Objects::nonNull)
                    .max((a, b) -> Integer.compare(
                            a.getBitrateKbps() != null ? a.getBitrateKbps() : 0,
                            b.getBitrateKbps() != null ? b.getBitrateKbps() : 0))
                    .orElse(null);
        }
        if (chosen != null && chosen.getId() != null) {
            setTrackPrimarySource(musicId, chosen.getId());
        }
    }

    private void syncMusicDurationIfNeeded(Long musicId, List<MusicSource> sources) {
        if (musicId == null || CollectionUtils.isEmpty(sources)) {
            return;
        }
        Integer durationSeconds = sources.stream()
                .map(MusicSource::getDurationSeconds)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (durationSeconds == null || durationSeconds <= 0) {
            return;
        }
        Music music = musicMapper.selectById(musicId);
        if (music == null) {
            return;
        }
        Integer existing = music.getDurationSeconds();
        if (existing == null || existing <= 0) {
            Music update = new Music();
            update.setId(musicId);
            update.setDurationSeconds(durationSeconds);
            musicMapper.updateById(update);
        }
    }

    @Override
    public Page<PlaylistAdminDto> pagePlaylists(PlaylistAdminQuery query) {
        int pageNo = query.getPageNo() == null ? 1 : query.getPageNo();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        Page<PlaylistAdminDto> page = new Page<>(pageNo, pageSize);
        List<PlaylistAdminDto> records = playlistMapper.selectAdminPlaylists(page, query);
        if (records == null) {
            records = Collections.emptyList();
        }
        List<Long> playlistIds = records.stream()
                .map(PlaylistAdminDto::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, List<Long>> playlistTrackMap = loadPlaylistTrackIdsByIds(playlistIds);
        for (PlaylistAdminDto dto : records) {
            List<Long> trackIds = playlistTrackMap.getOrDefault(dto.getId(), Collections.emptyList());
            dto.setTrackIds(trackIds);
            if (dto.getTrackCount() == null) {
                dto.setTrackCount(trackIds.size());
            }
            if (dto.getTags() == null || dto.getTags().isEmpty()) {
                dto.setTags(parseTags(dto.getTagText()));
            }
        }
        page.setRecords(records);
        return page;
    }

    @Override
    public Long createPlaylist(PlaylistAdminSaveRequest request) {
        Playlist playlist = new Playlist();
        playlist.setTitle(request.getTitle());
        playlist.setCoverUrl(request.getCoverUrl());
        playlist.setDescription(request.getDescription());
        playlist.setTagText(request.getTags() == null ? null : String.join(",", request.getTags()));
        playlist.setStatus(request.getStatus() == null ? 0 : request.getStatus());
        playlist.setType(request.getType() == null ? 0 : request.getType());
        playlist.setIsPublic(request.getIsPublic() == null || Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
        playlist.setIsFeatured(Boolean.TRUE.equals(request.getIsFeatured()) ? 1 : 0);
        playlistMapper.insert(playlist);
        return playlist.getId();
    }

    @Override
    public void updatePlaylist(Long id, PlaylistAdminSaveRequest request) {
        Playlist playlist = playlistMapper.selectById(id);
        if (playlist != null) {
            if (request.getTitle() != null) {
                playlist.setTitle(request.getTitle());
            }
            if (request.getCoverUrl() != null) {
                playlist.setCoverUrl(request.getCoverUrl());
            }
            if (request.getDescription() != null) {
                playlist.setDescription(request.getDescription());
            }
            if (request.getTags() != null) {
                playlist.setTagText(String.join(",", request.getTags()));
            }
            if (request.getStatus() != null) {
                playlist.setStatus(request.getStatus());
            }
            if (request.getType() != null) {
                playlist.setType(request.getType());
            }
            if (request.getIsPublic() != null) {
                playlist.setIsPublic(Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
            }
            if (request.getIsFeatured() != null) {
                playlist.setIsFeatured(Boolean.TRUE.equals(request.getIsFeatured()) ? 1 : 0);
            }
            playlistMapper.updateById(playlist);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlaylist(Long id) {
        if (id == null) {
            return false;
        }
        int affected = playlistMapper.logicDeletePlaylist(id);
        return affected > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePlaylistsBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        int affected = playlistMapper.logicDeletePlaylistsBatch(ids);
        return affected > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void savePlaylistTracks(Long playlistId, List<PlaylistTrackSaveItem> items) {
        if (items != null) {
            for (PlaylistTrackSaveItem item : items) {
                if (item == null || item.getContentId() == null) {
                    throw new IllegalArgumentException("歌单歌曲ID不能为空");
                }
                Content content = contentMapper.selectById(item.getContentId());
                if (content == null || (content.getIsDeleted() != null && content.getIsDeleted() == 1)) {
                    throw new IllegalArgumentException("歌单包含不存在的歌曲（可能是前端ID精度丢失）");
                }
            }
        }
        playlistTrackMapper.delete(new QueryWrapper<PlaylistTrack>().eq("playlist_id", playlistId));
        if (items != null) {
            for (PlaylistTrackSaveItem item : items) {
                PlaylistTrack track = new PlaylistTrack();
                track.setPlaylistId(playlistId);
                track.setContentId(item.getContentId());
                track.setSortOrder(item.getSortOrder());
                playlistTrackMapper.insert(track);
            }
        }
    }

    @Override
    public Page<AlbumAdminDto> pageAlbums(AlbumAdminQuery query) {
        Page<Content> page = new Page<>(query.getPageNo() == null ? 1 : query.getPageNo(), query.getPageSize() == null ? 10 : query.getPageSize());
        QueryWrapper<Content> wrapper = new QueryWrapper<>();
        wrapper.eq("content_type", ContentType.ALBUM.getCode());
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("title", query.getKeyword());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByDesc("create_time");
        Page<Content> result = contentMapper.selectPage(page, wrapper);
        List<Long> contentIds = result.getRecords().stream().map(Content::getId).collect(Collectors.toList());
        Map<Long, Album> albumMap = contentIds.isEmpty() ? Collections.emptyMap() : albumMapper.selectList(new QueryWrapper<Album>()
                .in("content_id", contentIds)
                .eq("is_deleted", 0)).stream().collect(Collectors.toMap(Album::getContentId, Function.identity(), (a,b)->a));
        Map<Long, Integer> trackCountByAlbumId = buildAlbumTrackCountMap(albumMap.values());
        Page<AlbumAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream().map(content -> {
            Album album = albumMap.get(content.getId());
            AlbumAdminDto dto = toAlbumAdmin(content, album);
            if (dto.getAlbumId() != null) {
                dto.setTrackCount(trackCountByAlbumId.getOrDefault(dto.getAlbumId(), 0));
            }
            return dto;
        }).collect(Collectors.toList()));
        return dtoPage;
    }

    private Map<Long, Integer> buildAlbumTrackCountMap(java.util.Collection<Album> albums) {
        if (albums == null || albums.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> albumIds = albums.stream().map(Album::getId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> contentIds = albums.stream().map(Album::getContentId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> allIds = new ArrayList<>(albumIds);
        for (Long cid : contentIds) {
            if (!allIds.contains(cid)) {
                allIds.add(cid);
            }
        }
        if (allIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Music> list = musicMapper.selectList(new QueryWrapper<Music>()
                .select("album_id")
                .in("album_id", allIds)
                .eq("is_deleted", 0));
        Map<Long, Integer> countByAlbumId = list.stream()
                .filter(m -> m.getAlbumId() != null)
                .collect(Collectors.groupingBy(Music::getAlbumId, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
        Map<Long, Integer> result = new java.util.HashMap<>();
        for (Album album : albums) {
            if (album.getId() == null) {
                continue;
            }
            int count = countByAlbumId.getOrDefault(album.getId(), 0);
            if (!Objects.equals(album.getContentId(), album.getId())) {
                count += countByAlbumId.getOrDefault(album.getContentId() != null ? album.getContentId() : 0L, 0);
            }
            result.put(album.getId(), count);
        }
        return result;
    }

    @Override
    public Page<ArtistAdminDto> pageArtists(ArtistAdminQuery query) {
        Page<Person> page = new Page<>(query.getPageNo() == null ? 1 : query.getPageNo(), query.getPageSize() == null ? 10 : query.getPageSize());
        QueryWrapper<Person> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("name", query.getKeyword());
        }
        if (StringUtils.hasText(query.getType())) {
            wrapper.eq("type", query.getType());
        }
        wrapper.orderByDesc("id");

        Page<Person> result = personMapper.selectPage(page, wrapper);
        Page<ArtistAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream()
                .map(this::toArtistAdminDto)
                .collect(Collectors.toList()));
        return dtoPage;
    }

    @Override
    public Long createArtist(ArtistAdminSaveRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("艺人名称不能为空");
        }
        Person person = new Person();
        person.setId(IdWorker.getId());
        person.setName(request.getName());
        person.setAvatar(StringUtils.hasText(request.getAvatar()) ? request.getAvatar() : null);
        person.setDescription(request.getDescription());
        person.setBirthDate(request.getBirthDate());
        person.setNationality(request.getNationality());
        person.setType(request.getType());
        person.setIsDeleted(0);
        personMapper.insert(person);
        return person.getId();
    }

    @Override
    public void updateArtist(Long id, ArtistAdminSaveRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("艺人ID不能为空");
        }
        Person person = personMapper.selectById(id);
        if (person == null || person.getIsDeleted() != null && person.getIsDeleted() == 1) {
            throw new IllegalArgumentException("艺人不存在");
        }
        if (StringUtils.hasText(request.getName())) {
            person.setName(request.getName());
        }
        if (request.getAvatar() != null) {
            String newAvatar = StringUtils.hasText(request.getAvatar()) ? request.getAvatar() : null;
            String oldAvatar = person.getAvatar();
            if (!Objects.equals(newAvatar, oldAvatar)) {
                deleteLocalImage(oldAvatar);
                person.setAvatar(newAvatar);
            }
        }
        if (request.getDescription() != null) {
            person.setDescription(request.getDescription());
        }
        if (request.getBirthDate() != null) {
            person.setBirthDate(request.getBirthDate());
        }
        if (request.getNationality() != null) {
            person.setNationality(request.getNationality());
        }
        if (request.getType() != null) {
            person.setType(request.getType());
        }
        personMapper.updateById(person);
    }

    @Override
    public boolean deleteArtist(Long id) {
        if (id == null) {
            return false;
        }
        Person person = personMapper.selectById(id);
        if (person == null || person.getIsDeleted() != null && person.getIsDeleted() == 1) {
            return false;
        }
        deleteLocalImage(person.getAvatar());
        person.setIsDeleted(1);
        return personMapper.updateById(person) > 0;
    }

    @Override
    public String uploadTrackLyrics(Long trackId, MultipartFile file) {
        if (trackId == null) {
            throw new IllegalArgumentException("歌曲ID不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件为空");
        }
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext) || !"lrc".equalsIgnoreCase(ext)) {
            throw new IllegalArgumentException("仅支持后缀为 .lrc 的歌词文件");
        }

        Content content = contentMapper.selectById(trackId);
        if (content == null || content.getIsDeleted() != null && content.getIsDeleted() == 1) {
            throw new IllegalArgumentException("歌曲不存在或已删除");
        }
        if (!ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
            throw new IllegalArgumentException("内容类型不是音乐");
        }
        Music music = musicMapper.selectById(trackId);

        String title = content.getTitle();
        String artistSegment = buildLyricsArtistSegment(trackId, music);

        String safeTitle = StorageFileUtils.sanitizeForFileName(title, "track");
        String safeArtist = StorageFileUtils.sanitizeForFileName(artistSegment, "artist");
        // 新命名规则：艺人 - 歌名_歌词.lrc，多艺人使用英文逗号分隔
        String baseName = safeArtist + " - " + safeTitle + "_歌词";
        String fileName = baseName + ".lrc";

        Path dir = Paths.get(audioStoreDir, String.valueOf(trackId));
        try {
            Files.createDirectories(dir);

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.lrc")) {
                for (Path path : stream) {
                    Files.deleteIfExists(path);
                }
            }

            Path target = dir.resolve(fileName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException e) {
            throw new IllegalArgumentException("保存歌词失败", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAlbum(AlbumAdminSaveRequest request) {
        Content content = new Content();
        content.setContentType(ContentType.ALBUM.getCode());
        content.setTitle(request.getTitle());
        content.setCoverUrl(request.getCoverUrl());
        content.setStatus(request.getStatus() == null ? 0 : request.getStatus());
        contentMapper.insert(content);

        Album album = new Album();
        album.setContentId(content.getId());
        album.setTitle(request.getTitle());
        album.setCoverUrl(request.getCoverUrl());
        List<Long> artistIds = resolveAlbumArtistIds(request);
        album.setArtistName(resolveAlbumArtistName(request, artistIds));
        album.setPrimaryArtistId(resolveAlbumPrimaryArtistId(request, artistIds));
        album.setDescription(request.getDescription());
        album.setRegion(request.getRegion());
        album.setLabel(request.getLabel());
        album.setStatus(content.getStatus());
        if (Boolean.TRUE.equals(request.getIsFeatured())) {
            album.setIsFeatured(1);
            album.setFeaturedAt(LocalDateTime.now());
        } else {
            album.setIsFeatured(0);
            album.setFeaturedAt(null);
        }
        albumMapper.insert(album);

        if (StringUtils.hasText(album.getCoverUrl())) {
            String renamedCover = renameAlbumCoverIfNeeded(album.getId(), album.getTitle(), album.getCoverUrl());
            if (!Objects.equals(renamedCover, album.getCoverUrl())) {
                album.setCoverUrl(renamedCover);
                albumMapper.updateById(album);
                content.setCoverUrl(renamedCover);
                contentMapper.updateById(content);
            }
        }

        bindAlbumTracks(album, null, request.getTrackIds());
        return content.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAlbum(Long contentId, AlbumAdminSaveRequest request) {
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted",0));
        Content content = contentMapper.selectById(contentId);
        if (content == null || (content.getIsDeleted() != null && content.getIsDeleted() == 1) || !ContentType.isAnyOf(content.getContentType(), ContentType.ALBUM)) {
            throw new IllegalArgumentException("专辑不存在");
        }
        if (StringUtils.hasText(request.getTitle())) {
            content.setTitle(request.getTitle());
        }
        if (request.getCoverUrl() != null) {
            content.setCoverUrl(request.getCoverUrl());
        }
        if (request.getStatus() != null) {
            content.setStatus(request.getStatus());
        }
        contentMapper.updateById(content);
        if (album != null) {
            String previousTitle = album.getTitle();
            String previousCoverUrl = album.getCoverUrl();
            String updatedCoverUrl = null;
            if (StringUtils.hasText(request.getTitle())) {
                album.setTitle(request.getTitle());
            }
            if (request.getCoverUrl() != null && !request.getCoverUrl().equals(album.getCoverUrl())) {
                String oldCoverUrl = album.getCoverUrl();
                String newCoverUrl = request.getCoverUrl();
                String renamedCover = renameAlbumCoverIfNeeded(album.getId(),
                        StringUtils.hasText(request.getTitle()) ? request.getTitle() : album.getTitle(),
                        newCoverUrl);
                album.setCoverUrl(renamedCover);
                updatedCoverUrl = renamedCover;
                if (StringUtils.hasText(oldCoverUrl)) {
                    storageService.deleteCoverByUrl(oldCoverUrl);
                }
            }
            if (request.getArtistName() != null || request.getArtistIds() != null) {
                List<Long> artistIds = resolveAlbumArtistIds(request);
                album.setArtistName(resolveAlbumArtistName(request, artistIds));
                if (request.getArtistIds() != null) {
                    album.setPrimaryArtistId(resolveAlbumPrimaryArtistId(request, artistIds));
                }
            }
            if (request.getDescription() != null) {
                album.setDescription(request.getDescription());
            }
            if (request.getRegion() != null) {
                album.setRegion(request.getRegion());
            }
            if (request.getLabel() != null) {
                album.setLabel(request.getLabel());
            }
            album.setStatus(request.getStatus() == null ? album.getStatus() : request.getStatus());
            if (request.getIsFeatured() != null) {
                boolean oldFeatured = album.getIsFeatured() != null && album.getIsFeatured() == 1;
                boolean newFeatured = Boolean.TRUE.equals(request.getIsFeatured());
                if (newFeatured && !oldFeatured) {
                    album.setIsFeatured(1);
                    album.setFeaturedAt(LocalDateTime.now());
                    List<Album> currentFeatured = albumMapper.selectList(new QueryWrapper<Album>()
                            .eq("is_featured", 1)
                            .eq("is_deleted", 0)
                            .eq("status", 1)
                            .orderByAsc("featured_at")
                            .orderByAsc("release_date")
                            .orderByAsc("create_time"));
                    if (currentFeatured.size() > 2) {
                        for (Album old : currentFeatured) {
                            if (old == null || Objects.equals(old.getId(), album.getId())) {
                                continue;
                            }
                            old.setIsFeatured(0);
                            old.setFeaturedAt(null);
                            albumMapper.updateById(old);
                            break;
                        }
                    }
                } else if (!newFeatured && oldFeatured) {
                    album.setIsFeatured(0);
                    album.setFeaturedAt(null);
                }
            }
            albumMapper.updateById(album);
            if (request.getTrackIds() != null) {
                bindAlbumTracks(album, previousTitle, request.getTrackIds());
            } else if (StringUtils.hasText(previousTitle) && !Objects.equals(previousTitle, album.getTitle())) {
                List<Long> trackIds = updateAlbumTitleOnTracks(previousTitle, album.getTitle());
                refreshAlbumStats(album, trackIds);
                syncAlbumCoverForTracksIfMissing(album, trackIds);
            }
            if (updatedCoverUrl != null) {
                content.setCoverUrl(updatedCoverUrl);
                contentMapper.updateById(content);
                syncAlbumCoverToTracks(previousTitle, album.getTitle(), previousCoverUrl, updatedCoverUrl,
                        request.getTrackIds());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAlbum(Long contentId) {
        if (contentId == null) {
            return false;
        }
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted", 0));
        if (album == null) {
            return false;
        }
        Content content = contentMapper.selectById(contentId);
        String albumCoverUrl = album.getCoverUrl();
        String contentCoverUrl = content != null ? content.getCoverUrl() : null;
        List<Long> trackContentIds = musicMapper.selectList(new QueryWrapper<Music>().eq("album_id", album.getId()))
                .stream()
                .map(Music::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Set<String> coverUrlsToDelete = new HashSet<>();
        if (StringUtils.hasText(albumCoverUrl)) {
            coverUrlsToDelete.add(albumCoverUrl);
        }
        if (StringUtils.hasText(contentCoverUrl)) {
            coverUrlsToDelete.add(contentCoverUrl);
        }

        // 仅解除关联：将属于该专辑的歌曲的 album_id/album 置空，不删除歌曲（用 XML 显式 SET NULL，避免 UpdateWrapper.set(null) 被忽略导致无 SET 子句）
        musicMapper.clearAlbumRefByAlbumId(album.getId());

        // 解除 content 与 tag 的关联（不删除 tag 实体）
        contentTagMapper.delete(new QueryWrapper<ContentTag>()
                .eq("content_id", contentId)
                .eq("content_type", ContentType.ALBUM.getCode()));
        if (contentStatsMapper.selectById(contentId) != null) {
            contentStatsMapper.deleteById(contentId);
        }

        albumMapper.deleteById(album.getId());
        contentMapper.deletePhysicalById(contentId);
        clearTrackCoverRefs(trackContentIds, coverUrlsToDelete);

        Set<Long> deletingContentIds = Collections.singleton(contentId);
        for (String url : coverUrlsToDelete) {
            deleteCoverIfUnreferenced(url, deletingContentIds);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAlbumsBatch(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return true;
        }
        List<Long> ids = contentIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return true;
        }
        List<Album> albums = albumMapper.selectList(new QueryWrapper<Album>().in("content_id", ids).eq("is_deleted", 0));
        if (CollectionUtils.isEmpty(albums)) {
            return false;
        }
        List<Long> albumIds = albums.stream().map(Album::getId).collect(Collectors.toList());
        Map<Long, Album> albumByContentId = albums.stream().collect(Collectors.toMap(Album::getContentId, Function.identity(), (a, b) -> a));
        List<Long> trackContentIds = musicMapper.selectList(new QueryWrapper<Music>().in("album_id", albumIds))
                .stream()
                .map(Music::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Set<String> coverUrlsToDelete = new HashSet<>();

        for (Long cid : ids) {
            Album a = albumByContentId.get(cid);
            if (a != null && StringUtils.hasText(a.getCoverUrl())) {
                coverUrlsToDelete.add(a.getCoverUrl());
            }
            Content c = contentMapper.selectById(cid);
            if (c != null && StringUtils.hasText(c.getCoverUrl())) {
                coverUrlsToDelete.add(c.getCoverUrl());
            }
        }

        musicMapper.clearAlbumRefByAlbumIds(albumIds);

        for (Long cid : ids) {
            contentTagMapper.delete(new QueryWrapper<ContentTag>()
                    .eq("content_id", cid)
                    .eq("content_type", ContentType.ALBUM.getCode()));
            if (contentStatsMapper.selectById(cid) != null) {
                contentStatsMapper.deleteById(cid);
            }
        }

        albumMapper.deleteBatchIds(albumIds);
        for (Long cid : ids) {
            contentMapper.deletePhysicalById(cid);
        }
        clearTrackCoverRefs(trackContentIds, coverUrlsToDelete);
        Set<Long> deletingContentIds = new HashSet<>(ids);
        for (String url : coverUrlsToDelete) {
            deleteCoverIfUnreferenced(url, deletingContentIds);
        }
        return true;
    }

    private void clearTrackCoverRefs(List<Long> trackContentIds, Set<String> coverUrls) {
        if (CollectionUtils.isEmpty(trackContentIds) || CollectionUtils.isEmpty(coverUrls)) {
            return;
        }
        contentMapper.update(null, new UpdateWrapper<Content>()
                .in("id", trackContentIds)
                .in("cover_url", coverUrls)
                .set("cover_url", null));
    }

    private void deleteCoverIfUnreferenced(String coverUrl, Set<Long> deletingContentIds) {
        if (!StringUtils.hasText(coverUrl)) {
            return;
        }
        QueryWrapper<Content> wrapper = new QueryWrapper<Content>()
                .eq("cover_url", coverUrl)
                .eq("is_deleted", 0);
        if (!CollectionUtils.isEmpty(deletingContentIds)) {
            wrapper.notIn("id", deletingContentIds);
        }
        Integer refCount = contentMapper.selectCount(wrapper);
        if (refCount != null && refCount > 0) {
            return;
        }
        storageService.deleteCoverByUrl(coverUrl);
    }

    @Override
    public String uploadCover(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件为空");
        }
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType) || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("仅支持图片文件");
        }
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext) || !ALLOWED_IMAGE_EXT.contains(ext)) {
            throw new IllegalArgumentException("仅支持 jpg/jpeg/png/webp 格式图片");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            String relativePath = localStorageService.saveWithoutDate(file, "cover/music", fileName);
            return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
        } catch (IOException e) {
            throw new IllegalArgumentException("保存封面失败");
        }
    }

    @Override
    public String uploadArtistAvatar(Long artistId, MultipartFile file) {
        if (artistId == null) {
            throw new IllegalArgumentException("艺人ID不能为空");
        }
        Person person = personMapper.selectById(artistId);
        if (person == null || (person.getIsDeleted() != null && person.getIsDeleted() == 1)) {
            throw new IllegalArgumentException("艺人不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件为空");
        }
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType) || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("仅支持图片文件");
        }
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext) || !ALLOWED_IMAGE_EXT.contains(ext)) {
            throw new IllegalArgumentException("仅支持 jpg/jpeg/png/webp 格式图片");
        }
        String safeName = StorageFileUtils.sanitizeForFileName(person.getName(), "artist");
        String safeType = StorageFileUtils.sanitizeForFileName(person.getType(), "unknown");
        String fileName = artistId + "_" + safeName + "_" + safeType + "." + ext;
        try {
            String relativePath = localStorageService.saveWithoutDate(file, "avatar/artist", fileName);
            return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
        } catch (IOException e) {
            throw new IllegalArgumentException("保存头像失败");
        }
    }

    private void deleteLocalImage(String url) {
        if (!StringUtils.hasText(url)) {
            return;
        }
        String relativePath = resolveRelativePath(url);
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        try {
            localStorageService.delete(relativePath);
        } catch (IOException ignored) {
        }
    }

    private String resolveRelativePath(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String value = url.trim();
        if (value.startsWith("//")) {
            value = value.substring(1);
        }
        if (!value.startsWith("/")) {
            value = "/" + value;
        }
        if (!value.startsWith(prefix)) {
            return null;
        }
        String rel = value.substring(prefix.length());
        rel = rel.replaceFirst("^/+", "");
        return "/" + rel;
    }

    private String renameAlbumCoverIfNeeded(Long albumId, String albumTitle, String coverUrl) {
        if (albumId == null || !StringUtils.hasText(coverUrl)) {
            return coverUrl;
        }
        String relativePath = resolveRelativePath(coverUrl);
        if (!StringUtils.hasText(relativePath) || !relativePath.startsWith("/cover/music/")) {
            return coverUrl;
        }
        String ext = StorageFileUtils.getExt(relativePath);
        if (!StringUtils.hasText(ext) || !ALLOWED_IMAGE_EXT.contains(ext)) {
            ext = "jpg";
        }
        String safeTitle = StorageFileUtils.sanitizeForFileName(albumTitle, "album");
        String fileName = albumId + "_" + safeTitle + "." + ext;
        String targetRelative = "/cover/music/" + fileName;
        if (targetRelative.equals(relativePath)) {
            return coverUrl;
        }
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path source = base.resolve(relativePath.replaceFirst("^/+", "")).normalize();
        Path target = base.resolve(targetRelative.replaceFirst("^/+", "")).normalize();
        if (!target.startsWith(base) || !source.startsWith(base)) {
            return coverUrl;
        }
        try {
            Files.createDirectories(target.getParent());
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), targetRelative);
        } catch (IOException e) {
            return coverUrl;
        }
    }

    @Override
    public List<TrackDto> getAlbumTracks(Long contentId) {
        if (contentId == null) {
            return Collections.emptyList();
        }
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted",0));
        if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            return Collections.emptyList();
        }
        return musicMapper.selectTracksByAlbumId(album.getId());
    }

    @Override
    public void updateAlbumTrackOrder(Long contentId, List<Long> trackIds) {
        if (contentId == null || CollectionUtils.isEmpty(trackIds)) {
            return;
        }
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted",0));
        if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            throw new IllegalArgumentException("专辑不存在");
        }
        String albumTitle = album.getTitle();
        int sortOrder = 0;
        for (Long trackId : trackIds) {
            if (trackId == null) continue;
            Music music = musicMapper.selectById(trackId);
            if (music != null && (Objects.equals(music.getAlbumId(), album.getId()) || Objects.equals(music.getAlbum(), albumTitle))) {
                music.setAlbum(albumTitle);
                music.setAlbumId(album.getId());
                music.setAlbumSortOrder(sortOrder);
                musicMapper.updateById(music);
            }
            sortOrder++;
        }
        normalizeAlbumTrackOrder(album.getId());
    }

    @Override
    public void removeAlbumTrack(Long contentId, Long trackId) {
        if (contentId == null || trackId == null) {
            return;
        }
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted",0));
        if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            return;
        }
        Music music = musicMapper.selectById(trackId);
        if (music != null && (Objects.equals(music.getAlbumId(), album.getId()) || Objects.equals(music.getAlbum(), album.getTitle()))) {
            music.setAlbum(null);
            music.setAlbumId(null);
            music.setAlbumSortOrder(0);
            musicMapper.updateById(music);
        }
        normalizeAlbumTrackOrder(album.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAlbumTracks(Long contentId, List<Long> trackIds) {
        if (contentId == null) {
            return;
        }
        Album album = albumMapper.selectOne(new QueryWrapper<Album>().eq("content_id", contentId).eq("is_deleted",0));
        if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            throw new IllegalArgumentException("专辑不存在");
        }
        bindAlbumTracks(album, null, trackIds);
    }

    private PlaylistAdminDto toPlaylistAdmin(Playlist playlist, List<Long> trackIds) {
        PlaylistAdminDto dto = new PlaylistAdminDto();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setDescription(playlist.getDescription());
        dto.setTrackIds(trackIds);
        dto.setTrackCount(trackIds == null ? 0 : trackIds.size());
        dto.setTags(parseTags(playlist.getTagText()));
        dto.setStatus(playlist.getStatus());
        dto.setIsPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1);
        return dto;
    }

    private AlbumAdminDto toAlbumAdmin(Content content, Album album) {
        AlbumAdminDto dto = new AlbumAdminDto();
        dto.setId(content.getId());
        dto.setContentId(content.getId());
        dto.setAlbumId(album == null ? null : album.getId());
        dto.setTitle(content.getTitle());
        dto.setName(content.getTitle());
        dto.setCoverUrl(StringUtils.hasText(content.getCoverUrl()) ? content.getCoverUrl()
                : (album != null && StringUtils.hasText(album.getCoverUrl()) ? album.getCoverUrl() : content.getCoverUrl()));
        dto.setStatus(content.getStatus());
        if (album != null) {
            dto.setArtistName(album.getArtistName());
            dto.setPrimaryArtistId(album.getPrimaryArtistId());
            dto.setDescription(album.getDescription());
            dto.setTrackCount(album.getTotalTracks());
            dto.setTags(parseTags(album.getLabel()));
            if (album.getPrimaryArtistId() != null) {
                dto.setArtistIds(Collections.singletonList(album.getPrimaryArtistId()));
            }
            dto.setIsFeatured(album.getIsFeatured() != null && album.getIsFeatured() == 1);
        }
        return dto;
    }

    private ArtistAdminDto toArtistAdminDto(Person person) {
        if (person == null) {
            return null;
        }
        ArtistAdminDto dto = new ArtistAdminDto();
        dto.setId(person.getId());
        dto.setName(person.getName());
        dto.setAvatar(person.getAvatar());
        dto.setDescription(person.getDescription());
        dto.setBirthDate(person.getBirthDate());
        dto.setNationality(person.getNationality());
        dto.setType(person.getType());
        dto.setCreateTime(person.getCreateTime());
        dto.setUpdateTime(person.getUpdateTime());
        return dto;
    }

    private TrackAdminDto toTrackAdmin(Content content, Music music, Map<String, Album> albumMap, List<Long> tagIds, List<String> tagNames) {
        TrackAdminDto dto = new TrackAdminDto();
        dto.setId(content.getId());
        dto.setContentId(content.getId());
        dto.setTitle(content.getTitle());
        dto.setCoverUrl(content.getCoverUrl());
        dto.setLyricFileName(findTrackLyricsFileName(content.getId()));
        List<Long> resolvedTagIds = tagIds == null ? Collections.emptyList() : tagIds;
        List<String> resolvedTagNames = tagNames == null ? Collections.emptyList() : tagNames;
        if (music != null) {
            dto.setAlbumTitle(music.getAlbum());
            dto.setAlbumName(music.getAlbum());
            Album album = albumMap.get(music.getAlbum());
            if (album != null) {
                dto.setAlbumId(album.getId());
                List<String> albumTags = parseTags(album.getLabel());
                if (!albumTags.isEmpty()) {
                    resolvedTagNames = albumTags;
                    resolvedTagIds = Collections.emptyList();
                }
            }
            dto.setArtistNames(music.getArtist());
            dto.setArtistName(music.getArtist());
            dto.setDurationSeconds(music.getDurationSeconds());
            dto.setStatus(music.getStatus());
        } else {
            dto.setStatus(content.getStatus());
        }
        dto.setTagIds(resolvedTagIds);
        dto.setTagNames(resolvedTagNames);
        return dto;
    }

    private String findTrackLyricsFileName(Long trackId) {
        if (trackId == null) {
            return null;
        }
        Path dir = Paths.get(audioStoreDir, String.valueOf(trackId));
        if (!Files.exists(dir)) {
            return null;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.lrc")) {
            for (Path p : stream) {
                if (p != null && p.getFileName() != null) {
                    return p.getFileName().toString();
                }
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private AudioQualityLevel resolveMasterLevel(MultipartFile file, AudioQualityLevel requested) {
        if (requested != null) {
            return requested;
        }
        if (file == null) {
            return AudioQualityLevel.STANDARD;
        }
        String filename = file.getOriginalFilename();
        String contentType = file.getContentType();
        String ext = StorageFileUtils.getExt(filename);
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (name.contains("hires") || name.contains("hi-res") || type.contains("audio/wav") || "wav".equals(ext) || "aiff".equals(ext)) {
            return AudioQualityLevel.HIRES;
        }
        if (type.contains("flac") || "flac".equals(ext) || "ape".equals(ext) || "alac".equals(ext)) {
            return AudioQualityLevel.LOSSLESS;
        }
        if (name.contains("320") || name.contains("256") || name.contains("high")) {
            return AudioQualityLevel.HIGH;
        }
        return AudioQualityLevel.STANDARD;
    }

    private AudioQualityLevel resolveQualityFromSource(MusicSource source) {
        if (source == null) {
            return AudioQualityLevel.STANDARD;
        }
        if (source.getBitrateKbps() != null) {
            if (source.getBitrateKbps() >= 256) {
                return AudioQualityLevel.HIGH;
            }
            if (source.getBitrateKbps() <= 128) {
                return AudioQualityLevel.STANDARD;
            }
        }
        if ("FLAC".equalsIgnoreCase(source.getFormat())) {
            return AudioQualityLevel.LOSSLESS;
        }
        return AudioQualityLevel.STANDARD;
    }

    private Album resolveAlbum(TrackAdminSaveRequest request) {
        if (request.getAlbumId() != null) {
            Album album = albumMapper.selectOne(new QueryWrapper<Album>()
                    .eq("content_id", request.getAlbumId())
                    .eq("is_deleted", 0));
            if (album == null) {
                album = albumMapper.selectById(request.getAlbumId());
            }
            if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
                throw new IllegalArgumentException("专辑不存在");
            }
            return album;
        }
        if (StringUtils.hasText(request.getAlbumName())) {
            Album album = albumMapper.selectOne(new QueryWrapper<Album>()
                    .eq("title", request.getAlbumName())
                    .eq("is_deleted", 0));
            if (album != null) {
                return album;
            }
            throw new IllegalArgumentException("专辑不存在");
        }
        return null;
    }

    private String resolveAlbumName(TrackAdminSaveRequest request, Album album) {
        if (album != null) {
            return album.getTitle();
        }
        if (request.getAlbumId() != null || StringUtils.hasText(request.getAlbumName())) {
            throw new IllegalArgumentException("专辑不存在");
        }
        return null;
    }

    private Long resolvePrimaryArtistId(TrackAdminSaveRequest request, Album album) {
        if (!CollectionUtils.isEmpty(request.getArtistIdsAsLong())) {
            return request.getArtistIdsAsLong().stream().filter(Objects::nonNull).findFirst().orElse(null);
        }
        if (album != null && album.getPrimaryArtistId() != null) {
            return album.getPrimaryArtistId();
        }
        return null;
    }

    private List<Long> resolveArtistIds(TrackAdminSaveRequest request, Long primaryArtistId) {
        if (request.getArtistIds() != null) {
            return request.getArtistIdsAsLong().stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
        }
        if (primaryArtistId != null) {
            return Collections.singletonList(primaryArtistId);
        }
        return null;
    }

    private String resolveArtistName(TrackAdminSaveRequest request, Album album, List<Long> artistIds) {
        if (StringUtils.hasText(request.getArtistName())) {
            return request.getArtistName();
        }
        if (!CollectionUtils.isEmpty(artistIds)) {
            String names = resolveArtistNamesByIds(artistIds);
            if (StringUtils.hasText(names)) {
                return names;
            }
        }
        if (album != null && StringUtils.hasText(album.getArtistName())) {
            return album.getArtistName();
        }
        return null;
    }

    private String resolveArtistNamesByIds(List<Long> artistIds) {
        if (CollectionUtils.isEmpty(artistIds)) {
            return null;
        }
        List<Long> ids = artistIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return null;
        }
        Map<Long, String> nameMap = personMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Person::getId, Person::getName, (a, b) -> a));
        return ids.stream()
                .map(nameMap::get)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" / "));
    }

    private List<Long> resolveAlbumArtistIds(AlbumAdminSaveRequest request) {
        if (request.getArtistIds() == null) {
            return null;
        }
        return request.getArtistIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private Long resolveAlbumPrimaryArtistId(AlbumAdminSaveRequest request, List<Long> artistIds) {
        if (!CollectionUtils.isEmpty(artistIds)) {
            return artistIds.get(0);
        }
        return null;
    }

    private String resolveAlbumArtistName(AlbumAdminSaveRequest request, List<Long> artistIds) {
        if (StringUtils.hasText(request.getArtistName())) {
            return request.getArtistName();
        }
        if (!CollectionUtils.isEmpty(artistIds)) {
            return resolveArtistNamesByIds(artistIds);
        }
        return null;
    }

    private void bindTrackTags(Long contentId, List<Long> tagIds) {
        if (contentId == null) {
            return;
        }
        List<Long> ids = (tagIds == null) ? Collections.emptyList()
                : tagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        contentTagService.replaceTagIds(contentId, ContentType.MUSIC.getCode(), ids);
    }

    private Map<Long, List<Long>> loadTagIdsMap(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return Collections.emptyMap();
        }
        List<ContentTag> relations = contentTagMapper.selectList(new QueryWrapper<ContentTag>()
                .eq("content_type", ContentType.MUSIC.getCode())
                .in("content_id", contentIds));
        if (relations.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, List<Long>> map = relations.stream()
                .filter(rel -> rel.getContentId() != null && rel.getTagId() != null)
                .collect(Collectors.groupingBy(ContentTag::getContentId,
                        Collectors.mapping(ContentTag::getTagId, Collectors.toList())));
        map.values().forEach(list -> list.removeIf(Objects::isNull));
        return map;
    }

    private Map<Long, List<String>> loadTagNamesMap(Map<Long, List<Long>> tagIdsMap) {
        if (tagIdsMap.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> tagIds = tagIdsMap.values().stream()
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (tagIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> tagNameMap = tagMapper.selectBatchIds(tagIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Tag::getId, Tag::getName, (a, b) -> a));
        return tagIdsMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .map(tagNameMap::get)
                                .filter(StringUtils::hasText)
                                .collect(Collectors.toList())));
    }

    private Map<String, Album> loadAlbumMapByTitle(List<String> titles) {
        if (CollectionUtils.isEmpty(titles)) {
            return Collections.emptyMap();
        }
        List<Album> albums = albumMapper.selectList(new QueryWrapper<Album>()
                .in("title", titles)
                .eq("is_deleted", 0));
        if (CollectionUtils.isEmpty(albums)) {
            return Collections.emptyMap();
        }
        return albums.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Album::getTitle, Function.identity(), (a, b) -> a));
    }

    private Map<Long, List<Long>> loadPlaylistTrackIdsByIds(List<Long> playlistIds) {
        if (CollectionUtils.isEmpty(playlistIds)) {
            return Collections.emptyMap();
        }
        List<PlaylistTrack> mappings = playlistTrackMapper.selectList(new QueryWrapper<PlaylistTrack>()
                .in("playlist_id", playlistIds)
                .orderByAsc("sort_order", "id"));
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyMap();
        }
        return mappings.stream()
                .filter(mapping -> mapping.getPlaylistId() != null && mapping.getContentId() != null)
                .collect(Collectors.groupingBy(PlaylistTrack::getPlaylistId,
                        Collectors.mapping(PlaylistTrack::getContentId, Collectors.toList())));
    }

    private Map<String, List<Long>> loadAlbumTrackIds(List<Album> albums) {
        if (CollectionUtils.isEmpty(albums)) {
            return Collections.emptyMap();
        }
        List<String> titles = albums.stream()
                .map(Album::getTitle)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
        if (titles.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Music> tracks = musicMapper.selectList(new QueryWrapper<Music>()
                .in("album", titles)
                .eq("is_deleted", 0)
                .orderByAsc("id"));
        if (CollectionUtils.isEmpty(tracks)) {
            return Collections.emptyMap();
        }
        return tracks.stream()
                .filter(Objects::nonNull)
                .filter(track -> StringUtils.hasText(track.getAlbum()) && track.getId() != null)
                .collect(Collectors.groupingBy(Music::getAlbum,
                        Collectors.mapping(Music::getId, Collectors.toList())));
    }

    private List<String> parseTags(String text) {
        if (!StringUtils.hasText(text)) {
            return Collections.emptyList();
        }
        String[] parts = text.split("[,，/|;；、]");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part == null ? "" : part.trim();
            if (StringUtils.hasText(trimmed)) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private String buildAudioFileNameHint(Long musicId) {
        if (musicId == null) {
            return null;
        }
        Content content = contentMapper.selectById(musicId);
        Music music = musicMapper.selectById(musicId);
        String title = content != null && StringUtils.hasText(content.getTitle()) ? content.getTitle().trim() : "未命名歌曲";
        String artist = normalizeArtistNames(music == null ? null : music.getArtist());
        if (!StringUtils.hasText(artist)) {
            artist = "未知艺人";
        }
        return artist + " - " + title;
    }

    private String normalizeArtistNames(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String[] parts = raw.split("[,，/|;；、]");
        List<String> names = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part == null ? "" : part.trim();
            if (StringUtils.hasText(trimmed)) {
                names.add(trimmed);
            }
        }
        return String.join(", ", names);
    }

    /**
     * 构建用于歌词文件名中的艺人段，多个艺人之间使用英文逗号分隔。
     */
    private String buildLyricsArtistSegment(Long trackId, Music music) {
        List<String> names = new ArrayList<>();
        if (trackId != null) {
            List<Long> artistIds = musicArtistMapper.getArtistIdsByMusicId(trackId);
            if (!CollectionUtils.isEmpty(artistIds)) {
                List<Person> people = personMapper.selectBatchIds(artistIds);
                Map<Long, Person> map = people.stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(Person::getId, p -> p, (a, b) -> a));
                for (Long id : artistIds) {
                    Person p = map.get(id);
                    if (p != null && StringUtils.hasText(p.getName())) {
                        names.add(p.getName().trim());
                    }
                }
            }
        }
        if (names.isEmpty() && music != null && StringUtils.hasText(music.getArtist())) {
            String[] parts = music.getArtist().split("[,，/|;；、]");
            for (String part : parts) {
                String trimmed = part == null ? "" : part.trim();
                if (StringUtils.hasText(trimmed) && !names.contains(trimmed)) {
                    names.add(trimmed);
                }
            }
        }
        if (names.isEmpty()) {
            return "未知艺人";
        }
        if (names.size() == 1) {
            return names.get(0);
        }
        // 多个艺人之间使用英文逗号分隔
        return String.join(", ", names);
    }

    private void bindAlbumTracks(Album album, String previousTitle, List<Long> trackIds) {
        if (album == null || !StringUtils.hasText(album.getTitle())) {
            throw new IllegalArgumentException("专辑不存在");
        }
        if (album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            throw new IllegalArgumentException("专辑不存在");
        }
        String albumTitle = album.getTitle();
        List<Long> targetIds = trackIds == null ? Collections.emptyList() : trackIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (!targetIds.isEmpty()) {
            List<Music> targets = musicMapper.selectBatchIds(targetIds);
            if (targets.size() != targetIds.size()) {
                throw new IllegalArgumentException("部分歌曲不存在或ID不正确（可能是前端ID精度丢失）");
            }
            for (Music music : targets) {
                if (music == null || (music.getIsDeleted() != null && music.getIsDeleted() == 1)) {
                    throw new IllegalArgumentException("部分歌曲不存在或ID不正确（可能是前端ID精度丢失）");
                }
                music.setAlbum(albumTitle);
                music.setAlbumId(album.getId());
                music.setAlbumSortOrder(targetIds.indexOf(music.getId()));
                musicMapper.updateById(music);
            }
        }

        String cleanupTitle = StringUtils.hasText(previousTitle) ? previousTitle : albumTitle;
        QueryWrapper<Music> cleanupWrapper = new QueryWrapper<>();
        if (StringUtils.hasText(previousTitle) && StringUtils.hasText(albumTitle) && !Objects.equals(previousTitle, albumTitle)) {
            cleanupWrapper.and(wrapper -> wrapper.eq("album_id", album.getId()).or().eq("album", previousTitle).or().eq("album", albumTitle));
        } else {
            cleanupWrapper.eq("album_id", album.getId());
        }
        List<Music> existing = musicMapper.selectList(cleanupWrapper);
        for (Music music : existing) {
            if (music == null) {
                continue;
            }
            if (!targetIds.contains(music.getId())) {
                music.setAlbum(null);
                music.setAlbumId(null);
                music.setAlbumSortOrder(0);
                musicMapper.updateById(music);
            }
        }

        normalizeAlbumTrackOrder(album.getId());
        refreshAlbumStats(album, targetIds);
        syncAlbumCoverForTracksIfMissing(album, targetIds);
    }

    private List<Long> updateAlbumTitleOnTracks(String previousTitle, String currentTitle) {
        if (!StringUtils.hasText(previousTitle) || !StringUtils.hasText(currentTitle)) {
            return Collections.emptyList();
        }
        if (Objects.equals(previousTitle, currentTitle)) {
            return Collections.emptyList();
        }
        List<Music> existing = musicMapper.selectList(new QueryWrapper<Music>()
                .eq("album", previousTitle)
                .eq("is_deleted", 0));
        if (existing.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>();
        for (Music music : existing) {
            if (music == null || music.getId() == null) {
                continue;
            }
            music.setAlbum(currentTitle);
            musicMapper.updateById(music);
            ids.add(music.getId());
        }
        return ids;
    }

    private Integer resolveNextAlbumSortOrder(Long albumId) {
        return resolveNextAlbumSortOrder(albumId, null);
    }

    private Integer resolveNextAlbumSortOrder(Long albumId, Long excludeTrackId) {
        if (albumId == null) {
            return 0;
        }
        List<Music> albumTracks = musicMapper.selectList(new QueryWrapper<Music>()
                .eq("album_id", albumId)
                .eq("is_deleted", 0)
                .orderByDesc("album_sort_order", "id"));
        return albumTracks.stream()
                .filter(Objects::nonNull)
                .filter(track -> excludeTrackId == null || !Objects.equals(track.getId(), excludeTrackId))
                .map(Music::getAlbumSortOrder)
                .filter(Objects::nonNull)
                .findFirst()
                .map(value -> value + 1)
                .orElse(albumTracks.isEmpty() ? 0 : albumTracks.size());
    }

    private void normalizeAlbumTrackOrder(Long albumId) {
        if (albumId == null) {
            return;
        }
        List<Music> albumTracks = musicMapper.selectList(new QueryWrapper<Music>()
                .eq("album_id", albumId)
                .eq("is_deleted", 0)
                .orderByAsc("album_sort_order", "id"));
        int order = 0;
        for (Music track : albumTracks) {
            if (track == null) {
                continue;
            }
            if (!Objects.equals(track.getAlbumSortOrder(), order)) {
                track.setAlbumSortOrder(order);
                musicMapper.updateById(track);
            }
            order++;
        }
    }

    private void refreshAlbumStats(Album album, List<Long> trackIds) {
        if (album == null || album.getIsDeleted() != null && album.getIsDeleted() == 1) {
            return;
        }
        List<Long> ids = trackIds == null ? Collections.emptyList() : trackIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            album.setTotalTracks(0);
            album.setTotalDuration(0);
            albumMapper.updateById(album);
            return;
        }
        List<Music> tracks = musicMapper.selectBatchIds(ids);
        int totalDuration = tracks.stream()
                .filter(Objects::nonNull)
                .map(Music::getDurationSeconds)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        album.setTotalTracks(ids.size());
        album.setTotalDuration(totalDuration);
        albumMapper.updateById(album);
    }

    private void syncAlbumCoverForTracksIfMissing(Album album, List<Long> trackIds) {
        if (album == null || !StringUtils.hasText(album.getCoverUrl())) {
            return;
        }
        if (trackIds == null || trackIds.isEmpty()) {
            return;
        }
        List<Content> contents = contentMapper.selectBatchIds(trackIds);
        for (Content content : contents) {
            if (content == null || content.getIsDeleted() != null && content.getIsDeleted() == 1) {
                continue;
            }
            if (!ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
                continue;
            }
            if (!StringUtils.hasText(content.getCoverUrl())) {
                content.setCoverUrl(album.getCoverUrl());
                contentMapper.updateById(content);
            }
        }
    }

    private void syncAlbumCoverToTracks(String previousTitle, String currentTitle, String oldCoverUrl, String newCoverUrl,
                                        List<Long> trackIds) {
        if (!StringUtils.hasText(oldCoverUrl) && !StringUtils.hasText(newCoverUrl)) {
            return;
        }
        List<Long> targetIds;
        if (trackIds != null) {
            targetIds = trackIds.stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (targetIds.isEmpty()) {
                targetIds = loadMusicIdsByAlbumTitles(previousTitle, currentTitle);
                if (targetIds.isEmpty()) {
                    return;
                }
            }
        } else {
            targetIds = loadMusicIdsByAlbumTitles(previousTitle, currentTitle);
            if (targetIds.isEmpty()) {
                return;
            }
        }
        List<Content> contents = contentMapper.selectBatchIds(targetIds);
        for (Content content : contents) {
            if (content == null || !ContentType.isAnyOf(content.getContentType(), ContentType.MUSIC)) {
                continue;
            }
            if (content.getIsDeleted() != null && content.getIsDeleted() == 1) {
                continue;
            }
            String coverUrl = content.getCoverUrl();
            if (!StringUtils.hasText(coverUrl) || Objects.equals(coverUrl, oldCoverUrl)) {
                content.setCoverUrl(newCoverUrl);
                contentMapper.updateById(content);
            }
        }
    }

    private List<Long> loadMusicIdsByAlbumTitles(String previousTitle, String currentTitle) {
        Set<String> titles = new HashSet<>();
        if (StringUtils.hasText(previousTitle)) {
            titles.add(previousTitle);
        }
        if (StringUtils.hasText(currentTitle)) {
            titles.add(currentTitle);
        }
        if (titles.isEmpty()) {
            return Collections.emptyList();
        }
        return musicMapper.selectList(new QueryWrapper<Music>()
                        .in("album", titles)
                        .eq("is_deleted", 0))
                .stream()
                .map(Music::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public List<MusicSourceDto> getTrackSources(Long trackId) {
        if (trackId == null) {
            return Collections.emptyList();
        }
        return musicMapper.selectTrackSources(trackId).stream()
                .peek(source -> source.setUrl(normalizeMusicSourceUrl(source.getUrl())))
                .collect(Collectors.toList());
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

    @Override
    public List<AlbumAdminDto> listFeaturedAlbumsForDiscover() {
        List<Album> albums = albumMapper.selectList(new QueryWrapper<Album>()
                .eq("is_featured", 1)
                .eq("is_deleted", 0)
                .eq("status", 1)
                .orderByAsc("featured_at")
                .orderByAsc("release_date")
                .orderByAsc("create_time")
                .last("limit 2"));
        if (CollectionUtils.isEmpty(albums)) {
            return Collections.emptyList();
        }
        List<AlbumAdminDto> result = new ArrayList<>();
        for (Album album : albums) {
            if (album == null || album.getContentId() == null) {
                continue;
            }
            Content content = contentMapper.selectById(album.getContentId());
            if (content == null || content.getIsDeleted() != null && content.getIsDeleted() == 1) {
                continue;
            }
            result.add(toAlbumAdmin(content, album));
        }
        return result;
    }

    @Override
    public void deleteTrackSource(Long sourceId) {
        if (sourceId == null) {
            return;
        }
        MusicSource source = musicSourceMapper.selectById(sourceId);
        if (source == null) {
            return;
        }
        musicSourceMapper.deleteById(sourceId);
        deleteAudioByUrlQuietly(source.getUrl());
    }

    @Override
    public void setTrackPrimarySource(Long trackId, Long sourceId) {
        if (trackId == null || sourceId == null) {
            return;
        }
        List<MusicSource> sources = musicSourceMapper.selectList(new QueryWrapper<MusicSource>()
                .eq("content_id", trackId));
        for (MusicSource source : sources) {
            if (Objects.equals(source.getId(), sourceId)) {
                source.setStatus(1);
            } else {
                source.setStatus(0);
            }
            musicSourceMapper.updateById(source);
        }
    }
}
