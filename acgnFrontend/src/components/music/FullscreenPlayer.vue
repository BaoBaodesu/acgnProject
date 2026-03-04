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
      <div
        class="relative z-10 w-full h-full max-w-7xl mx-auto px-8 py-12 flex flex-col items-center justify-center gap-12"
        :class="showLyrics ? 'md:flex-row' : 'md:flex-col'"
      >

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

            <!-- 底部辅助控制：左播放模式，中间音量，右歌词开关 -->
            <div class="flex items-center justify-between pt-4">
              <button @click="handleToggleMode" class="p-2 rounded-full hover:bg-white/10 transition-colors" :title="playMode">
                <Repeat1 v-if="playMode === 'repeat-one'" class="w-5 h-5 text-red-500" />
                <Shuffle v-else-if="playMode === 'shuffle'" class="w-5 h-5 text-red-500" />
                <Repeat v-else-if="playMode === 'loop'" class="w-5 h-5 text-red-500" />
                <Repeat v-else class="w-5 h-5 text-gray-400" />
              </button>

              <div class="flex-1 flex items-center justify-center space-x-2">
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

              <button
                class="p-2 rounded-full transition-all hover:bg-white/10 flex items-center justify-center ml-4"
                :class="showLyrics ? 'text-white bg-white/15' : 'text-white/70'"
                @click.stop="toggleLyricsLayout"
                title="切换歌词视图"
              >
                <ChatBubbleLeftRightIcon class="w-5 h-5" />
              </button>
            </div>
          </div>
        </div>

        <!-- 右侧：歌词区域（可切换显示） -->
        <div
          v-if="showLyrics"
          class="flex-1 md:w-1/2 h-full max-h-[600px] overflow-hidden"
        >
          <div
            ref="lyricsScrollRef"
            class="h-full flex flex-col overflow-y-auto custom-scrollbar px-6 py-8"
          >
            <div
              v-if="lyricsLoading"
              class="flex flex-col items-center justify-center text-gray-400 space-y-4"
            >
              <Music class="w-10 h-10 mx-auto opacity-40" />
              <p class="text-base">歌词加载中...</p>
            </div>
            <div
              v-else-if="!hasLyrics"
              class="flex flex-col items-center justify-center text-gray-500 space-y-4"
            >
              <Music class="w-10 h-10 mx-auto opacity-30" />
              <p class="text-base">暂无歌词</p>
            </div>
            <div
              v-else
              class="flex-1 flex flex-col items-stretch justify-center space-y-2"
            >
              <div
                v-for="(line, index) in lyrics"
                :key="index"
                :ref="setLyricLineRef"
                class="transition-all duration-300 ease-out text-center px-2"
                :class="index === activeLineIndex
                  ? 'text-xl font-semibold text-white tracking-wide'
                  : 'text-base text-gray-400'"
              >
                <span class="inline-block leading-relaxed">
                  {{ line.text }}
                </span>
              </div>
            </div>
          </div>
        </div>

      </div>
    </div>
  </Transition>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue';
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
import { ChatBubbleLeftRightIcon } from '@heroicons/vue/24/outline';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { fetchTrackLyrics } from '@/api/musicApi.js';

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

const showLyrics = ref(false);
const lyrics = ref([]);
const lyricsLoading = ref(false);
const activeLineIndex = ref(-1);
const lyricsScrollRef = ref(null);
const lyricLineEls = ref([]);

const hasLyrics = computed(() => Array.isArray(lyrics.value) && lyrics.value.length > 0);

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

const toggleLyricsLayout = () => {
  showLyrics.value = !showLyrics.value;
};

const setLyricLineRef = (el) => {
  if (el) {
    lyricLineEls.value.push(el);
  }
};

const resetLyricsRefs = () => {
  lyricLineEls.value = [];
};

const scrollToActiveLine = () => {
  const container = lyricsScrollRef.value;
  if (!container) return;
  const index = activeLineIndex.value;
  if (index == null || index < 0 || index >= lyricLineEls.value.length) return;
  const el = lyricLineEls.value[index];
  if (!el || typeof el.scrollIntoView !== 'function') return;
  el.scrollIntoView({
    behavior: 'smooth',
    block: 'center',
  });
};

const updateActiveLyric = () => {
  if (!hasLyrics.value) {
    activeLineIndex.value = -1;
    return;
  }
  const current = props.currentTime || 0;
  let idx = -1;
  for (let i = 0; i < lyrics.value.length; i += 1) {
    const t = lyrics.value[i].timeSeconds;
    if (t == null) {
      continue;
    }
    if (t <= current + 0.2) {
      idx = i;
    } else {
      break;
    }
  }
  activeLineIndex.value = idx;
  scrollToActiveLine();
};

const fetchLyricsForTrack = async (trackId) => {
  lyrics.value = [];
  activeLineIndex.value = -1;
  resetLyricsRefs();
  if (!trackId) {
    return;
  }
  lyricsLoading.value = true;
  try {
    const res = await fetchTrackLyrics(trackId);
    const data = res?.data?.data ?? res?.data ?? res;
    const list = Array.isArray(data?.lines) ? data.lines : [];
    lyrics.value = list.map((item) => ({
      timeSeconds: typeof item.timeSeconds === 'number' ? item.timeSeconds : null,
      text: item.text || '',
    })).filter((item) => item.text);
    activeLineIndex.value = -1;
  } catch (e) {
    lyrics.value = [];
    activeLineIndex.value = -1;
  } finally {
    lyricsLoading.value = false;
  }
};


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

watch(
  () => props.track && (props.track.id || props.track.contentId),
  (val) => {
    const trackId = val;
    if (trackId) {
      fetchLyricsForTrack(trackId);
    } else {
      lyrics.value = [];
      activeLineIndex.value = -1;
      resetLyricsRefs();
    }
  },
  { immediate: true }
);

watch(
  () => props.currentTime,
  () => {
    updateActiveLyric();
  }
);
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
