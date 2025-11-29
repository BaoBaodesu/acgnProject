package com.acgn.service.admin.impl;

import com.acgn.common.ContentType;
import com.acgn.controller.admin.music.request.AlbumAdminQuery;
import com.acgn.controller.admin.music.request.AlbumAdminSaveRequest;
import com.acgn.controller.admin.music.request.PlaylistAdminQuery;
import com.acgn.controller.admin.music.request.PlaylistAdminSaveRequest;
import com.acgn.controller.admin.music.request.PlaylistTrackSaveItem;
import com.acgn.controller.admin.music.request.TrackAdminQuery;
import com.acgn.controller.admin.music.request.TrackAdminSaveRequest;
import com.acgn.dto.music.AlbumCardDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Playlist;
import com.acgn.entity.PlaylistTrack;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.service.admin.MusicAdminService;
import com.acgn.service.music.AudioTranscodeService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MusicAdminServiceImpl implements MusicAdminService {

    private final MusicMapper musicMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final AudioTranscodeService audioTranscodeService;
    private final ContentStatsMapper contentStatsMapper;
    private final ContentMapper contentMapper;

    @Override
    public Page<TrackDto> pageTracks(TrackAdminQuery query) {
        Page<Content> page = new Page<>(
                query.getPageNo() == null ? 1 : query.getPageNo(),
                query.getPageSize() == null ? 10 : query.getPageSize()
        );
        QueryWrapper<Content> wrapper = new QueryWrapper<>();
        wrapper.eq("content_type", ContentType.MUSIC.getCode());
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("title", query.getKeyword());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByDesc("create_time");

        Page<Content> contentPage = contentMapper.selectPage(page, wrapper);
        List<Long> contentIds = contentPage.getRecords().stream()
                .map(Content::getId)
                .collect(Collectors.toList());

        Map<Long, Music> musicMap = CollectionUtils.isEmpty(contentIds)
                ? Collections.emptyMap()
                : musicMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(Music::getId, it -> it));

        Map<Long, ContentStats> statsMap = CollectionUtils.isEmpty(contentIds)
                ? Collections.emptyMap()
                : contentStatsMapper.selectBatchIds(contentIds).stream()
                .collect(Collectors.toMap(ContentStats::getContentId, it -> it));

        List<TrackDto> tracks = contentPage.getRecords().stream()
                .map(content -> {
                    Music music = musicMap.get(content.getId());
                    ContentStats stats = statsMap.get(content.getId());
                    return TrackDto.builder()
                            .id(content.getId())
                            .title(content.getTitle())
                            .coverUrl(content.getCoverUrl())
                            .artist(music != null ? music.getArtist() : null)
                            .album(music != null ? music.getAlbum() : null)
                            .durationSeconds(music != null ? music.getDurationSeconds() : null)
                            .viewCount(stats != null ? stats.getViewCount() : null)
                            .likeCount(stats != null ? stats.getLikeCount() : null)
                            .collectCount(stats != null ? stats.getCollectCount() : null)
                            .build();
                })
                .collect(Collectors.toList());

        Page<TrackDto> result = new Page<>(contentPage.getCurrent(), contentPage.getSize(), contentPage.getTotal());
        result.setPages(contentPage.getPages());
        result.setRecords(tracks);
        return result;
    }

    @Override
    @Transactional
    public Long createTrack(TrackAdminSaveRequest request) {
        Content content = new Content();
        content.setContentType(ContentType.MUSIC.getCode());
        content.setTitle(request.getTitle());
        content.setCoverUrl(request.getCoverUrl());
        content.setStatus(request.getStatus());
        contentMapper.insert(content);

        Music music = new Music();
        music.setId(content.getId());
        music.setArtist(joinIds(request.getArtistIds()));
        music.setAlbum(request.getAlbumId() != null ? String.valueOf(request.getAlbumId()) : null);
        music.setDurationSeconds(request.getDurationSeconds());
        music.setStatus(request.getStatus());
        musicMapper.insert(music);

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(ContentType.MUSIC.getCode());
        stats.setViewCount(0L);
        stats.setLikeCount(0L);
        stats.setCollectCount(0L);
        stats.setShareCount(0L);
        stats.setCommentCount(0L);
        contentStatsMapper.insert(stats);
        return content.getId();
    }

    @Override
    @Transactional
    public void updateTrack(Long trackId, TrackAdminSaveRequest request) {
        Content content = contentMapper.selectById(trackId);
        if (content == null) {
            throw new NoSuchElementException("音乐不存在");
        }
        content.setTitle(request.getTitle());
        content.setCoverUrl(request.getCoverUrl());
        content.setStatus(request.getStatus());
        contentMapper.updateById(content);

        Music music = musicMapper.selectById(trackId);
        if (music == null) {
            music = new Music();
            music.setId(trackId);
        }
        music.setArtist(joinIds(request.getArtistIds()));
        music.setAlbum(request.getAlbumId() != null ? String.valueOf(request.getAlbumId()) : null);
        music.setDurationSeconds(request.getDurationSeconds());
        music.setStatus(request.getStatus());
        if (music.getUploadTime() == null) {
            music.setUploadTime(LocalDateTime.now());
        }
        if (music.getId() == null) {
            musicMapper.insert(music);
        } else {
            musicMapper.updateById(music);
        }
    }

    @Override
    @Transactional
    public void deleteTrack(Long trackId) {
        Content content = new Content();
        content.setId(trackId);
        content.setIsDeleted(1);
        contentMapper.updateById(content);

        Music music = new Music();
        music.setId(trackId);
        music.setIsDeleted(1);
        musicMapper.updateById(music);

        UpdateWrapper<MusicSource> sourceUpdate = new UpdateWrapper<>();
        sourceUpdate.in("content_id", Collections.singletonList(trackId));
        sourceUpdate.set("status", 0);
        musicSourceMapper.update(null, sourceUpdate);
    }

    @Override
    @Transactional
    public void deleteTracksBatch(List<Long> trackIds) {
        if (CollectionUtils.isEmpty(trackIds)) {
            return;
        }
        UpdateWrapper<Content> contentUpdate = new UpdateWrapper<>();
        contentUpdate.in("id", trackIds).set("is_deleted", 1);
        contentMapper.update(null, contentUpdate);

        UpdateWrapper<Music> musicUpdate = new UpdateWrapper<>();
        musicUpdate.in("id", trackIds).set("is_deleted", 1);
        musicMapper.update(null, musicUpdate);

        UpdateWrapper<MusicSource> sourceUpdate = new UpdateWrapper<>();
        sourceUpdate.in("content_id", trackIds).set("status", 0);
        musicSourceMapper.update(null, sourceUpdate);
    }

    @Override
    @Transactional
    public List<MusicSourceDto> uploadAndTranscodeSource(Long trackId, MultipartFile file) {
        Music music = musicMapper.selectById(trackId);
        if (music == null) {
            throw new NoSuchElementException("音乐不存在");
        }
        File temp;
        try {
            temp = File.createTempFile("music_upload_", ".tmp");
            file.transferTo(temp);
        } catch (IOException e) {
            throw new IllegalStateException("保存音频失败", e);
        }
        List<MusicSource> sources = audioTranscodeService.transcodeAndSave(temp, music);
        if (temp.exists()) {
            temp.delete();
        }
        return sources.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public Page<PlaylistCardDto> pagePlaylists(PlaylistAdminQuery query) {
        Page<Playlist> page = new Page<>(
                query.getPageNo() == null ? 1 : query.getPageNo(),
                query.getPageSize() == null ? 10 : query.getPageSize()
        );
        QueryWrapper<Playlist> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("title", query.getKeyword());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByDesc("create_time");
        Page<Playlist> playlistPage = playlistMapper.selectPage(page, wrapper);
        List<PlaylistCardDto> records = playlistPage.getRecords().stream()
                .map(this::toPlaylistCard)
                .collect(Collectors.toList());
        Page<PlaylistCardDto> result = new Page<>(playlistPage.getCurrent(), playlistPage.getSize(), playlistPage.getTotal());
        result.setPages(playlistPage.getPages());
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional
    public Long createPlaylist(PlaylistAdminSaveRequest request) {
        Playlist playlist = new Playlist();
        playlist.setTitle(request.getTitle());
        playlist.setCoverUrl(request.getCoverUrl());
        playlist.setDescription(request.getDescription());
        playlist.setStatus(request.getStatus());
        playlist.setIsPublic(Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
        playlist.setPlayCount(0L);
        playlist.setFavoriteCount(0L);
        playlistMapper.insert(playlist);
        return playlist.getId();
    }

    @Override
    @Transactional
    public void updatePlaylist(Long playlistId, PlaylistAdminSaveRequest request) {
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null || Objects.equals(playlist.getIsDeleted(), 1)) {
            throw new NoSuchElementException("歌单不存在");
        }
        playlist.setTitle(request.getTitle());
        playlist.setCoverUrl(request.getCoverUrl());
        playlist.setDescription(request.getDescription());
        playlist.setStatus(request.getStatus());
        playlist.setIsPublic(Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
        playlistMapper.updateById(playlist);
    }

    @Override
    @Transactional
    public void deletePlaylist(Long playlistId) {
        Playlist playlist = new Playlist();
        playlist.setId(playlistId);
        playlist.setIsDeleted(1);
        playlistMapper.updateById(playlist);

        QueryWrapper<PlaylistTrack> wrapper = new QueryWrapper<>();
        wrapper.eq("playlist_id", playlistId);
        playlistTrackMapper.delete(wrapper);
    }

    @Override
    @Transactional
    public void savePlaylistTracks(Long playlistId, List<PlaylistTrackSaveItem> items) {
        QueryWrapper<PlaylistTrack> wrapper = new QueryWrapper<>();
        wrapper.eq("playlist_id", playlistId);
        playlistTrackMapper.delete(wrapper);

        if (CollectionUtils.isEmpty(items)) {
            return;
        }
        for (PlaylistTrackSaveItem item : items) {
            PlaylistTrack track = new PlaylistTrack();
            track.setPlaylistId(playlistId);
            track.setContentId(item.getContentId());
            track.setSortOrder(item.getSortOrder());
            track.setCreateTime(LocalDateTime.now());
            track.setUpdateTime(LocalDateTime.now());
            playlistTrackMapper.insert(track);
        }
    }

    @Override
    public Page<AlbumCardDto> pageAlbums(AlbumAdminQuery query) {
        Page<Album> page = new Page<>(
                query.getPageNo() == null ? 1 : query.getPageNo(),
                query.getPageSize() == null ? 10 : query.getPageSize()
        );
        QueryWrapper<Album> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("title", query.getKeyword());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        if (query.getArtistId() != null) {
            wrapper.eq("primary_artist_id", query.getArtistId());
        }
        wrapper.orderByDesc("create_time");
        Page<Album> albumPage = albumMapper.selectPage(page, wrapper);
        List<AlbumCardDto> records = albumPage.getRecords().stream()
                .map(this::toAlbumCard)
                .collect(Collectors.toList());
        Page<AlbumCardDto> result = new Page<>(albumPage.getCurrent(), albumPage.getSize(), albumPage.getTotal());
        result.setPages(albumPage.getPages());
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional
    public Long createAlbum(AlbumAdminSaveRequest request) {
        Album album = new Album();
        BeanUtils.copyProperties(request, album);
        albumMapper.insert(album);
        return album.getId();
    }

    @Override
    @Transactional
    public void updateAlbum(Long albumId, AlbumAdminSaveRequest request) {
        Album album = albumMapper.selectById(albumId);
        if (album == null || Objects.equals(album.getIsDeleted(), 1)) {
            throw new NoSuchElementException("专辑不存在");
        }
        BeanUtils.copyProperties(request, album);
        album.setId(albumId);
        albumMapper.updateById(album);
    }

    @Override
    @Transactional
    public void deleteAlbum(Long albumId) {
        Album album = new Album();
        album.setId(albumId);
        album.setIsDeleted(1);
        albumMapper.updateById(album);
    }

    private String joinIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return null;
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private MusicSourceDto toDto(MusicSource source) {
        if (source == null) {
            return null;
        }
        return MusicSourceDto.builder()
                .format(source.getFormat())
                .bitrateKbps(source.getBitrateKbps())
                .url(source.getUrl())
                .sizeBytes(source.getSizeBytes())
                .build();
    }

    private PlaylistCardDto toPlaylistCard(Playlist playlist) {
        return PlaylistCardDto.builder()
                .id(playlist.getId())
                .title(playlist.getTitle())
                .coverUrl(playlist.getCoverUrl())
                .description(playlist.getDescription())
                .tagText(playlist.getTagText())
                .trackCount(null)
                .viewCount(playlist.getPlayCount())
                .isPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1)
                .ownerName(playlist.getOwnerName())
                .build();
    }

    private AlbumCardDto toAlbumCard(Album album) {
        return AlbumCardDto.builder()
                .id(album.getId())
                .title(album.getTitle())
                .coverUrl(album.getCoverUrl())
                .primaryArtistId(album.getPrimaryArtistId())
                .artistName(album.getArtistName())
                .build();
    }
}
