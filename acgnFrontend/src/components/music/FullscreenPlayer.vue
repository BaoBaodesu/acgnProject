<template>
  <Transition name="fullscreen-fade">
    <div
        v-if="visible"
        class="fixed inset-0 z-50 bg-gradient-to-br from-slate-900 via-gray-900 to-black flex items-center justify-center text-white overflow-hidden"
        @click.self="handleClose"
    >
      <!-- 背景模糊封面 -->
      <div class="absolute inset-0 overflow-hidden opacity-20">
        <img
            v-if="trackCoverUrl"
            :src="trackCoverUrl"
            class="w-full h-full object-cover scale-110 blur-3xl"
            alt="background"
        />
      </div>

      <!-- 关闭按钮 -->
      <button
          @click="handleClose"
          class="absolute top-6 right-6 z-10 p-2 text-white/70 hover:text-white hover:bg-white/10 rounded-full transition-all"
          title="退出全屏"
      >
        <X class="w-7 h-7" />
      </button>

      <!-- 主内容区 -->
      <div class="relative z-10 w-full h-full max-w-7xl mx-auto px-8 py-12 flex flex-col md:flex-row items-center justify-center gap-12">

        <!-- 左侧：封面 + 播放器 -->
        <div class="flex flex-col items-center space-y-8 md:w-1/2 max-w-lg">

          <!-- 封面 -->
          <div class="relative w-full aspect-square max-w-md rounded-2xl overflow-hidden shadow-2xl bg-gray-800 group">
            <img
                v-if="trackCoverUrl"
                :src="trackCoverUrl"
                :alt="track.title"
                class="w-full h-full object-cover transition-transform duration-700 group-hover:scale-105"
            />
            <div v-else class="w-full h-full flex items-center justify-center text-gray-500">
              <Music class="w-24 h-24" />
            </div>
          </div>

          <!-- 歌曲信息 -->
          <div class="text-center space-y-2 w-full px-4">
            <h2 class="text-3xl font-bold truncate">{{ track?.title || '未知歌曲' }}</h2>
            <p class="text-lg text-gray-400 truncate">{{ track?.artistName || '未知艺人' }}</p>
            <p class="text-sm text-gray-500 truncate">{{ track?.albumName || '' }}</p>
          </div>

          <!-- 播放器控制 -->
          <div class="w-full px-4 space-y-6">

            <!-- 进度条 -->
            <div class="flex items-center space-x-3">
              <span class="text-xs text-gray-400 font-mono w-12 text-right">{{ formatTime(currentTime) }}</span>
              <div class="relative flex-1 h-2">
                <input
                    type="range"
                    min="0"
                    max="100"
                    step="0.1"
                    v-model="progressPercent"
                    class="w-full h-2 bg-gray-700 rounded-full appearance-none cursor-pointer [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:w-4 [&::-webkit-slider-thumb]:h-4 [&::-webkit-slider-thumb]:bg-white [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:shadow-lg hover:[&::-webkit-slider-thumb]:scale-110 transition-all"
                    :style="`background: linear-gradient(to right, #ef4444 ${progressPercent}%, #374151 ${progressPercent}%)`"
                />
              </div>
              <span class="text-xs text-gray-400 font-mono w-12">{{ formatTime(duration) }}</span>
            </div>

            <!-- 控制按钮 -->
            <div class="flex items-center justify-center space-x-6">
              <button @click="emit('prev')" class="p-2 text-gray-300 hover:text-white transition-colors" title="上一首">
                <SkipBack class="w-7 h-7 fill-current" />
              </button>

              <button
                  @click="emit('toggle-play')"
                  class="p-4 bg-white text-gray-900 rounded-full hover:scale-105 transition-transform shadow-xl"
                  title="播放/暂停"
              >
                <component :is="isPlaying ? Pause : Play" class="w-8 h-8 fill-current" />
              </button>

              <button @click="emit('next')" class="p-2 text-gray-300 hover:text-white transition-colors" title="下一首">
                <SkipForward class="w-7 h-7 fill-current" />
              </button>
            </div>

            <!-- 底部辅助控制 -->
            <div class="flex items-center justify-between pt-4">
              <button @click="handleToggleMode" class="p-2 rounded-full hover:bg-white/10 transition-colors" :title="playMode">
                <Repeat1 v-if="playMode === 'repeat-one'" class="w-5 h-5 text-red-500" />
                <Shuffle v-else-if="playMode === 'shuffle'" class="w-5 h-5 text-red-500" />
                <Repeat v-else-if="playMode === 'loop'" class="w-5 h-5 text-red-500" />
                <Repeat v-else class="w-5 h-5 text-gray-400" />
              </button>

              <div class="flex items-center space-x-2">
                <button @click="emit('change-volume', volume === 0 ? 0.5 : 0)">
                  <component :is="volumeIcon" class="w-5 h-5 text-gray-400 hover:text-white transition-colors" />
                </button>
                <input
                    type="range"
                    min="0"
                    max="100"
                    v-model="volumePercent"
                    class="w-24 h-1 bg-gray-700 rounded-full appearance-none cursor-pointer [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:w-3 [&::-webkit-slider-thumb]:h-3 [&::-webkit-slider-thumb]:bg-gray-300 [&::-webkit-slider-thumb]:rounded-full"
                    :style="`background: linear-gradient(to right, #9ca3af ${volumePercent}%, #374151 ${volumePercent}%)`"
                />
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧：歌词区域 -->
        <div class="flex-1 md:w-1/2 h-full max-h-[600px] overflow-hidden">
          <div class="h-full flex flex-col items-center justify-center overflow-y-auto custom-scrollbar px-6 py-8">
            <div v-if="lyrics.length > 0" class="space-y-6 max-w-2xl w-full">
              <div
                  v-for="(line, index) in lyrics"
                  :key="index"
                  class="text-center transition-all duration-300 py-2"
                  :class="index === activeLyricIndex ? 'text-white text-2xl font-semibold scale-105' : 'text-gray-500 text-lg'"
              >
                {{ line.text }}
              </div>
            </div>
            <div v-else class="text-gray-500 text-center space-y-4">
              <Music class="w-16 h-16 mx-auto opacity-30" />
              <p class="text-lg">暂无歌词</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </Transition>
