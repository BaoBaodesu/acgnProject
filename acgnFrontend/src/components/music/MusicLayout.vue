<template>
<div class="flex h-screen w-full bg-gradient-to-br from-slate-50 via-white to-slate-100 overflow-hidden text-slate-900 font-sans">

    <div class="flex-shrink-0 h-full z-20">
      <MusicSidebar
          :active-route-name="activeRouteName"
          :active-library-section="activeLibrarySection"
          :playlists="playlists"
          @navigate="handleNavigate"
          @select-playlist="handleSelectPlaylist"
      />
    </div>

    <div class="flex flex-col flex-1 min-w-0 bg-white/50 backdrop-blur">

      <div class="flex-shrink-0 z-30 border-b border-white/60 bg-white/85 backdrop-blur-xl shadow-sm">
        <MusicPlayerBar
            :current-track="playerStore.currentTrack"
            :is-playing="playerStore.isPlaying"
            :current-time="playerStore.currentTime"
            :duration="playerStore.duration"
            :volume="playerStore.volume"
            :play-mode="playerStore.playMode"
            :is-queue-open="playerStore.isQueuePanelOpen"
            @toggle-play="handleTogglePlay"
            @next="handleNext"
            @prev="handlePrev"
            @seek="handleSeek"
            @change-volume="handleVolumeChange"
            @change-play-mode="handleModeChange"
            @toggle-queue-panel="handleToggleQueue"
        />
      </div>

      <div class="flex flex-1 overflow-hidden relative">

        <main class="flex-1 h-full overflow-y-auto scroll-smooth bg-white/60 backdrop-blur">
          <div class="max-w-screen-2xl mx-auto px-8 lg:px-12 2xl:px-16">
            <router-view v-slot="{ Component }">
              <transition name="fade" mode="out-in">
                <component :is="Component" />
              </transition>
            </router-view>
          </div>
        </main>

        <transition name="slide-right">
          <aside
              v-if="playerStore.isQueuePanelOpen"
              class="w-72 lg:w-80 h-full border-l border-white/60 bg-white/70 backdrop-blur-2xl shadow-xl flex-shrink-0 z-10"
          >
            <MusicQueuePanel
                :queue="playerStore.queue"
                :history="playerStore.history"
                :current-track="playerStore.currentTrack"
                @play-item="handlePlayQueueItem"
            />
          </aside>
        </transition>

      </div>
    </div>
    <audio ref="audioRef" class="hidden" preload="metadata"></audio>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchTrackDetail, recordPlayProgress, recordMusicPlay } from '@/api/music';
import { mapTrackDetailToPlayable } from '@/js/musicMapper';

// 引入子组件
import MusicSidebar from './MusicSidebar.vue';
import MusicPlayerBar from './MusicPlayerBar.vue';
import MusicQueuePanel from './MusicQueuePanel.vue';

// 初始化路由和状态管理
const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();
const audioRef = ref(null);

const sourceCache = new Map();

// 计算当前激活的路由名称，传给 Sidebar 高亮使用
const activeRouteName = computed(() => route.name);
const activeLibrarySection = computed(() => route.query.section || 'recent');

// 模拟播放列表数据（通常这部分也可以放在 Store 中，这里为了适配 Sidebar props）
// 实际项目中应从 playerStore 或 userStore 获取
const playlists = computed(() => playerStore.playlists || [
  { id: 1, name: '我的最爱' },
  { id: 2, name: '日语流行' },
  { id: 3, name: '工作学习 BGM' }
]);

// ----------------------------------------------------------------
// 事件处理逻辑
// ----------------------------------------------------------------

// 导航跳转
const handleNavigate = (target) => {
  if (target?.name) router.push(target);
};

// 选择播放列表
const handleSelectPlaylist = (playlist) => {
  console.log('Selected playlist:', playlist);
  // 实际逻辑：router.push({ name: 'playlist-detail', params: { id: playlist.id } })
};

