<template>
  <div class="flex flex-col h-full bg-gray-50/95 backdrop-blur-xl text-gray-800 select-none">

    <div class="flex items-center justify-between px-4 h-14 border-b border-gray-200 flex-shrink-0">
      <h2 class="text-base font-semibold text-gray-900">待播清单</h2>
      <button
          @click="closePanel"
          class="p-1 text-gray-500 hover:bg-gray-200 rounded-md transition-colors"
      >
        <X class="w-5 h-5" />
      </button>
    </div>

    <div class="px-4 py-3 flex-shrink-0">
      <div class="flex p-1 bg-gray-200/60 rounded-lg">
        <button
            @click="handleTabSwitch('queue')"
            :class="[
            'flex-1 flex items-center justify-center py-1.5 text-sm font-medium rounded-md transition-all duration-200',
            activeTab === 'queue' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-500 hover:text-gray-700'
          ]"
        >
          <ListMusic class="w-4 h-4 mr-2" />
          待播
        </button>
        <button
            @click="handleTabSwitch('history')"
            :class="[
            'flex-1 flex items-center justify-center py-1.5 text-sm font-medium rounded-md transition-all duration-200',
            activeTab === 'history' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-500 hover:text-gray-700'
          ]"
        >
          <History class="w-4 h-4 mr-2" />
          历史
        </button>
      </div>
    </div>

    <div class="flex-1 overflow-y-auto px-2 custom-scrollbar pb-20">

      <div class="flex items-center justify-between px-2 mb-2 mt-1">
        <span class="text-xs font-semibold text-gray-500 uppercase tracking-wider">
          {{ activeTab === 'queue' ? 'Next Up' : 'Recent' }} ({{ currentList.length }})
        </span>
        <button
            v-if="currentList.length > 0"
            @click="handleClear"
            class="text-xs text-red-500 hover:text-red-600 hover:underline font-medium"
        >
          清空全部
        </button>
      </div>

      <div v-if="currentList.length === 0" class="flex flex-col items-center justify-center h-40 text-gray-400 space-y-2">
        <Music class="w-8 h-8 opacity-50" />
        <span class="text-sm">列表为空</span>
      </div>

      <ul class="space-y-1">
        <li
            v-for="(track, index) in currentList"
            :key="activeTab === 'queue' ? index : (track.id || index)"
            class="group flex items-center p-2 rounded-lg hover:bg-gray-200/50 transition-colors cursor-pointer relative"
            :class="{ 'bg-gray-200/80': currentTrack && currentTrack.id === track.id }"
            @click="handlePlay(track)"
        >
          <div class="relative w-10 h-10 rounded flex-shrink-0 overflow-hidden bg-gray-300 mr-3 shadow-sm group">
            <img
                v-if="track.coverUrl"
                :src="getCoverUrl(track.coverUrl)"
                alt="cover"
                class="w-full h-full object-cover"
            />
            <div v-else class="w-full h-full bg-gray-300 flex items-center justify-center">
              <Music class="w-4 h-4 text-gray-500" />
            </div>

            <div class="absolute inset-0 bg-black/20 opacity-0 group-hover:opacity-100 flex items-center justify-center transition-opacity">
              <Play class="w-4 h-4 text-white fill-current" />
            </div>
          </div>

          <div class="flex-1 min-w-0 pr-2">
            <div
                class="text-sm font-medium truncate leading-tight mb-0.5"
                :class="currentTrack && currentTrack.id === track.id ? 'text-red-600' : 'text-gray-900'"
            >
              {{ track.title || '未知歌曲' }}
            </div>
            <div class="text-xs text-gray-500 truncate">
              {{ track.artistName || '未知艺人' }}
            </div>
          </div>

          <div class="flex items-center justify-end text-xs text-gray-400 font-mono w-12 text-right">

            <span class="group-hover:hidden">
              {{ formatDuration(track.duration ?? track.durationSeconds) }}
            </span>

            <button
                v-if="activeTab === 'queue'"
                @click="handleRemove(track, index, $event)"
                class="hidden group-hover:block p-1.5 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded transition-colors"
                title="从队列移除"
            >
              <Trash2 class="w-4 h-4" />
            </button>
          </div>
        </li>
      </ul>
    </div>

  </div>
</template>

<script setup>
import { computed } from 'vue';
import {
  X,
  Trash2,
  Play,
  Music,
  History,
  ListMusic
} from 'lucide-vue-next';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const props = defineProps({
  queue: {
    type: Array,
    default: () => []
  },
  history: {
    type: Array,
    default: () => []
  },
  // 当前播放歌曲，用于高亮
  currentTrack: {
    type: Object,
    default: null
  },
  visible: {
    type: Boolean,
    default: false
  },
  // 'queue' | 'history'
  activeTab: {
    type: String,
    default: 'queue'
  }
});

const emit = defineEmits([
  'update:visible',
  'update:activeTab',
  'play-track',
  'remove-track',
  'clear-queue',
  'clear-history'
]);

// ----------------------------------------------------------------
// 逻辑处理
// ----------------------------------------------------------------

// 切换 Tab
const handleTabSwitch = (tab) => {
  emit('update:activeTab', tab);
};

// 关闭面板
const closePanel = () => {
  emit('update:visible', false);
};

// 获取当前显示的列表数据（history 项可能为 { track, playedAt }，兼容为仅 track）
const currentList = computed(() => {
  if (props.activeTab === 'queue') return props.queue;
  return (props.history || []).map((item) => item.track ?? item);
});

// 格式化时长
const formatDuration = (seconds) => {
  if (!seconds) return '-:-';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
};

// 将相对路径转换为完整访问路径
const getCoverUrl = (url) => toAbsoluteUrl(url);

// 清空当前列表
const handleClear = () => {
  if (props.activeTab === 'queue') {
    emit('clear-queue');
  } else {
    emit('clear-history');
  }
};

// 播放歌曲
const handlePlay = (track) => {
  emit('play-track', track);
};

// 移除歌曲 (仅在队列模式下允许移除单曲，历史记录通常只支持清空)
const handleRemove = (track, index, event) => {
  event.stopPropagation(); // 防止触发播放
  if (props.activeTab === 'queue') {
    emit('remove-track', { id: track.id, index });
  }
};

</script>

<style scoped>
/* 针对 Webkit 浏览器的滚动条美化 */
.custom-scrollbar::-webkit-scrollbar {
  width: 5px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background-color: rgba(156, 163, 175, 0.3);
  border-radius: 20px;
}
.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background-color: rgba(156, 163, 175, 0.5);
}
</style>
