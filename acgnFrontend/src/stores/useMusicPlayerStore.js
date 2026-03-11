import { defineStore } from 'pinia';
import { fetchMyPlaylists, fetchTrackDetail, fetchMusicLibrary } from '@/api/musicApi';
import { recordHistory } from '@/api/historyApi';
import { isTokenValid } from '@/js/auth';

const resolveAudioUrl = (url) => {
    if (!url) return '';
    if (/^https?:\/\//i.test(url)) return url;
    const base = import.meta.env?.VITE_API_BASE_URL || '';
    const trimmedBase = base.replace(/\/$/, '');
    const normalizedUrl = url.startsWith('/') ? url : `/${url}`;
    return trimmedBase ? `${trimmedBase}${normalizedUrl}` : normalizedUrl;
};

const pickBestSource = (sources, preferredQualityLevel = null) => {
  if (!Array.isArray(sources) || sources.length === 0) return '';
  const withUrl = sources.filter((item) => item && item.url);
  if (!withUrl.length) return '';

  // 1) 用户显式选择的音质优先
  if (preferredQualityLevel != null) {
    const preferred = withUrl.find((item) => item.qualityLevel === preferredQualityLevel);
    if (preferred?.url) return preferred.url;
  }

  // 2) 后台设置的主音源优先（忽略质量等级）
  const primary = withUrl.find((item) => item.isPrimary === 1 || item.isPrimary === true);
  if (primary?.url) return primary.url;

  // 3) 无主音源时，优先选择无损 FLAC（qualityLevel >= 3）
  const flacCandidate = withUrl.find((item) => {
    const fmt = String(item.format || '').toLowerCase();
    const level = item.qualityLevel != null ? item.qualityLevel : 0;
    return fmt === 'flac' && level >= 3;
  });
  if (flacCandidate?.url) return flacCandidate.url;

  // 4) 其余情况按质量等级从高到低选择（高品质 > 标准 > 其他）
  const sorted = [...withUrl].sort((a, b) => {
    const qa = a.qualityLevel != null ? a.qualityLevel : 0;
    const qb = b.qualityLevel != null ? b.qualityLevel : 0;
    return qb - qa;
  });
  return sorted[0]?.url || '';
};

const pickDurationFromSources = (sources) => {
    if (!Array.isArray(sources) || sources.length === 0) return null;
    const candidate = sources.find((item) => item?.durationSeconds != null);
    return candidate?.durationSeconds ?? null;
};

/**
 * 判断曲目是否有可播放媒资（无媒资的曲目不应进入待播清单或下一首播放）
 * 后端对无媒资曲目需返回 hasSource === false；未返回或为 true 时视为有媒资或待解析
 * @param {Track} track
 * @returns {boolean}
 */
const trackHasMedia = (track) => {
    if (!track) return false;
    if (track.hasSource === false) return false;
    return true;
};

let audioInstance = null;
const ensureAudio = (store) => {
    if (audioInstance) return;
    audioInstance = new Audio();
    audioInstance.preload = 'metadata';
    audioInstance.addEventListener('loadedmetadata', () => {
        store.duration = audioInstance.duration || store.duration;
    });
    audioInstance.addEventListener('timeupdate', () => {
        store.currentTime = audioInstance.currentTime || 0;
        store.duration = audioInstance.duration || store.duration;
    });
    audioInstance.addEventListener('ended', () => {
        store.handleTrackEnded();
    });
    audioInstance.addEventListener('play', () => {
        store.isPlaying = true;
    });
    audioInstance.addEventListener('pause', () => {
        store.isPlaying = false;
    });
    audioInstance.addEventListener('error', () => {
        store.isPlaying = false;
    });
};

/**
 * @typedef {Object} Track
 * @property {string|number} id - 唯一标识
 * @property {string} title - 歌曲标题
 * @property {string} artistName - 艺人名
 * @property {string} albumName - 专辑名
 * @property {string} coverUrl - 封面图片链接
 * @property {number} duration - 时长(秒)
 * @property {string} audioUrl - 音频文件链接
 */

export const useMusicPlayerStore = defineStore('musicPlayer', {
    state: () => ({
        /** @type {Track|null} 当前播放的歌曲 */
        currentTrack: null,

        /** @type {Track[]} 播放队列 */
        queue: [],

        /** @type {Track[]} 历史播放记录 */
        history: [],

        /** @type {boolean} 是否正在播放 */
        isPlaying: false,

        /** @type {'sequence' | 'loop' | 'repeat-one' | 'shuffle'} 播放模式: 顺序 | 列表循环 | 单曲循环 | 随机 */
        playMode: 'sequence',

        /** @type {number} 当前播放进度(秒) */
        currentTime: 0,

        /** @type {number} 总时长(秒) */
        duration: 0,

        /** @type {number} 音量 0.0 ~ 1.0 */
        volume: 0.8,

        /** @type {boolean} 是否打开右侧播放队列面板 */
        isQueuePanelOpen: false,

        /** @type {boolean} 全屏播放器是否打开 */
        isFullscreenPlayerOpen: false,

        /** @type {number|null} 偏好的音质等级 */
        preferredQualityLevel: null,

        playlists: [],

        playContext: null,

        userLibrary: {
            albumCount: 0,
            songCount: 0,
            artistCount: 0,
            loaded: false
        }
    }),

    actions: {
        ensureLoginForPlayback() {
            const loggedIn = isTokenValid();
            if (loggedIn) return true;
            this.isPlaying = false;
            if (audioInstance && !audioInstance.paused) {
                audioInstance.pause();
            }
            return false;
        },
        async loadPlaylists() {
            try {
                const response = await fetchMyPlaylists();
                const data = response?.data ?? response;
                const records = data?.records || data?.items || data?.list || data || [];
                this.playlists = Array.isArray(records)
                    ? records.map((item) => ({
                        id: item.id ?? item.playlistId,
                        title: item.title ?? item.name ?? '未命名歌单',
                        name: item.title ?? item.name ?? '未命名歌单',
                        type: item.type ?? item.playlistType,
                        coverUrl: item.coverUrl,
                        description: item.description,
                        shortName: item.shortName ?? item.short_name ?? undefined
                    }))
                    : [];
            } catch (error) {
                this.playlists = [];
            }
        },
        async loadUserLibrarySummary() {
            try {
                const response = await fetchMusicLibrary();
                const data = response?.data?.data ?? response?.data ?? response;
                this.userLibrary = {
                    albumCount: (data?.albums || []).length,
                    songCount: (data?.tracks || data?.recentTracks || []).length,
                    artistCount: (data?.artists || []).length,
                    loaded: true
                };
            } catch (error) {
                this.userLibrary = { albumCount: 0, songCount: 0, artistCount: 0, loaded: true };
            }
        },
        /**
         * 播放指定歌曲
         * @param {Track} track - 要播放的歌曲
         * @param {Track[]} [newQueue] - 可选：替换新的播放队列
         */
        async play(track, newQueue = null) {
            if (!track) return;
            if (!this.ensureLoginForPlayback()) return;
            ensureAudio(this);

            const normalizedTrack = { ...track, id: track.id ?? track.contentId };

            // 如果有正在播放的歌曲，将其加入历史记录 (去重，避免连续重复)
            if (this.currentTrack && this.currentTrack.id !== normalizedTrack.id) {
                this.history.unshift({ track: this.currentTrack, playedAt: Date.now() });
                // 限制历史记录长度，比如保留最近50首
                if (this.history.length > 50) this.history.pop();
            }

            const resolvedTrack = { ...normalizedTrack };
            if (!resolvedTrack.audioUrl) {
                resolvedTrack.audioUrl = pickBestSource(track.sources, this.preferredQualityLevel);
            }
            resolvedTrack.duration = resolvedTrack.duration ?? pickDurationFromSources(track.sources);
            if (!resolvedTrack.audioUrl) {
                const trackId = normalizedTrack.contentId ?? normalizedTrack.id;
                if (trackId != null) {
                    try {
                        const detail = await fetchTrackDetail(trackId);
                        const data = detail?.data ?? detail;
                        resolvedTrack.sources = data?.sources || resolvedTrack.sources;
                        resolvedTrack.audioUrl = pickBestSource(data?.sources, this.preferredQualityLevel);
                        resolvedTrack.duration = resolvedTrack.duration ?? data?.durationSeconds ?? pickDurationFromSources(data?.sources);
                        resolvedTrack.title = resolvedTrack.title ?? data?.title;
                        resolvedTrack.artistName = resolvedTrack.artistName ?? data?.primaryArtistName;
                        resolvedTrack.primaryArtistId = resolvedTrack.primaryArtistId ?? data?.primaryArtistId ?? data?.artistId;
                        resolvedTrack.albumName = resolvedTrack.albumName ?? data?.albumTitle;
                        resolvedTrack.albumId = resolvedTrack.albumId ?? data?.albumId;
                        resolvedTrack.coverUrl = resolvedTrack.coverUrl ?? data?.coverUrl;
                    } catch (error) {
                        // ignore fetch errors
                    }
                }
            }

            this.currentTrack = resolvedTrack;
            this.isPlaying = true;

            // 记录专辑播放到历史页（仅登录且存在专辑对应的 contentId 时）
            const contentId = resolvedTrack.albumContentId ?? resolvedTrack.albumId;
            if (isTokenValid() && contentId != null) {
                try {
                    recordHistory({
                        contentId,
                        contentType: 7,
                        progressValue: 0,
                        extra: {
                            title: resolvedTrack.albumName || resolvedTrack.title || '',
                            coverUrl: resolvedTrack.coverUrl || ''
                        }
                    }).catch(() => {});
                } catch (e) {}
            }

            // 重置进度
            this.currentTime = 0;
            this.duration = resolvedTrack.duration || resolvedTrack.durationSeconds || 0;

            const audioUrl = resolveAudioUrl(resolvedTrack.audioUrl);
            if (audioUrl) {
                audioInstance.src = audioUrl;
                audioInstance.currentTime = 0;
                audioInstance.volume = this.volume;
                audioInstance.play().catch(() => {
                    this.isPlaying = false;
                });
            } else {
                this.isPlaying = false;
            }

            // 如果传入了新队列，则替换（仅保留有媒资的曲目）
            if (newQueue && Array.isArray(newQueue)) {
                const withMedia = newQueue
                    .filter(trackHasMedia)
                    .map((item) => ({ ...item, id: item.id ?? item.contentId }));
                this.queue = withMedia;
                // 若当前要播的曲目无媒资，改为播队列中第一首有媒资的
                if (this.queue.length && !trackHasMedia(normalizedTrack)) {
                    return this.play(this.queue[0], this.queue);
                }
            } else {
                // 如果当前队列里没有这首歌，且没传新队列，则添加到队列末尾（仅当有媒资时）
                const exists = this.queue.some(t => t.id === resolvedTrack.id);
                const hasMedia = resolvedTrack.audioUrl || (Array.isArray(resolvedTrack.sources) && resolvedTrack.sources.some((s) => s?.url));
                if (!exists && hasMedia) {
                    this.queue.push(resolvedTrack);
                }
            }
        },


        async playQueue(tracks, startIndex = 0, context = null) {
            if (!this.ensureLoginForPlayback()) return;
            const normalizedQueue = Array.isArray(tracks)
                ? tracks.map((item) => ({ ...item, id: item?.id ?? item?.contentId }))
                : [];
            // 仅保留有媒资的曲目进入待播清单
            this.queue = normalizedQueue.filter(trackHasMedia);
            this.playContext = context;

            if (!this.queue.length) {
                this.currentTrack = null;
                this.isPlaying = false;
                return;
            }

            const origIdx = Math.max(0, Math.min(startIndex, normalizedQueue.length - 1));
            const origTrack = normalizedQueue[origIdx];
            let idx = this.queue.findIndex((t) => (t.id ?? t.contentId) === (origTrack?.id ?? origTrack?.contentId));
            if (idx < 0) idx = 0;
            const track = this.queue[idx];

            if (typeof this.playTrack === 'function') {
                await this.playTrack(track);
                return;
            }
            if (typeof this.playAt === 'function') {
                await this.playAt(idx);
                return;
            }
            if (typeof this.setCurrentTrack === 'function') {
                this.setCurrentTrack(track);
                if (typeof this.play === 'function') {
                    await this.play();
                }
                return;
            }
            if (typeof this.play === 'function') {
                await this.play(track, this.queue);
                return;
            }

            if ('currentTrack' in this) this.currentTrack = track;
            if ('isPlaying' in this) this.isPlaying = true;
        },

        /**
         * 切换音质
         * @param {number|null} level - 音质等级
         */
        setQualityLevel(level) {
            this.preferredQualityLevel = level;
            if (!this.currentTrack) return;
            const sources = this.currentTrack.sources || [];
            const matchedSource = sources.find((item) => item?.qualityLevel === level);
            const nextUrl = matchedSource?.url || pickBestSource(sources, level);
            if (!nextUrl || nextUrl === this.currentTrack.audioUrl) return;
            const nextDuration = matchedSource?.durationSeconds ?? pickDurationFromSources(sources);
            const previousTime = this.currentTime;
            const shouldPlay = this.isPlaying;

            this.currentTrack = { ...this.currentTrack, audioUrl: nextUrl };
            if (nextDuration != null) {
                this.duration = nextDuration;
            }

            ensureAudio(this);
            const resolvedUrl = resolveAudioUrl(nextUrl);
            audioInstance.src = resolvedUrl;
            audioInstance.currentTime = previousTime || 0;
            audioInstance.volume = this.volume;
            if (shouldPlay) {
                audioInstance.play().catch(() => {
                    this.isPlaying = false;
                });
            }
        },

        /**
         * 播放下一首
         * - 随机模式：随机选择一个非当前曲目
         * - 其他模式：从队列中按顺序前进，最后一首手动“下一首”时回到第一首
         */
        playNext() {
            if (!this.ensureLoginForPlayback()) return;
            if (!this.queue.length) return;
            if (!this.currentTrack) {
                this.play(this.queue[0], this.queue);
                return;
            }

            const total = this.queue.length;
            const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
            let nextIndex = 0;

            if (this.playMode === 'shuffle') {
                // 随机模式：随机取一个非当前的索引
                if (total > 1) {
                    const availableIndices = this.queue
                        .map((_, idx) => idx)
                        .filter(idx => idx !== currentIndex && idx >= 0 && idx < total);
                    nextIndex = availableIndices[Math.floor(Math.random() * availableIndices.length)];
                }
            } else {
                // 顺序 / 列表循环 / 单曲循环：手动切歌时统一视为顺序前进，末尾回到第一首
                if (currentIndex < 0) {
                    nextIndex = 0;
                } else {
                    nextIndex = currentIndex + 1;
                    if (nextIndex >= total) {
                        nextIndex = 0;
                    }
                }
            }

            this.play(this.queue[nextIndex], this.queue);
        },

        /**
         * 播放上一首
         */
        playPrev() {
            if (!this.ensureLoginForPlayback()) return;
            if (!this.queue.length) return;
            if (!this.currentTrack) {
                this.play(this.queue[0]);
                return;
            }

            // 如果当前播放超过 3 秒，通常行为是重播当前歌曲
            if (this.currentTime > 3) {
                this.currentTime = 0;
                if (audioInstance) {
                    audioInstance.currentTime = 0;
                }
                return;
            }

            const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
            let prevIndex = 0;

            if (this.playMode === 'shuffle') {
                prevIndex = Math.floor(Math.random() * this.queue.length);
            } else if (this.playMode === 'sequence') {
                prevIndex = currentIndex - 1;
                if (prevIndex < 0) {
                    prevIndex = 0;
                }
            } else {
                prevIndex = currentIndex - 1;
                if (prevIndex < 0) {
                    prevIndex = this.queue.length - 1;
                }
            }

            this.play(this.queue[prevIndex]);
        },

        /**
         * 切换播放/暂停状态
         */
        togglePlay() {
            if (!this.ensureLoginForPlayback()) return;
            ensureAudio(this);
            if (!this.currentTrack && this.queue.length > 0) {
                this.play(this.queue[0]);
            } else if (this.currentTrack && audioInstance) {
                if (audioInstance.paused) {
                    audioInstance.play().catch(() => {
                        this.isPlaying = false;
                    });
                } else {
                    audioInstance.pause();
                }
            }
        },

        /**
         * 暂停当前播放
         */
        pause() {
            if (audioInstance && !audioInstance.paused) {
                audioInstance.pause();
            }
        },

        /**
         * 设置进度 (百分比或具体时间，这里简化为接收具体时间)
         * @param {number} time - 目标时间(秒)
         */
        setProgress(time) {
            this.currentTime = time;
            if (audioInstance) {
                audioInstance.currentTime = time;
            }
        },

        /**
         * 设置音量
         * @param {number} value - 0.0 ~ 1.0
         */
        setVolume(value) {
            // 限制范围
            this.volume = Math.max(0, Math.min(1, value));
            if (audioInstance) {
                audioInstance.volume = this.volume;
            }
        },

        /**
         * 设置播放模式
         * @param {'sequence' | 'loop' | 'repeat-one' | 'shuffle'} mode
         */
        setPlayMode(mode) {
            const allowedModes = ['sequence', 'loop', 'repeat-one', 'shuffle'];
            this.playMode = allowedModes.includes(mode) ? mode : 'sequence';
        },

        /**
         * 添加到队列（仅添加有媒资的曲目）
         * @param {Track | Track[]} trackOrList
         */
        addToQueue(trackOrList) {
            if (Array.isArray(trackOrList)) {
                const normalizedTracks = trackOrList.map(item => ({ ...item, id: item.id ?? item.contentId }));
                const newTracks = normalizedTracks.filter(
                    (newT) => trackHasMedia(newT) && !this.queue.some((existT) => existT.id === newT.id)
                );
                this.queue.push(...newTracks);
            } else {
                const normalizedTrack = { ...trackOrList, id: trackOrList.id ?? trackOrList.contentId };
                if (!trackHasMedia(normalizedTrack)) return;
                if (!this.queue.some((t) => t.id === normalizedTrack.id)) {
                    this.queue.push(normalizedTrack);
                }
            }
        },

        /**
         * 从队列移除
         * @param {string|number} trackId
         */
        removeFromQueue(trackId) {
            this.queue = this.queue.filter(t => t.id !== trackId);
        },

        /**
         * 按索引从队列移除（用于同一首歌可多次加入时的单条移除）
         * @param {number} index
         */
        removeFromQueueByIndex(index) {
            if (index < 0 || index >= this.queue.length) return;
            this.queue.splice(index, 1);
        },

        /**
         * 添加到下一曲播放（仅当曲目有媒资时插入到当前播放的下一首，同一首歌可添加多次）
         * @param {Track} track
         */
        addToNext(track) {
            const normalizedTrack = { ...track, id: track.id ?? track.contentId };
            if (!trackHasMedia(normalizedTrack)) return;
            const currentIndex = this.currentTrack
                ? this.queue.findIndex((t) => t.id != null && String(t.id) === String(this.currentTrack.id))
                : -1;
            const insertIndex = currentIndex < 0 ? 0 : currentIndex + 1;
            this.queue.splice(insertIndex, 0, normalizedTrack);
        },

        /**
         * 清空队列
         */
        clearQueue() {
            this.queue = [];
            // 如果当前在播放，是否停止？通常保留当前歌曲
            // 这里仅清空列表，保留当前歌曲在 state 中，但它不再属于 queue
        },

        /**
         * 清空历史
         */
        clearHistory() {
            this.history = [];
        },

        /**
         * 切换队列面板显示状态
         */
        toggleQueuePanel() {
            this.isQueuePanelOpen = !this.isQueuePanelOpen;
        },

        /**
         * 切换全屏播放器显示状态
         */
        toggleFullscreenPlayer() {
            this.isFullscreenPlayerOpen = !this.isFullscreenPlayerOpen;
        },

        /**
         * 打开全屏播放器
         */
        openFullscreenPlayer() {
            this.isFullscreenPlayerOpen = true;
        },

        /**
         * 关闭全屏播放器
         */
        closeFullscreenPlayer() {
            this.isFullscreenPlayerOpen = false;
        },

        handleTrackEnded() {
            if (!this.ensureLoginForPlayback()) return;
            if (this.playMode === 'repeat-one') {
                // 单曲循环：重播当前歌曲
                if (audioInstance) {
                    audioInstance.currentTime = 0;
                    audioInstance.play().catch(() => {
                        this.isPlaying = false;
                    });
                }
            } else if (this.playMode === 'sequence') {
                // 顺序播放：播放下一首，如果是最后一首则停止
                const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
                if (currentIndex !== -1 && currentIndex < this.queue.length - 1) {
                    this.play(this.queue[currentIndex + 1]);
                } else {
                    this.isPlaying = false;
                    this.currentTime = 0;
                }
            } else if (this.playMode === 'loop') {
                // 列表循环：播完最后一首后从第一首继续
                const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
                if (currentIndex !== -1 && currentIndex < this.queue.length - 1) {
                    this.play(this.queue[currentIndex + 1]);
                } else if (this.queue.length > 0) {
                    this.play(this.queue[0]);
                } else {
                    this.isPlaying = false;
                    this.currentTime = 0;
                }
            } else if (this.playMode === 'shuffle') {
                this.playNext();
            }
        },

    }
});
