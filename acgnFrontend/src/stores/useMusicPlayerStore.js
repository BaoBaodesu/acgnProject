import { defineStore } from 'pinia';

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

        /** @type {'sequence' | 'repeat-one' | 'shuffle'} 播放模式: 顺序 | 单曲循环 | 随机 */
        playMode: 'sequence',

        /** @type {number} 当前播放进度(秒) */
        currentTime: 0,

        /** @type {number} 总时长(秒) */
        duration: 0,

        /** @type {number} 音量 0.0 ~ 1.0 */
        volume: 0.8,

        /** @type {boolean} 是否打开右侧播放队列面板 */
        isQueuePanelOpen: false,

        // 补充：模拟用户歌单数据 (适配 Layout 组件需求)
        playlists: [
            { id: 1, name: '我的最爱', shortName: 'Fav' },
            { id: 2, name: 'ACG燃曲集合', shortName: 'ACG' },
            { id: 3, name: '工作学习 BGM', shortName: 'Work' },
            { id: 4, name: '深夜电台', shortName: 'Radio' }
        ]
    }),

    actions: {
        /**
         * 播放指定歌曲
         * @param {Track} track - 要播放的歌曲
         * @param {Track[]} [newQueue] - 可选：替换新的播放队列
         */
        play(track, newQueue = null) {
            if (!track) return;

            // 如果有正在播放的歌曲，将其加入历史记录 (去重，避免连续重复)
            if (this.currentTrack && this.currentTrack.id !== track.id) {
                this.history.unshift(this.currentTrack);
                // 限制历史记录长度，比如保留最近50首
                if (this.history.length > 50) this.history.pop();
            }

            this.currentTrack = track;
            this.isPlaying = true;

            // 重置进度
            this.currentTime = 0;
            this.duration = track.duration || 0;

            // 如果传入了新队列，则替换
            if (newQueue && Array.isArray(newQueue)) {
                this.queue = [...newQueue];
            } else {
                // 如果当前队列里没有这首歌，且没传新队列，则添加到队列末尾
                // 也可以选择添加到当前播放位置的下一首，这里简单处理为添加到末尾
                const exists = this.queue.some(t => t.id === track.id);
                if (!exists) {
                    this.queue.push(track);
                }
            }
        },

        /**
         * 播放下一首
         */
        playNext() {
            if (!this.queue.length) return;
            if (!this.currentTrack) {
                this.play(this.queue[0]);
                return;
            }

            const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
            let nextIndex = 0;

            if (this.playMode === 'shuffle') {
                // 随机模式：随机取一个非当前的索引
                // 简单实现：完全随机，实际项目中通常会维护一个 shuffle list
                nextIndex = Math.floor(Math.random() * this.queue.length);
            } else {
                // 顺序模式 或 单曲循环模式(手动切歌时通常忽略单曲循环，直接切下一首)
                nextIndex = currentIndex + 1;
                // 列表循环
                if (nextIndex >= this.queue.length) {
                    nextIndex = 0;
                }
            }

            this.play(this.queue[nextIndex]);
        },

        /**
         * 播放上一首
         */
        playPrev() {
            if (!this.queue.length) return;
            if (!this.currentTrack) {
                this.play(this.queue[0]);
                return;
            }

            // 如果当前播放超过 3 秒，通常行为是重播当前曲目
            if (this.currentTime > 3) {
                this.currentTime = 0;
                return;
            }

            const currentIndex = this.queue.findIndex(t => t.id === this.currentTrack?.id);
            let prevIndex = 0;

            if (this.playMode === 'shuffle') {
                prevIndex = Math.floor(Math.random() * this.queue.length);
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
            if (!this.currentTrack && this.queue.length > 0) {
                this.play(this.queue[0]);
            } else if (this.currentTrack) {
                this.isPlaying = !this.isPlaying;
            }
        },

        /**
         * 设置进度 (百分比或具体时间，这里简化为接收具体时间)
         * @param {number} time - 目标时间(秒)
         */
        setProgress(time) {
            this.currentTime = time;
        },

        /**
         * 设置音量
         * @param {number} value - 0.0 ~ 1.0
         */
        setVolume(value) {
            // 限制范围
            this.volume = Math.max(0, Math.min(1, value));
        },

        /**
         * 设置播放模式
         * @param {'sequence' | 'repeat-one' | 'shuffle'} mode
         */
        setPlayMode(mode) {
            this.playMode = mode;
        },

        /**
         * 添加到队列
         * @param {Track | Track[]} trackOrList
         */
        addToQueue(trackOrList) {
            if (Array.isArray(trackOrList)) {
                // 简单的去重添加
                const newTracks = trackOrList.filter(
                    newT => !this.queue.some(existT => existT.id === newT.id)
                );
                this.queue.push(...newTracks);
            } else {
                if (!this.queue.some(t => t.id === trackOrList.id)) {
                    this.queue.push(trackOrList);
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
        }
    }
});