// 播放器控制方法封装
const handleTogglePlay = () => playerStore.togglePlay();
const handleNext = () => playerStore.playNext();
const handlePrev = () => playerStore.playPrev();
const handleSeek = (time) => {
  playerStore.setProgress(time);
  if (audioRef.value) {
    audioRef.value.currentTime = time;
    recordPlayProgress(playerStore.currentTrack?.id, Math.floor(time)).catch(() => {});
  }
};
const handleVolumeChange = (vol) => {
  playerStore.setVolume(vol);
  if (audioRef.value) {
    audioRef.value.volume = vol;
  }
};
const handleModeChange = (mode) => playerStore.setPlayMode(mode);
const handleToggleQueue = () => playerStore.toggleQueuePanel();

// 队列操作
const handlePlayQueueItem = (item) => {
  if (!item?.id) return;
  playerStore.play(item, playerStore.queue);
};

const loadTrackDetailIfNeeded = async (track) => {
  if (!track || track.audioUrl) return track;
  if (sourceCache.has(track.id)) {
    return { ...track, ...sourceCache.get(track.id) };
  }
  const res = await fetchTrackDetail(track.id);
  if (res?.code === 200 && res.data) {
    const playable = mapTrackDetailToPlayable(res.data);
    sourceCache.set(track.id, playable);
    playerStore.queue = playerStore.queue.map((t) => (t.id === track.id ? { ...t, ...playable } : t));
    return { ...track, ...playable };
  }
  return track;
};

const syncAudioSource = async (track) => {
  if (!audioRef.value) return;
  if (!track) {
    audioRef.value.pause();
    audioRef.value.src = '';
    return;
  }
  const playable = await loadTrackDetailIfNeeded(track);
  if (playable && (playable.audioUrl !== track.audioUrl || playable.duration !== track.duration)) {
    playerStore.currentTrack = playable;
  }
  if (!playable?.audioUrl) {
    playerStore.isPlaying = false;
    return;
  }
  audioRef.value.src = playable.audioUrl;
  audioRef.value.currentTime = playerStore.currentTime || 0;
  audioRef.value.volume = playerStore.volume;
  if (playerStore.isPlaying) {
    try {
      await audioRef.value.play();
      recordMusicPlay(playable.id, Math.floor(audioRef.value.currentTime)).catch(() => {});
    } catch (err) {
      console.error('audio play error', err);
      playerStore.isPlaying = false;
    }
  }
};

const handleTimeUpdate = () => {
  if (!audioRef.value) return;
  playerStore.currentTime = audioRef.value.currentTime;
};

const handleLoadedMetadata = () => {
  if (!audioRef.value) return;
  playerStore.duration = Math.floor(audioRef.value.duration) || playerStore.duration;
};

const handleEnded = () => {
  if (!audioRef.value) return;
  if (playerStore.playMode === 'repeat-one') {
    audioRef.value.currentTime = 0;
    audioRef.value.play();
    return;
  }
  playerStore.playNext();
};

onMounted(() => {
  if (!audioRef.value) return;
  audioRef.value.addEventListener('timeupdate', handleTimeUpdate);
  audioRef.value.addEventListener('loadedmetadata', handleLoadedMetadata);
  audioRef.value.addEventListener('ended', handleEnded);
});

onBeforeUnmount(() => {
  if (!audioRef.value) return;
  audioRef.value.removeEventListener('timeupdate', handleTimeUpdate);
  audioRef.value.removeEventListener('loadedmetadata', handleLoadedMetadata);
  audioRef.value.removeEventListener('ended', handleEnded);
});

watch(() => playerStore.currentTrack, (track) => {
  syncAudioSource(track);
});

watch(() => playerStore.isPlaying, (playing) => {
  if (!audioRef.value || !playerStore.currentTrack?.audioUrl) return;
  if (playing) {
    audioRef.value.play();
  } else {
    audioRef.value.pause();
  }
});

watch(() => playerStore.volume, (vol) => {
  if (audioRef.value) {
    audioRef.value.volume = vol;
  }
});

</script>

<style>
/* 简单的过渡动画定义 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-right-enter-active,
.slide-right-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.slide-right-enter-from,
.slide-right-leave-to {
  width: 0;
  opacity: 0;
  overflow: hidden;
}
</style>
