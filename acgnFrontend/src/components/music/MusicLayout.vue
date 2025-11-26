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
            @set-volume="handleVolumeChange"
            @set-mode="handleModeChange"
            @toggle-queue="handleToggleQueue"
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
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';

// 引入子组件
import MusicSidebar from './MusicSidebar.vue';
import MusicPlayerBar from './MusicPlayerBar.vue';
import MusicQueuePanel from './MusicQueuePanel.vue';

// 初始化路由和状态管理
const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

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
const handleSeek = (time) => playerStore.setProgress(time);
const handleVolumeChange = (vol) => playerStore.setVolume(vol);
const handleModeChange = (mode) => playerStore.setPlayMode(mode);
const handleToggleQueue = () => playerStore.toggleQueuePanel();

// 队列操作
const handlePlayQueueItem = (item) => {
  // 比如：双击队列中的歌曲直接播放
  console.log('Play queue item:', item);
};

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
