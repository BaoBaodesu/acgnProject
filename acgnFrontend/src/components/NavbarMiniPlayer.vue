<template>
  <div class="navbar-mini-player" ref="containerRef">
    <div class="mini-player-bar">
      <div class="mini-cover-wrap">
        <img
            v-if="trackCoverUrl"
            :src="trackCoverUrl"
            :alt="playerStore.currentTrack?.title"
            class="mini-cover"
        />
        <div v-else class="mini-cover mini-cover-placeholder">
          <Music class="w-3.5 h-3.5 text-white/60" />
        </div>
      </div>
      <div class="mini-info">
        <span class="mini-title" :title="playerStore.currentTrack?.title">
          {{ playerStore.currentTrack?.title || '未播放' }}
        </span>
        <span class="mini-artist" :title="playerStore.currentTrack?.artistName">
          {{ playerStore.currentTrack?.artistName || '' }}
        </span>
      </div>
      <div class="mini-controls">
        <button type="button" class="mini-btn" title="上一首" @click="playerStore.playPrev()">
          <SkipBack class="w-4 h-4" />
        </button>
        <button type="button" class="mini-btn mini-btn-play" title="播放/暂停" @click="playerStore.togglePlay()">
          <component :is="playerStore.isPlaying ? Pause : Play" class="w-4 h-4 fill-current" />
        </button>
        <button type="button" class="mini-btn" title="下一首" @click="playerStore.playNext()">
          <SkipForward class="w-4 h-4" />
        </button>
      </div>
      <button
          type="button"
          class="mini-btn"
          :class="{ active: playerStore.playMode !== 'sequence' }"
          :title="playModeTitle"
          @click="cyclePlayMode"
      >
        <Repeat1 v-if="playerStore.playMode === 'repeat-one'" class="w-4 h-4" />
        <Repeat v-else-if="playerStore.playMode === 'loop'" class="w-4 h-4" />
        <Shuffle v-else-if="playerStore.playMode === 'shuffle'" class="w-4 h-4" />
        <Repeat v-else class="w-4 h-4" />
      </button>
      <button
          type="button"
          class="mini-btn"
          :class="{ active: showQueue }"
          title="播放列表"
          @click="showQueue = !showQueue"
      >
        <ListMusic class="w-4 h-4" />
      </button>
    </div>
    <Transition name="dropdown">
      <div v-show="showQueue" class="queue-popover">
        <div class="queue-popover-header">播放列表 ({{ playerStore.queue.length }})</div>
        <ul v-if="playerStore.queue.length" class="queue-list">
          <li
              v-for="(track, index) in playerStore.queue"
              :key="track.id ?? track.contentId ?? index"
              class="queue-item"
              :class="{ 'is-current': currentTrackId != null && (track.id ?? track.contentId) === currentTrackId }"
              @click="handlePlayTrack(track)"
          >
            <span class="queue-item-icon">
              <Pause v-if="currentTrackId != null && (track.id ?? track.contentId) === currentTrackId && playerStore.isPlaying" class="w-4 h-4 fill-current" />
              <Play v-else-if="currentTrackId != null && (track.id ?? track.contentId) === currentTrackId && !playerStore.isPlaying" class="w-4 h-4 fill-current" />
              <span v-else class="queue-item-num">{{ index + 1 }}</span>
            </span>
            <span class="queue-item-title">{{ track.title || '未知歌曲' }}</span>
          </li>
        </ul>
        <div v-if="!playerStore.queue.length" class="queue-empty">列表为空</div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import {
  Play,
  Pause,
  SkipBack,
  SkipForward,
  Repeat,
  Repeat1,
  Shuffle,
  ListMusic,
  Music
} from 'lucide-vue-next';

const playerStore = useMusicPlayerStore();
const showQueue = ref(false);
const containerRef = ref(null);

const trackCoverUrl = computed(() => toAbsoluteUrl(playerStore.currentTrack?.coverUrl));

const currentTrackId = computed(() => playerStore.currentTrack?.id ?? playerStore.currentTrack?.contentId ?? null);

const playModeTitle = computed(() => {
  const m = playerStore.playMode;
  if (m === 'sequence') return '顺序播放';
  if (m === 'loop') return '列表循环';
  if (m === 'repeat-one') return '单曲循环';
  if (m === 'shuffle') return '随机播放';
  return '播放模式';
});

function cyclePlayMode() {
  const modes = ['sequence', 'loop', 'repeat-one', 'shuffle'];
  const idx = modes.indexOf(playerStore.playMode);
  const next = modes[(idx + 1) % modes.length];
  playerStore.setPlayMode(next);
}

function handlePlayTrack(track) {
  const tid = track?.id ?? track?.contentId;
  const currentId = currentTrackId.value;
  const isSame = tid != null && currentId != null && String(tid) === String(currentId);
  if (isSame) {
    playerStore.togglePlay();
    return;
  }
  playerStore.play(track);
}

function handleClickOutside(e) {
  if (containerRef.value && !containerRef.value.contains(e.target)) {
    showQueue.value = false;
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside);
});
onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside);
});
</script>

<style scoped>
.navbar-mini-player {
  position: relative;
  flex-shrink: 0;
}

.mini-player-bar {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 8px;
  min-height: 40px;
  max-width: 300px;
}

.mini-cover-wrap {
  flex-shrink: 0;
}

.mini-cover {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  object-fit: cover;
  display: block;
}

.mini-cover-placeholder {
  background: rgba(255, 255, 255, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
}

.mini-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 0;
}

.mini-title,
.mini-artist {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #fff;
  line-height: 1.2;
}

.mini-title {
  font-size: 12px;
  font-weight: 500;
}

.mini-artist {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.7);
}

.mini-controls {
  display: flex;
  align-items: center;
  gap: 2px;
}

.mini-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border: none;
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  cursor: pointer;
  border-radius: 4px;
  transition: color 0.15s, background 0.15s;
}

.mini-btn:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
}

.mini-btn.active {
  color: #ffcc00;
  background: rgba(255, 204, 0, 0.15);
}

.mini-btn-play {
  width: 32px;
  height: 32px;
  color: #fff;
  background: rgba(255, 255, 255, 0.2);
}

.mini-btn-play:hover {
  background: rgba(255, 255, 255, 0.3);
}

.queue-popover {
  position: absolute;
  top: 100%;
  left: 0;
  margin-top: 4px;
  width: 280px;
  max-height: 320px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.2);
  border: 1px solid #e5e7eb;
  overflow: hidden;
  z-index: 900;
  display: flex;
  flex-direction: column;
}

.queue-popover-header {
  padding: 8px 12px;
  font-size: 12px;
  font-weight: 600;
  color: #374151;
  border-bottom: 1px solid #e5e7eb;
  flex-shrink: 0;
}

.queue-list {
  list-style: none;
  margin: 0;
  padding: 4px 0;
  overflow-y: auto;
  flex: 1;
  min-height: 0;
}

.queue-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  font-size: 13px;
  color: #374151;
  transition: background 0.15s;
}

.queue-item:hover {
  background: #f3f4f6;
}

.queue-item.is-current {
  background: #fef2f2;
  color: #dc2626;
}

.queue-item-icon {
  width: 20px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #6b7280;
}

.queue-item.is-current .queue-item-icon {
  color: #dc2626;
}

.queue-item-num {
  font-size: 11px;
  color: #9ca3af;
}

.queue-item-title {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.queue-empty {
  padding: 24px;
  text-align: center;
  font-size: 13px;
  color: #9ca3af;
}

.dropdown-enter-active,
.dropdown-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}
.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