</template>

<script setup>
import { computed, ref, watch, onMounted, onBeforeUnmount } from 'vue';
import {
  X,
  Music,
  Play,
  Pause,
  SkipBack,
  SkipForward,
  Repeat,
  Repeat1,
  Shuffle,
  Volume2,
  Volume1,
  VolumeX
} from 'lucide-vue-next';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const props = defineProps({
  visible: { type: Boolean, default: false },
  track: { type: Object, default: null },
  isPlaying: { type: Boolean, default: false },
  currentTime: { type: Number, default: 0 },
  duration: { type: Number, default: 0 },
  volume: { type: Number, default: 0.8 },
  playMode: { type: String, default: 'sequence' }
});

const emit = defineEmits([
  'close',
  'toggle-play',
  'prev',
  'next',
  'seek',
  'change-volume',
  'change-play-mode'
]);

// 将相对路径转换为完整访问路径
const trackCoverUrl = computed(() => toAbsoluteUrl(props.track?.coverUrl));

const progressPercent = computed({
  get() { return props.duration ? (props.currentTime / props.duration) * 100 : 0; },
  set(val) { emit('seek', (val / 100) * props.duration); }
});

const volumePercent = computed({
  get() { return props.volume * 100; },
  set(val) { emit('change-volume', val / 100); }
});

const volumeIcon = computed(() => {
  if (props.volume === 0) return VolumeX;
  if (props.volume < 0.5) return Volume1;
  return Volume2;
});

const formatTime = (seconds) => {
  if (!seconds || isNaN(seconds)) return '0:00';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
};

const handleToggleMode = () => {
  const modes = ['sequence', 'loop', 'repeat-one', 'shuffle'];
  const idx = modes.indexOf(props.playMode);
  emit('change-play-mode', modes[(idx + 1) % modes.length]);
};

const handleClose = () => {
  emit('close');
};

// Mock 歌词数据（实际应从后端获取）
const lyrics = ref([
  { time: 0, text: '跳めているばかり' },
  { time: 5, text: '手を伸ばして思い出す' },
  { time: 10, text: '間かれたくない弱音' },
  { time: 15, text: '不器用な僕らは' },
  { time: 20, text: 'いつも遠回り' }
]);

const activeLyricIndex = ref(0);


const onKeydown = (event) => {
  if (event.key === 'Escape' && props.visible) {
    handleClose();
  }
};

onMounted(() => {
  window.addEventListener('keydown', onKeydown);
});

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown);
});

watch(() => props.currentTime, (time) => {
  const index = lyrics.value.findIndex((line, i) => {
    const nextLine = lyrics.value[i + 1];
    return time >= line.time && (!nextLine || time < nextLine.time);
  });
  if (index !== -1) activeLyricIndex.value = index;
});
</script>

<style scoped>
.fullscreen-fade-enter-active,
.fullscreen-fade-leave-active {
  transition: opacity 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.fullscreen-fade-enter-from,
.fullscreen-fade-leave-to {
  opacity: 0;
}

.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background-color: rgba(255, 255, 255, 0.2);
  border-radius: 20px;
}
.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background-color: rgba(255, 255, 255, 0.4);
}
</style>