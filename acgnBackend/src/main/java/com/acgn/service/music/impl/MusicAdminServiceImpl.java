package com.acgn.service.music.impl;

import com.acgn.dto.music.AlbumAdminDto;
import com.acgn.dto.music.AlbumAdminQuery;
import com.acgn.dto.music.AlbumAdminSaveRequest;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.dto.music.PlaylistAdminSaveRequest;
import com.acgn.dto.music.PlaylistTrackSaveItem;
import com.acgn.dto.music.TrackAdminDto;
import com.acgn.dto.music.TrackAdminQuery;
import com.acgn.dto.music.TrackAdminSaveRequest;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;
import com.acgn.entity.Playlist;
import com.acgn.entity.PlaylistTrack;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.mapper.PlaylistMapper;
import com.acgn.mapper.PlaylistTrackMapper;
import com.acgn.service.music.MusicAdminService;
import com.acgn.service.storage.audio.AudioTranscodeService;
import com.acgn.config.StorageProperties;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MusicAdminServiceImpl implements MusicAdminService {

    private static final Set<String> ALLOWED_IMAGE_EXT = new HashSet<>(Arrays.asList("jpg", "jpeg", "png", "webp"));

    private final ContentMapper contentMapper;
    private final MusicMapper musicMapper;
    private final MusicSourceMapper musicSourceMapper;
    private final PlaylistMapper playlistMapper;
    private final PlaylistTrackMapper playlistTrackMapper;
    private final AlbumMapper albumMapper;
    private final ContentStatsMapper contentStatsMapper;
    private final AudioTranscodeService audioTranscodeService;
    private final StorageProperties storageProperties;
    private final LocalStorageService localStorageService;

    @Override
    public Page<TrackAdminDto> pageTracks(TrackAdminQuery query) {
        Page<Music> page = new Page<>(query.getPageNo() == null ? 1 : query.getPageNo(), query.getPageSize() == null ? 10 : query.getPageSize());
        Page<Music> result = musicMapper.selectPage(page, new QueryWrapper<Music>());
        Page<TrackAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream().map(this::toTrackAdmin).collect(Collectors.toList()));
        return dtoPage;
    }

    @Override
    public Long createTrack(TrackAdminSaveRequest request) {
        Content content = new Content();
        content.setContentType(6);
        content.setTitle(request.getTitle());
        content.setCoverUrl(request.getCoverUrl());
        content.setStatus(request.getStatus());
        contentMapper.insert(content);

        Music music = new Music();
        music.setId(content.getId());
        music.setAlbum(String.valueOf(request.getAlbumId()));
        music.setArtist(request.getArtistIds() == null ? null : request.getArtistIds().toString());
        music.setDurationSeconds(request.getDurationSeconds());
        music.setStatus(request.getStatus());
        musicMapper.insert(music);

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(6);
        stats.setViewCount(0L);
        contentStatsMapper.insert(stats);
        return content.getId();
    }

    @Override
    public void updateTrack(Long id, TrackAdminSaveRequest request) {
        Content content = contentMapper.selectById(id);
        if (content != null) {
            content.setTitle(request.getTitle());
            content.setCoverUrl(request.getCoverUrl());
            content.setStatus(request.getStatus());
            contentMapper.updateById(content);
        }
        Music music = musicMapper.selectById(id);
        if (music != null) {
            music.setAlbum(String.valueOf(request.getAlbumId()));
            music.setArtist(request.getArtistIds() == null ? null : request.getArtistIds().toString());
            music.setDurationSeconds(request.getDurationSeconds());
            music.setStatus(request.getStatus());
            musicMapper.updateById(music);
        }
    }

    @Override
    public void deleteTrack(Long id) {
        Content content = contentMapper.selectById(id);
        if (content != null) {
            content.setIsDeleted(1);
            contentMapper.updateById(content);
        }
        Music music = musicMapper.selectById(id);
        if (music != null) {
            music.setIsDeleted(1);
            musicMapper.updateById(music);
        }
        List<MusicSource> sources = musicSourceMapper.selectList(new QueryWrapper<MusicSource>().eq("music_id", id));
        for (MusicSource source : sources) {
            source.setStatus(0);
            musicSourceMapper.updateById(source);
        }
    }

    @Override
    public void deleteTracksBatch(List<Long> ids) {
        if (ids == null) {
            return;
        }
        ids.forEach(this::deleteTrack);
    }

    @Override
    public List<MusicSourceDto> uploadMasterAndTranscode(Long musicId, MultipartFile file, AudioQualityLevel masterLevel) {
        if (file == null || file.isEmpty()) {
            return Collections.emptyList();
        }
        AudioQualityLevel resolvedLevel = masterLevel == null ? AudioQualityLevel.STANDARD : masterLevel;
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
            List<MusicSource> sources = audioTranscodeService.generateSources(musicId, temp, resolvedLevel);
            return sources.stream().map(s -> MusicSourceDto.builder()
                    .id(s.getId())
                    .qualityLevel(s.getQualityLevel())
                    .codec(s.getCodec())
                    .bitrateKbps(s.getBitrateKbps())
                    .sampleRate(s.getSampleRate())
                    .bitDepth(s.getBitDepth())
                    .durationSeconds(s.getDurationSeconds())
                    .url(s.getUrl())
                    .build()).collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            if (temp != null && temp.exists()) {
                temp.delete();
            }
        }
    }

    @Override
    public Page<PlaylistAdminDto> pagePlaylists(PlaylistAdminQuery query) {
        Page<Playlist> page = new Page<>(query.getPageNo() == null ? 1 : query.getPageNo(), query.getPageSize() == null ? 10 : query.getPageSize());
        Page<Playlist> result = playlistMapper.selectPage(page, new QueryWrapper<Playlist>());
        Page<PlaylistAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream().map(this::toPlaylistAdmin).collect(Collectors.toList()));
        return dtoPage;
    }

    @Override
    public Long createPlaylist(PlaylistAdminSaveRequest request) {
        Playlist playlist = new Playlist();
        playlist.setTitle(request.getTitle());
        playlist.setCoverUrl(request.getCoverUrl());
        playlist.setDescription(request.getDescription());
        playlist.setTagText(request.getTags() == null ? null : String.join(",", request.getTags()));
        playlist.setStatus(request.getStatus());
        playlist.setType(request.getType());
        playlist.setIsPublic(Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
        playlistMapper.insert(playlist);
        return playlist.getId();
    }

    @Override
    public void updatePlaylist(Long id, PlaylistAdminSaveRequest request) {
        Playlist playlist = playlistMapper.selectById(id);
        if (playlist != null) {
            playlist.setTitle(request.getTitle());
            playlist.setCoverUrl(request.getCoverUrl());
            playlist.setDescription(request.getDescription());
            playlist.setTagText(request.getTags() == null ? null : String.join(",", request.getTags()));
            playlist.setStatus(request.getStatus());
            playlist.setType(request.getType());
            playlist.setIsPublic(Boolean.TRUE.equals(request.getIsPublic()) ? 1 : 0);
            playlistMapper.updateById(playlist);
        }
    }

    @Override
    public void deletePlaylist(Long id) {
        Playlist playlist = playlistMapper.selectById(id);
        if (playlist != null) {
            playlist.setIsDeleted(1);
            playlistMapper.updateById(playlist);
        }
    }

    @Override
    public void savePlaylistTracks(Long playlistId, List<PlaylistTrackSaveItem> items) {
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
        Page<Album> page = new Page<>(query.getPageNo() == null ? 1 : query.getPageNo(), query.getPageSize() == null ? 10 : query.getPageSize());
        Page<Album> result = albumMapper.selectPage(page, new QueryWrapper<Album>());
        Page<AlbumAdminDto> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(result.getRecords().stream().map(this::toAlbumAdmin).collect(Collectors.toList()));
        return dtoPage;
    }

    @Override
    public Long createAlbum(AlbumAdminSaveRequest request) {
        Album album = new Album();
        album.setTitle(request.getTitle());
        album.setCoverUrl(request.getCoverUrl());
        album.setArtistName(request.getArtistName());
        album.setDescription(request.getDescription());
        album.setRegion(request.getRegion());
        album.setLabel(request.getLabel());
        album.setStatus(request.getStatus() == null ? 0 : request.getStatus());
        albumMapper.insert(album);
        return album.getId();
    }

    @Override
    public void updateAlbum(Long id, AlbumAdminSaveRequest request) {
        Album album = albumMapper.selectById(id);
        if (album != null) {
            album.setTitle(request.getTitle());
            album.setCoverUrl(request.getCoverUrl());
            album.setArtistName(request.getArtistName());
            album.setDescription(request.getDescription());
            album.setRegion(request.getRegion());
            album.setLabel(request.getLabel());
            album.setStatus(request.getStatus() == null ? album.getStatus() : request.getStatus());
            albumMapper.updateById(album);
        }
    }

    @Override
    public void deleteAlbum(Long id) {
        Album album = albumMapper.selectById(id);
        if (album != null) {
            album.setIsDeleted(1);
            albumMapper.updateById(album);
        }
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
            ext = "jpg";
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            String relativePath = localStorageService.save(file, "music/covers", fileName);
            return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
        } catch (IOException e) {
            throw new IllegalArgumentException("保存封面失败");
        }
    }

    private TrackAdminDto toTrackAdmin(Music music) {
        TrackAdminDto dto = new TrackAdminDto();
        dto.setContentId(music.getId());
        dto.setTitle(music.getAlbum());
        dto.setArtistNames(music.getArtist());
        dto.setDurationSeconds(music.getDurationSeconds());
        dto.setStatus(music.getStatus());
        return dto;
    }

    private PlaylistAdminDto toPlaylistAdmin(Playlist playlist) {
        PlaylistAdminDto dto = new PlaylistAdminDto();
        dto.setId(playlist.getId());
        dto.setTitle(playlist.getTitle());
        dto.setCoverUrl(playlist.getCoverUrl());
        dto.setDescription(playlist.getDescription());
        dto.setTrackCount(null);
        dto.setStatus(playlist.getStatus());
        dto.setIsPublic(playlist.getIsPublic() != null && playlist.getIsPublic() == 1);
        return dto;
    }

    private AlbumAdminDto toAlbumAdmin(Album album) {
        AlbumAdminDto dto = new AlbumAdminDto();
        dto.setId(album.getId());
        dto.setTitle(album.getTitle());
        dto.setCoverUrl(album.getCoverUrl());
        dto.setArtistName(album.getArtistName());
        dto.setStatus(album.getStatus());
        return dto;
    }
}
