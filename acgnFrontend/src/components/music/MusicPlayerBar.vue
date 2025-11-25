<template>
  <div class="h-20 flex items-center justify-between px-4 border-b border-gray-200/60 bg-white/80 backdrop-blur-md select-none transition-all duration-300">

    <div class="flex items-center space-x-4 w-1/4 min-w-[140px]">
      <button
          @click="emit('prev')"
          class="text-gray-500 hover:text-gray-800 transition-colors p-1 focus:outline-none"
          title="上一首"
      >
        <SkipBack class="w-6 h-6 fill-current" />
      </button>

      <button
          @click="emit('toggle-play')"
          class="bg-gray-200 hover:bg-gray-300 text-gray-900 rounded-full p-3 transition-all shadow-sm hover:shadow-md focus:outline-none"
          title="播放/暂停"
      >
        <component
            :is="isPlaying ? Pause : Play"
            class="w-6 h-6 fill-current"
        />
      </button>

      <button
          @click="emit('next')"
          class="text-gray-500 hover:text-gray-800 transition-colors p-1 focus:outline-none"
          title="下一首"
      >
        <SkipForward class="w-6 h-6 fill-current" />
      </button>
    </div>

    <div class="flex flex-col items-center justify-center flex-1 max-w-2xl px-4 space-y-1.5">

      <div class="flex items-center space-x-2 text-sm h-5 overflow-hidden">
        <div v-if="track" class="flex items-center animate-fade-in">
          <span class="font-semibold text-gray-900 truncate max-w-[200px]">{{ track.title }}</span>
          <span class="mx-1.5 text-gray-400 text-xs">•</span>
          <span class="text-gray-500 truncate max-w-[150px]">{{ track.artistName }}</span>
        </div>
        <div v-else class="text-gray-400 italic text-xs">
          ACGN Music Player
        </div>
      </div>

      <div class="flex items-center w-full space-x-3 group">
        <span class="text-xs text-gray-400 font-mono tabular-nums w-8 text-right">
          {{ formatTime(currentTime) }}
        </span>

        <div class="relative flex-1 h-1.5 flex items-center">
          <input
              type="range"
              min="0"
              max="100"
              step="0.1"
              v-model="progressPercent"
              :disabled="!track"
              class="absolute w-full h-1.5 bg-gray-200 rounded-lg appearance-none cursor-pointer overflow-hidden focus:outline-none [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:w-0 [&::-webkit-slider-thumb]:h-0 [&::-webkit-slider-thumb]:shadow-[0_0_0_4px_rgba(255,255,255,1)] [&::-webkit-slider-thumb]:bg-red-500 group-hover:[&::-webkit-slider-thumb]:w-3 group-hover:[&::-webkit-slider-thumb]:h-3 group-hover:[&::-webkit-slider-thumb]:appearance-none transition-all"
              :style="`background: linear-gradient(to right, #ef4444 ${progressPercent}%, #e5e7eb ${progressPercent}%)`"
          />
        </div>

        <span class="text-xs text-gray-400 font-mono tabular-nums w-8 text-left">
          {{ formatTime(duration) }}
        </span>
      </div>
    </div>

    <div class="flex items-center justify-end space-x-4 w-1/4 min-w-[180px]">

      <div class="flex items-center space-x-2 group">
        <button @click="emit('change-volume', volume === 0 ? 0.5 : 0)">
          <component :is="volumeIcon" class="w-5 h-5 text-gray-500" />
        </button>
        <input
            type="range"
            min="0"
            max="100"
            v-model="volumePercent"
            class="w-20 h-1 bg-gray-200 rounded-lg appearance-none cursor-pointer [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:w-3 [&::-webkit-slider-thumb]:h-3 [&::-webkit-slider-thumb]:bg-gray-400 [&::-webkit-slider-thumb]:rounded-full hover:[&::-webkit-slider-thumb]:bg-gray-600"
            :style="`background: linear-gradient(to right, #9ca3af ${volumePercent}%, #e5e7eb ${volumePercent}%)`"
        />
      </div>

      <button
          @click="handleToggleMode"
          class="p-1.5 rounded-md transition-colors hover:bg-gray-100"
          :title="playMode"
      >
        <Repeat1 v-if="playMode === 'repeat-one'" class="w-5 h-5 text-red-500" />
        <Shuffle v-else-if="playMode === 'shuffle'" class="w-5 h-5 text-red-500" />
        <Repeat v-else class="w-5 h-5 text-gray-400 hover:text-gray-600" />
      </button>

      <button
          @click="emit('toggle-queue-panel')"
          :class="[
          'p-1.5 rounded-md transition-colors',
          isQueueOpen ? 'bg-gray-200 text-red-600' : 'hover:bg-gray-100 text-gray-500'
        ]"
          title="待播清单"
      >
        <ListMusic class="w-5 h-5" />
      </button>
    </div>

  </div>
</template>

<script setup>
import { computed } from 'vue';
import {
  Play,
  Pause,
  SkipBack,
  SkipForward,
  Volume2,
  Volume1,
  VolumeX,
  ListMusic,
  Repeat,
  Repeat1,
  Shuffle
} from 'lucide-vue-next';

// 定义 Props
const props = defineProps({
  track: {
    type: Object,
    default: null
  },
  isPlaying: {
    type: Boolean,
    default: false
  },
  currentTime: {
    type: Number,
    default: 0
  },
  duration: {
    type: Number,
    default: 0
  },
  playMode: {
    type: String, // 'sequence' | 'repeat-one' | 'shuffle'
    default: 'sequence'
  },
  volume: {
    type: Number,
    default: 0.8
  },
  isQueueOpen: { // 补充：用于控制队列按钮的高亮状态
    type: Boolean,
    default: false
  }
});

// 定义 Emits
const emit = defineEmits([
  'toggle-play',
  'prev',
  'next',
  'seek',
  'change-volume', // 注意：emit event payload 应该是 0-1
  'change-play-mode',
  'toggle-queue-panel'
]);

// ----------------------------------------------------------------
// 计算属性与逻辑
// ----------------------------------------------------------------

// 进度条百分比 (0-100)
const progressPercent = computed({
  get() {
    if (!props.duration) return 0;
    return (props.currentTime / props.duration) * 100;
  },
  set(val) {
    // 拖动进度条时触发 seek
    const time = (val / 100) * props.duration;
    emit('seek', time);
  }
});

// 音量百分比 (0-100，用于 input[type=range] 显示)
const volumePercent = computed({
  get() {
    return props.volume * 100;
  },
  set(val) {
    emit('change-volume', val / 100);
  }
});

// 格式化时间 mm:ss
const formatTime = (seconds) => {
  if (!seconds || isNaN(seconds)) return '0:00';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
};

// 切换播放模式逻辑
const handleToggleMode = () => {
  const modes = ['sequence', 'repeat-one', 'shuffle'];
  const currentIndex = modes.indexOf(props.playMode);
  const nextIndex = (currentIndex + 1) % modes.length;
  emit('change-play-mode', modes[nextIndex]);
};

// 根据音量显示不同图标
const volumeIcon = computed(() => {
  if (props.volume === 0) return VolumeX;
  if (props.volume < 0.5) return Volume1;
  return Volume2;
});

</script>

<style scoped>
/* 简单的淡入动画 */
.animate-fade-in {
  animation: fadeIn 0.3s ease-in-out;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(2px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
