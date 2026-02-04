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
            :track="playerStore.currentTrack"
            :is-playing="playerStore.isPlaying"
            :current-time="playerStore.currentTime"
            :duration="playerStore.duration"
            :volume="playerStore.volume"
            :play-mode="playerStore.playMode"
            :is-queue-open="playerStore.isQueuePanelOpen"
            :quality-level="playerStore.preferredQualityLevel"
            @toggle-play="handleTogglePlay"
            @next="handleNext"
            @prev="handlePrev"
            @seek="handleSeek"
            @change-volume="handleVolumeChange"
            @change-play-mode="handleModeChange"
            @change-quality="handleQualityChange"
            @toggle-queue-panel="handleToggleQueue"
            @toggle-fullscreen="handleToggleFullscreen"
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

    <!-- 全屏播放器 (新增) -->
    <FullscreenPlayer
        :visible="isFullscreenPlayerOpen"
        :track="playerStore.currentTrack"
        :is-playing="playerStore.isPlaying"
        :current-time="playerStore.currentTime"
        :duration="playerStore.duration"
        :volume="playerStore.volume"
        :play-mode="playerStore.playMode"
        @close="handleCloseFullscreen"
        @toggle-play="handleTogglePlay"
        @prev="handlePrev"
        @next="handleNext"
        @seek="handleSeek"
        @change-volume="handleVolumeChange"
        @change-play-mode="handleModeChange"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';

import MusicSidebar from './MusicSidebar.vue';
import MusicPlayerBar from './MusicPlayerBar.vue';
import MusicQueuePanel from './MusicQueuePanel.vue';
import FullscreenPlayer from './FullscreenPlayer.vue';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

const activeRouteName = computed(() => route.name);
const activeLibrarySection = computed(() => route.query.section || 'recent');
const playlists = computed(() => playerStore.playlists);

// 全屏播放器状态 (新增)
const isFullscreenPlayerOpen = ref(false);

onMounted(() => {
  playerStore.loadPlaylists();
});

const handleNavigate = (target) => {
  if (target?.name) router.push(target);
};

const handleSelectPlaylist = (playlist) => {
  if (playlist?.id != null) {
    router.push({ name: 'playlist-detail', params: { id: playlist.id } });
  }
};

const handleTogglePlay = () => playerStore.togglePlay();
const handleNext = () => playerStore.playNext();
const handlePrev = () => playerStore.playPrev();
const handleSeek = (time) => playerStore.setProgress(time);
const handleVolumeChange = (vol) => playerStore.setVolume(vol);
const handleModeChange = (mode) => playerStore.setPlayMode(mode);
const handleQualityChange = (level) => playerStore.setQualityLevel(level);
const handleToggleQueue = () => playerStore.toggleQueuePanel();
const handlePlayQueueItem = (item) => playerStore.play(item);

// 全屏播放器控制 (新增)
const handleToggleFullscreen = () => {
  isFullscreenPlayerOpen.value = !isFullscreenPlayerOpen.value;
};

const handleCloseFullscreen = () => {
  isFullscreenPlayerOpen.value = false;
};
</script>

<style>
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
