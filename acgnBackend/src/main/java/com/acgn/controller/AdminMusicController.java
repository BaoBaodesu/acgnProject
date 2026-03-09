package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.music.AlbumAdminDto;
import com.acgn.dto.music.AlbumAdminQuery;
import com.acgn.dto.music.AlbumAdminSaveRequest;
import com.acgn.dto.common.IdListStringRequest;
import com.acgn.dto.music.ArtistAdminDto;
import com.acgn.dto.music.ArtistAdminQuery;
import com.acgn.dto.music.ArtistAdminSaveRequest;
import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.dto.music.PlaylistAdminSaveRequest;
import com.acgn.dto.music.PlaylistTrackSaveItem;
import com.acgn.dto.music.TrackAdminDto;
import com.acgn.dto.music.TrackAdminQuery;
import com.acgn.dto.music.TrackAdminSaveRequest;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.service.music.MusicAdminService;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.util.IdParseUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/admin/music")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminMusicController {
    private static final int UPLOAD_TASK_THREADS = 2;
    private static final int UPLOAD_TASK_QUEUE_CAPACITY = 16;
    private static final int UPLOAD_TASK_MAX_HISTORY = 200;
    private static final Duration UPLOAD_TASK_TTL = Duration.ofHours(6);

    private final MusicAdminService musicAdminService;
    private final com.acgn.service.content.ContentRelationService contentRelationService;
    private final ConcurrentMap<String, TrackUploadTask> uploadTasks = new ConcurrentHashMap<>();
    private final ExecutorService uploadTaskExecutor = new ThreadPoolExecutor(
            UPLOAD_TASK_THREADS,
            UPLOAD_TASK_THREADS,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(UPLOAD_TASK_QUEUE_CAPACITY),
            runnable -> {
                Thread thread = new Thread(runnable);
                thread.setName("music-upload-" + UUID.randomUUID());
                thread.setDaemon(true);
                return thread;
            },
            new ThreadPoolExecutor.AbortPolicy()
    );

    @GetMapping("/tracks")
    public CustomResponse<Page<TrackAdminDto>> pageTracks(TrackAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageTracks(query));
    }

    @PostMapping("/tracks")
    public CustomResponse<Long> createTrack(@RequestBody @Validated TrackAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createTrack(request));
    }

    @PutMapping("/tracks/{id:\\d+}")
    public CustomResponse<Void> updateTrack(@PathVariable Long id, @RequestBody @Validated TrackAdminSaveRequest request) {
        musicAdminService.updateTrack(id, request);
        return CustomResponse.success();
    }

    @PutMapping("/tracks/{id:\\d+}/artists")
    public CustomResponse<Void> setTrackArtists(@PathVariable Long id, @RequestBody List<String> artistIdStrs) {
        List<Long> artistIds = IdParseUtils.toLongList(artistIdStrs != null ? artistIdStrs : Collections.emptyList());
        musicAdminService.setTrackArtists(id, artistIds);
        return CustomResponse.success();
    }

    @GetMapping("/tracks/{id:\\d+}/artists")
    public CustomResponse<List<ArtistDto>> getTrackArtists(@PathVariable Long id) {
        return CustomResponse.success(musicAdminService.getTrackArtists(id));
    }

    @DeleteMapping("/tracks/{id:\\d+}")
    public CustomResponse<Void> deleteTrack(@PathVariable Long id) {
        boolean deleted = musicAdminService.deleteTrack(id);
        if (!deleted) {
            throw new IllegalArgumentException("Delete failed: track not found");
        }
        return CustomResponse.success();
    }

    @DeleteMapping("/tracks")
    public CustomResponse<Void> deleteTracksBatch(@RequestBody IdListStringRequest body) {
        boolean deleted = musicAdminService.deleteTracksBatch(IdParseUtils.toLongList(body.getIds()));
        if (!deleted) {
            throw new IllegalArgumentException("Delete failed: track not found");
        }
        return CustomResponse.success();
    }

    @PostMapping("/tracks/{id:\\d+}/sources")
    public CustomResponse<TrackUploadTaskResponse> uploadMaster(@PathVariable Long id,
                                                                @RequestPart("file") MultipartFile file,
                                                                @RequestParam(value = "masterLevel", required = false) Integer masterLevelCode) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("Uploaded file is empty");
        }
        cleanupUploadTasks();
        if (processingTaskCount() >= UPLOAD_TASK_THREADS + UPLOAD_TASK_QUEUE_CAPACITY) {
            return CustomResponse.error("Too many upload tasks, please try later");
        }
        AudioQualityLevel level = null;
        if (masterLevelCode != null) {
            try {
                level = AudioQualityLevel.fromCode(masterLevelCode);
            } catch (IllegalArgumentException ignored) {
                level = null;
            }
        }
        Path tempFile;
        try {
            tempFile = Files.createTempFile("music-upload-", ".upload");
            file.transferTo(tempFile.toFile());
        } catch (IOException ex) {
            return CustomResponse.error("Failed to start upload task: " + ex.getMessage());
        }

        String taskId = UUID.randomUUID().toString();
        TrackUploadTask task = TrackUploadTask.processing(taskId, id);
        uploadTasks.put(taskId, task);
        final AudioQualityLevel taskLevel = level;
        final String originalFilename = file.getOriginalFilename();
        final String contentType = file.getContentType();
        try {
            uploadTaskExecutor.execute(() -> runUploadTask(taskId, id, originalFilename, contentType, tempFile, taskLevel));
        } catch (RejectedExecutionException ex) {
            uploadTasks.remove(taskId);
            deleteQuietly(tempFile);
            return CustomResponse.error("Too many upload tasks, please try later");
        }
        return CustomResponse.success(new TrackUploadTaskResponse(taskId, UploadStatus.PROCESSING, null));
    }

    @GetMapping("/uploads/{taskId}")
    public CustomResponse<TrackUploadTaskStatusResponse> getUploadTaskStatus(@PathVariable String taskId) {
        cleanupUploadTasks();
        TrackUploadTask task = uploadTasks.get(taskId);
        if (task == null) {
            return CustomResponse.error("Task not found");
        }
        TrackUploadTaskStatusResponse response = new TrackUploadTaskStatusResponse();
        response.setTaskId(task.getTaskId());
        response.setTrackId(task.getTrackId());
        response.setStatus(task.getStatus());
        response.setProgress(task.getProgress());
        response.setSources(task.getSources());
        response.setError(task.getError());
        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());
        return CustomResponse.success(response);
    }

    @PostMapping(value = "/tracks/{id:\\d+}/lyrics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadTrackLyrics(@PathVariable Long id,
                                                    @RequestPart("file") MultipartFile file) {
        String filename = musicAdminService.uploadTrackLyrics(id, file);
        return CustomResponse.success(filename);
    }

    @GetMapping("/playlists")
    public CustomResponse<Page<PlaylistAdminDto>> pagePlaylists(PlaylistAdminQuery query) {
        return CustomResponse.success(musicAdminService.pagePlaylists(query));
    }

    @PostMapping("/playlists")
    public CustomResponse<Long> createPlaylist(@RequestBody @Validated PlaylistAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createPlaylist(request));
    }

    @PutMapping("/playlists/{id:\\d+}")
    public CustomResponse<Void> updatePlaylist(@PathVariable Long id, @RequestBody @Validated PlaylistAdminSaveRequest request) {
        musicAdminService.updatePlaylist(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/playlists/{id:\\d+}")
    public CustomResponse<Void> deletePlaylist(@PathVariable Long id) {
        boolean ok = musicAdminService.deletePlaylist(id);
        if (!ok) {
            throw new IllegalArgumentException("Delete failed: playlist not found");
        }
        return CustomResponse.success();
    }

    @PutMapping("/playlists/{id:\\d+}/tracks")
    public CustomResponse<Void> savePlaylistTracks(@PathVariable Long id, @RequestBody List<PlaylistTrackSaveItem> items) {
        musicAdminService.savePlaylistTracks(id, items);
        return CustomResponse.success();
    }

    @GetMapping({"/albums", "/albums/page"})
    public CustomResponse<Page<AlbumAdminDto>> pageAlbums(AlbumAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageAlbums(query));
    }

    @GetMapping("/artists")
    public CustomResponse<Page<ArtistAdminDto>> pageArtists(ArtistAdminQuery query) {
        return CustomResponse.success(musicAdminService.pageArtists(query));
    }

    @PostMapping("/artists")
    public CustomResponse<Long> createArtist(@RequestBody @Validated ArtistAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createArtist(request));
    }

    @PutMapping("/artists/{id:\\d+}")
    public CustomResponse<Void> updateArtist(@PathVariable Long id, @RequestBody @Validated ArtistAdminSaveRequest request) {
        musicAdminService.updateArtist(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/artists/{id:\\d+}")
    public CustomResponse<Void> deleteArtist(@PathVariable Long id) {
        boolean ok = musicAdminService.deleteArtist(id);
        if (!ok) {
            throw new IllegalArgumentException("Delete failed: artist not found");
        }
        return CustomResponse.success();
    }

    @PostMapping("/albums")
    public CustomResponse<Long> createAlbum(@RequestBody @Validated AlbumAdminSaveRequest request) {
        return CustomResponse.success(musicAdminService.createAlbum(request));
    }

    @PutMapping("/albums/{id:\\d+}")
    public CustomResponse<Void> updateAlbum(@PathVariable Long id, @RequestBody @Validated AlbumAdminSaveRequest request) {
        musicAdminService.updateAlbum(id, request);
        return CustomResponse.success();
    }

    @DeleteMapping("/albums/{id:\\d+}")
    public CustomResponse<Void> deleteAlbum(@PathVariable Long id) {
        boolean ok = musicAdminService.deleteAlbum(id);
        if (!ok) {
            throw new IllegalArgumentException("Delete failed: album not found");
        }
        return CustomResponse.success();
    }

    @GetMapping("/albums/featured")
    public CustomResponse<java.util.List<AlbumAdminDto>> listFeaturedAlbumsForDiscover() {
        return CustomResponse.success(musicAdminService.listFeaturedAlbumsForDiscover());
    }

    @PostMapping(value = "/cover/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadMusicCover(@RequestPart("file") MultipartFile file) {
        return CustomResponse.success(musicAdminService.uploadCover(file));
    }

    @PostMapping(value = "/artists/avatar/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<String> uploadArtistAvatar(@RequestParam("artistId") Long artistId,
                                                     @RequestPart("file") MultipartFile file) {
        return CustomResponse.success(musicAdminService.uploadArtistAvatar(artistId, file));
    }

    @GetMapping("/albums/{id:\\d+}/tracks")
    public CustomResponse<List<TrackDto>> getAlbumTracks(@PathVariable Long id) {
        return CustomResponse.success(musicAdminService.getAlbumTracks(id));
    }

    @PutMapping("/albums/{id:\\d+}/tracks")
    public CustomResponse<Void> updateAlbumTracks(@PathVariable Long id, @RequestBody IdListStringRequest req) {
        List<Long> trackIds = IdParseUtils.toLongList(req.getIds());
        musicAdminService.updateAlbumTracks(id, trackIds);
        return CustomResponse.success();
    }

    @PutMapping("/albums/{id:\\d+}/tracks/order")
    public CustomResponse<Void> updateAlbumTrackOrder(@PathVariable Long id, @RequestBody List<String> trackIdStrs) {
        List<Long> trackIds = IdParseUtils.toLongList(trackIdStrs != null ? trackIdStrs : Collections.emptyList());
        musicAdminService.updateAlbumTrackOrder(id, trackIds);
        return CustomResponse.success();
    }

    @DeleteMapping("/albums/{albumId:\\d+}/tracks/{trackId:\\d+}")
    public CustomResponse<Void> removeAlbumTrack(@PathVariable Long albumId, @PathVariable Long trackId) {
        musicAdminService.removeAlbumTrack(albumId, trackId);
        return CustomResponse.success();
    }

    @GetMapping("/tracks/{trackId:\\d+}/sources")
    public CustomResponse<List<MusicSourceDto>> getTrackSources(@PathVariable Long trackId) {
        return CustomResponse.success(musicAdminService.getTrackSources(trackId));
    }

    @DeleteMapping("/sources/{sourceId:\\d+}")
    public CustomResponse<Void> deleteTrackSource(@PathVariable Long sourceId) {
        musicAdminService.deleteTrackSource(sourceId);
        return CustomResponse.success();
    }

    @PutMapping("/tracks/{trackId:\\d+}/sources/{sourceId:\\d+}/primary")
    public CustomResponse<Void> setTrackPrimarySource(@PathVariable Long trackId, @PathVariable Long sourceId) {
        musicAdminService.setTrackPrimarySource(trackId, sourceId);
        return CustomResponse.success();
    }

    // =================== album related artists ===================

    @GetMapping("/album/{albumId:\\d+}/artists")
    public CustomResponse<List<java.util.Map<String, Object>>> getAlbumRelatedArtists(@PathVariable Long albumId) {
        return CustomResponse.success(contentRelationService.getRelatedArtists(albumId));
    }

    @PostMapping("/album/{albumId:\\d+}/artist")
    public CustomResponse<Void> addAlbumRelatedArtist(@PathVariable Long albumId,
                                                      @RequestParam Long personId) {
        contentRelationService.addRelatedArtist(albumId, personId);
        return CustomResponse.success();
    }

    @DeleteMapping("/album/{albumId:\\d+}/artist/{personId:\\d+}")
    public CustomResponse<Void> removeAlbumRelatedArtist(@PathVariable Long albumId,
                                                         @PathVariable Long personId) {
        contentRelationService.removeRelatedArtist(albumId, personId);
        return CustomResponse.success();
    }

    @PreDestroy
    public void shutdownUploadExecutor() {
        uploadTaskExecutor.shutdown();
    }

    private void runUploadTask(String taskId,
                               Long trackId,
                               String originalFilename,
                               String contentType,
                               Path tempFile,
                               AudioQualityLevel level) {
        TrackUploadTask task = uploadTasks.get(taskId);
        if (task == null) {
            deleteQuietly(tempFile);
            return;
        }
        try {
            task.setProgress(15);
            MultipartFile file = new PathMultipartFile(originalFilename, contentType, tempFile);
            task.setProgress(35);
            List<MusicSourceDto> sources = musicAdminService.uploadMasterAndTranscode(trackId, file, level);
            task.complete(sources);
        } catch (Exception ex) {
            String error = ex.getMessage();
            if (error == null || error.trim().isEmpty()) {
                error = "Audio upload failed";
            }
            task.fail(error);
        } finally {
            deleteQuietly(tempFile);
            cleanupUploadTasks();
        }
    }

    private void cleanupUploadTasks() {
        Instant expireAt = Instant.now().minus(UPLOAD_TASK_TTL);
        uploadTasks.entrySet().removeIf(entry -> {
            TrackUploadTask task = entry.getValue();
            if (task == null) {
                return true;
            }
            if (task.getStatus() == UploadStatus.PROCESSING || task.getStatus() == UploadStatus.QUEUED) {
                return false;
            }
            Instant updatedAt = task.getUpdatedAt();
            return updatedAt != null && updatedAt.isBefore(expireAt);
        });

        int overflow = uploadTasks.size() - UPLOAD_TASK_MAX_HISTORY;
        if (overflow <= 0) {
            return;
        }
        uploadTasks.values().stream()
                .filter(task -> task.getStatus() != UploadStatus.PROCESSING && task.getStatus() != UploadStatus.QUEUED)
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() == null ? Instant.EPOCH : a.getUpdatedAt();
                    Instant tb = b.getUpdatedAt() == null ? Instant.EPOCH : b.getUpdatedAt();
                    return ta.compareTo(tb);
                })
                .limit(overflow)
                .forEach(task -> uploadTasks.remove(task.getTaskId()));
    }

    private long processingTaskCount() {
        return uploadTasks.values().stream()
                .filter(task -> task.getStatus() == UploadStatus.PROCESSING || task.getStatus() == UploadStatus.QUEUED)
                .count();
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignore) {
        }
    }

    @Data
    public static class TrackUploadTaskResponse {
        private final String taskId;
        private final UploadStatus status;
        private final String message;
    }

    @Data
    public static class TrackUploadTaskStatusResponse {
        private String taskId;
        private Long trackId;
        private UploadStatus status;
        private Integer progress;
        private List<MusicSourceDto> sources;
        private String error;
        private Instant createdAt;
        private Instant updatedAt;
    }

    private static class TrackUploadTask {
        private final String taskId;
        private final Long trackId;
        private volatile UploadStatus status;
        private volatile Integer progress;
        private volatile List<MusicSourceDto> sources;
        private volatile String error;
        private volatile Instant createdAt;
        private volatile Instant updatedAt;

        private TrackUploadTask(String taskId, Long trackId, UploadStatus status) {
            this.taskId = taskId;
            this.trackId = trackId;
            this.status = status;
            this.progress = 5;
            Instant now = Instant.now();
            this.createdAt = now;
            this.updatedAt = now;
        }

        public static TrackUploadTask processing(String taskId, Long trackId) {
            return new TrackUploadTask(taskId, trackId, UploadStatus.PROCESSING);
        }

        public void setProgress(int progress) {
            this.progress = Math.max(0, Math.min(99, progress));
            this.updatedAt = Instant.now();
        }

        public void complete(List<MusicSourceDto> sources) {
            this.sources = sources;
            this.progress = 100;
            this.status = UploadStatus.COMPLETED;
            this.updatedAt = Instant.now();
        }

        public void fail(String error) {
            this.error = error;
            this.status = UploadStatus.FAILED;
            this.progress = 0;
            this.updatedAt = Instant.now();
        }

        public String getTaskId() {
            return taskId;
        }

        public Long getTrackId() {
            return trackId;
        }

        public UploadStatus getStatus() {
            return status;
        }

        public Integer getProgress() {
            return progress;
        }

        public List<MusicSourceDto> getSources() {
            return sources;
        }

        public String getError() {
            return error;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Instant getUpdatedAt() {
            return updatedAt;
        }
    }

    private static class PathMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final String contentType;
        private final Path path;

        private PathMultipartFile(String originalFilename, String contentType, Path path) {
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.path = path;
        }

        @Override
        public String getName() {
            return "file";
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return getSize() <= 0;
        }

        @Override
        public long getSize() {
            try {
                return Files.size(path);
            } catch (IOException ex) {
                return 0L;
            }
        }

        @Override
        public byte[] getBytes() throws IOException {
            return Files.readAllBytes(path);
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return Files.newInputStream(path);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            Files.copy(path, dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

