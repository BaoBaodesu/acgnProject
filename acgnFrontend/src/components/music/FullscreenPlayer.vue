<template>
  <Transition name="fullscreen-fade">
    <div
        v-if="visible"
        class="fixed inset-0 z-50 bg-black flex items-center justify-center text-white overflow-hidden"
        @click.self="handleClose"
    >
      <!-- 动态渐变背景层 -->
      <div class="absolute inset-0" :style="backgroundStyle">
        <!-- 流动效果层 -->
        <div class="absolute inset-0 animate-gradient" :style="gradientLayerStyle"></div>
        <!-- 封面模糊层（增强氛围感） -->
        <img
            v-if="trackCoverUrl"
            :src="trackCoverUrl"
            class="w-full h-full object-cover scale-125 blur-[80px] saturate-[1.5] opacity-30"
            alt="background"
        />
      </div>

      <button
          @click="handleClose"
          class="absolute top-6 right-6 z-10 p-2 text-white/50 hover:text-white hover:bg-white/10 rounded-full transition-all"
          title="退出全屏"
      >
        <X class="w-8 h-8" />
      </button>

      <div
          class="relative z-10 w-full h-full max-w-[90rem] mx-auto px-8 py-12 flex flex-col items-center justify-center gap-16"
          :class="showLyrics ? 'md:flex-row md:items-stretch' : 'md:flex-col'"
      >

        <div class="flex flex-col justify-center space-y-10 md:w-5/12 max-w-lg transition-all duration-500" :class="showLyrics ? 'items-start' : 'items-center'">

          <div class="relative w-full aspect-square rounded-2xl overflow-hidden shadow-[0_20px_50px_rgba(0,0,0,0.5)] bg-gray-900 group">
            <img
                v-if="trackCoverUrl"
                :src="trackCoverUrl"
                :alt="track?.title"
                class="w-full h-full object-cover transition-transform duration-700 group-hover:scale-105"
            />
            <div v-else class="w-full h-full flex items-center justify-center text-gray-500">
              <Music class="w-24 h-24" />
            </div>
          </div>

          <div class="space-y-2 w-full px-2" :class="showLyrics ? 'text-left' : 'text-center'">
            <h2 class="text-3xl font-extrabold truncate tracking-tight">{{ track?.title || '未知歌曲' }}</h2>
            <p class="text-xl text-white/70 truncate font-medium">{{ track?.artistName || '未知艺人' }}</p>
          </div>

          <div class="w-full px-2 space-y-6">
            <div class="flex items-center space-x-4">
              <span class="text-xs text-white/50 font-medium w-10">{{ formatTime(currentTime) }}</span>
              <div class="relative flex-1 h-1.5 group cursor-pointer">
                <input
                    type="range"
                    min="0"
                    max="100"
                    step="0.1"
                    v-model="progressPercent"
                    class="absolute inset-0 w-full h-full opacity-0 z-10 cursor-pointer"
                />
                <div class="absolute inset-0 bg-white/20 rounded-full overflow-hidden">
                  <div class="h-full bg-white/80 transition-all duration-150" :style="`width: ${progressPercent}%`"></div>
                </div>
              </div>
              <span class="text-xs text-white/50 font-medium w-10 text-right">{{ formatTime(duration) }}</span>
            </div>

            <div class="flex items-center justify-between px-4">
              <button @click="emit('prev')" class="p-2 text-white/70 hover:text-white transition-colors">
                <SkipBack class="w-8 h-8 fill-current" />
              </button>
              <button
                  @click="emit('toggle-play')"
                  class="p-4 bg-white/20 backdrop-blur-md text-white rounded-full hover:scale-105 hover:bg-white/30 transition-all shadow-lg"
              >
                <component :is="isPlaying ? Pause : Play" class="w-10 h-10 fill-current" />
              </button>
              <button @click="emit('next')" class="p-2 text-white/70 hover:text-white transition-colors">
                <SkipForward class="w-8 h-8 fill-current" />
              </button>
            </div>

            <div class="flex items-center justify-between pt-4 opacity-80 hover:opacity-100 transition-opacity">
              <button @click="handleToggleMode" class="p-2 rounded-full hover:bg-white/10 transition-colors">
                <Repeat1 v-if="playMode === 'repeat-one'" class="w-5 h-5 text-white" />
                <Shuffle v-else-if="playMode === 'shuffle'" class="w-5 h-5 text-white" />
                <Repeat v-else-if="playMode === 'loop'" class="w-5 h-5 text-white" />
                <Repeat v-else class="w-5 h-5 text-white/40" />
              </button>

              <div class="flex-1 flex items-center justify-center space-x-3 max-w-[150px] mx-auto">
                <button @click="emit('change-volume', volume === 0 ? 0.5 : 0)">
                  <component :is="volumeIcon" class="w-5 h-5 text-white/70 hover:text-white transition-colors" />
                </button>
                <div class="relative flex-1 h-1.5 group cursor-pointer">
                  <input
                      type="range"
                      min="0"
                      max="100"
                      v-model="volumePercent"
                      class="absolute inset-0 w-full h-full opacity-0 z-10 cursor-pointer"
                  />
                  <div class="absolute inset-0 bg-white/20 rounded-full overflow-hidden">
                    <div class="h-full bg-white/70" :style="`width: ${volumePercent}%`"></div>
                  </div>
                </div>
              </div>

              <button
                  class="p-2 rounded-full transition-all flex items-center justify-center"
                  :class="showLyrics ? 'bg-white/20 text-white' : 'text-white/60 hover:bg-white/10'"
                  @click.stop="toggleLyricsLayout"
              >
                <ChatBubbleLeftRightIcon class="w-6 h-6" />
              </button>
            </div>
          </div>
        </div>

        <div
            v-if="showLyrics"
            class="flex-1 md:w-7/12 h-full overflow-hidden relative"
        >
          <div
              ref="lyricsScrollRef"
              class="h-full flex flex-col overflow-y-auto hide-scrollbar px-6"
              style="scroll-behavior: smooth;"
          >
            <div class="flex-1 flex flex-col items-start justify-start w-full max-w-2xl pt-[35vh] pb-[40vh]">

              <div v-if="lyricsLoading" class="text-white/40 text-2xl font-bold">
                歌词加载中...
              </div>
              <div v-else-if="!hasLyrics" class="text-white/40 text-2xl font-bold">
                暂无歌词
              </div>

              <template v-else>
                <div v-if="credits.length" class="mb-12 text-sm text-white/40 space-y-2 text-left font-medium">
                  <div v-for="(line, cIndex) in credits" :key="`c-${cIndex}`">
                    {{ line.text }}
                  </div>
                </div>

                <div class="space-y-8 w-full">
                  <div
                      v-for="(line, index) in lyrics"
                      :key="index"
                      :ref="setLyricLineRef"
                      class="transition-all duration-500 ease-out text-left w-full origin-left"
                      :class="getLyricLineClass(index)"
                  >
                    <span class="inline-block leading-normal break-words">
                      {{ line.text }}
                    </span>
                  </div>
                </div>
              </template>
            </div>
          </div>
        </div>

      </div>
    </div>
  </Transition>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref, watch, nextTick } from 'vue';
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
import { useUserStore } from '@/js/user.js';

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

const userStore = useUserStore();

const showLyrics = ref(false);
const lyrics = ref([]);
const credits = ref([]);
const lyricsLoading = ref(false);
const activeLineIndex = ref(-1);
const lyricsScrollRef = ref(null);
const lyricLineEls = ref([]);

// 动态背景颜色状态
const extractedColors = ref({
  primary: 'rgb(30, 30, 30)',
  secondary: 'rgb(60, 60, 60)',
  tertiary: 'rgb(90, 90, 90)'
});
const previousColors = ref(null);
const isTransitioning = ref(false);

const hasLyrics = computed(() => Array.isArray(lyrics.value) && lyrics.value.length > 0);
const isLoggedIn = computed(() => !!userStore.user?.uid);

const LYRICS_PREF_KEY_PREFIX = 'music_fullscreen_lyrics_';

const currentUserPrefKey = computed(() => {
  if (!isLoggedIn.value) return null;
  const uid = String(userStore.user.uid);
  return `${LYRICS_PREF_KEY_PREFIX}${uid}`;
});

// 将相对路径转换为完整访问路径
const trackCoverUrl = computed(() => toAbsoluteUrl(props.track?.coverUrl));

// 动态背景样式（纯色底层）
const backgroundStyle = computed(() => {
  const { primary } = extractedColors.value;
  return {
    backgroundColor: primary || 'rgb(30, 30, 30)',
    transition: isTransitioning.value ? 'background-color 0.8s ease-in-out' : 'none'
  };
});

// 流动渐变层样式
const gradientLayerStyle = computed(() => {
  const { primary, secondary, tertiary } = extractedColors.value;
  return {
    background: `radial-gradient(circle at 30% 30%, ${secondary || primary} 0%, transparent 50%),
                  radial-gradient(circle at 70% 70%, ${tertiary || secondary || primary} 0%, transparent 50%),
                  linear-gradient(135deg, ${primary} 0%, ${secondary || primary} 100%)`,
    backgroundSize: '200% 200%',
    transition: isTransitioning.value ? 'opacity 0.8s ease-in-out' : 'none'
  };
});

// 使用 Canvas API 提取封面主色调
const extractColors = (imageUrl) => {
  return new Promise((resolve) => {
    if (!imageUrl) {
      resolve(null);
      return;
    }
    const img = new Image();
    img.crossOrigin = 'Anonymous';
    img.onload = () => {
      try {
        const canvas = document.createElement('canvas');
        const ctx = canvas.getContext('2d');

        // 缩小图片以提高性能
        const size = 50;
        canvas.width = size;
        canvas.height = size;
        ctx.drawImage(img, 0, 0, size, size);

        const imageData = ctx.getImageData(0, 0, size, size).data;
        const colorCounts = {};

        // 统计颜色出现次数（采样）
        for (let i = 0; i < imageData.length; i += 4) {
          const r = imageData[i];
          const g = imageData[i + 1];
          const b = imageData[i + 2];
          const a = imageData[i + 3];

          // 跳过透明像素
          if (a < 128) continue;

          // 量化颜色（减少到 32 级）
          const qr = Math.floor(r / 32) * 32;
          const qg = Math.floor(g / 32) * 32;
          const qb = Math.floor(b / 32) * 32;
          const key = `${qr},${qg},${qb}`;

          colorCounts[key] = (colorCounts[key] || 0) + 1;
        }

        // 排序并获取主要颜色
        const sortedColors = Object.entries(colorCounts)
          .sort((a, b) => b[1] - a[1])
          .map(([key]) => {
            const [r, g, b] = key.split(',').map(Number);
            return { r, g, b };
          });

        const primary = sortedColors[0];
        const secondary = sortedColors[1];
        const tertiary = sortedColors[2];

        resolve({
          primary: primary ? `rgb(${primary.r}, ${primary.g}, ${primary.b})` : null,
          secondary: secondary ? `rgb(${secondary.r}, ${secondary.g}, ${secondary.b})` : null,
          tertiary: tertiary ? `rgb(${tertiary.r}, ${tertiary.g}, ${tertiary.b})` : null
        });
      } catch (e) {
        console.warn('Color extraction failed:', e);
        resolve(null);
      }
    };
    img.onerror = () => resolve(null);
    img.src = imageUrl;
  });
};

// 当封面变化时提取颜色
const updateBackgroundColors = async (coverUrl) => {
  if (!coverUrl) return;

  // 保存当前颜色作为过渡起始点
  previousColors.value = { ...extractedColors.value };

  const colors = await extractColors(coverUrl);
  if (colors) {
    isTransitioning.value = true;
    extractedColors.value = {
      primary: colors.primary,
      secondary: colors.secondary || colors.primary,
      tertiary: colors.tertiary || colors.secondary || colors.primary
    };
    // 动画结束后关闭过渡标志
    setTimeout(() => {
      isTransitioning.value = false;
    }, 800);
  }
};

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

const saveLyricsPreference = () => {
  if (!isLoggedIn.value || !currentUserPrefKey.value) return;
  try {
    localStorage.setItem(currentUserPrefKey.value, showLyrics.value ? '1' : '0');
  } catch (_) {
    // ignore storage error
  }
};

const toggleLyricsLayout = () => {
  showLyrics.value = !showLyrics.value;
  saveLyricsPreference();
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
  credits.value = [];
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
    const allLines = list.map((item) => ({
      timeSeconds: typeof item.timeSeconds === 'number' ? item.timeSeconds : null,
      text: (item.text || '').trim(),
    })).filter((item) => item.text);

    const headerKeywords = ['作词', '作曲', '编曲', '制作人', 'Producer', 'Arranger'];
    const creditLines = [];
    const lyricLines = [];

    for (const line of allLines) {
      const text = line.text;
      const isHeader = (line.timeSeconds == null || line.timeSeconds <= 5)
        && headerKeywords.some((kw) => text.includes(kw));
      if (isHeader) {
        creditLines.push(line);
      } else {
        lyricLines.push(line);
      }
    }

    credits.value = creditLines;
    lyrics.value = lyricLines;

    activeLineIndex.value = -1;
    // 歌词加载完成后，根据当前播放进度主动对齐一次高亮行，避免暂停状态下不同步
    updateActiveLyric();
  } catch (e) {
    lyrics.value = [];
    credits.value = [];
    activeLineIndex.value = -1;
  } finally {
    lyricsLoading.value = false;
  }
};


// 修改点：增强歌词选中与未选中状态的对比度与排版风格
const getLyricLineClass = (index) => {
  const active = activeLineIndex.value;
  // 无匹配进度时
  if (active === -1) {
    return 'text-3xl md:text-4xl font-bold text-white/50';
  }
  // 当前高亮行：超大字重、纯白、无模糊、略微放大
  if (index === active) {
    return 'text-4xl md:text-5xl font-extrabold text-white tracking-wide scale-[1.02] py-2 drop-shadow-lg';
  }
  // 紧邻的上下行：稍微清晰
  const distance = Math.abs(index - active);
  if (distance === 1) {
    return 'text-3xl md:text-4xl font-bold text-white/40 blur-[0.5px]';
  }
  // 更远的行：增加透明度和模糊度，缩小视觉干扰
  return 'text-3xl md:text-4xl font-bold text-white/20 blur-[1px] hover:text-white/40 transition-all';
};

const loadLyricsPreference = () => {
  if (!isLoggedIn.value || !currentUserPrefKey.value) {
    showLyrics.value = false;
    return;
  }
  try {
    const stored = localStorage.getItem(currentUserPrefKey.value);
    if (stored === '1') {
      showLyrics.value = true;
    } else {
      showLyrics.value = false;
    }
  } catch (_) {
    showLyrics.value = false;
  }
};

const onKeydown = (event) => {
  if (event.key === 'Escape' && props.visible) {
    handleClose();
  }
};

onMounted(() => {
  loadLyricsPreference();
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
      credits.value = [];
      activeLineIndex.value = -1      ;
      resetLyricsRefs();
    }
  },
  { immediate: true }
);

// 监听封面变化，提取颜色
watch(
  () => trackCoverUrl.value,
  (newUrl, oldUrl) => {
    if (newUrl && newUrl !== oldUrl) {
      updateBackgroundColors(newUrl);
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

// 当全屏可见且歌词面板打开时，等待 DOM 渲染完毕后主动滚动到当前行
watch(
  () => props.visible && showLyrics.value,
  (v) => {
    if (v) {
      nextTick(() => {
        updateActiveLyric();
      });
    }
  }
);

watch(
  () => userStore.user && userStore.user.uid,
  () => {
    // 用户切换或退出时，重新加载歌词开关偏好；未登录则恢复默认关闭
    loadLyricsPreference();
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

/* 动态渐变流动效果 */
.animate-gradient {
  animation: gradientFlow 10s ease infinite;
}

@keyframes gradientFlow {
  0% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0% 50%;
  }
}

/* 隐藏滚动条，保留滚动功能 */
.hide-scrollbar {
  -ms-overflow-style: none; /* IE and Edge */
  scrollbar-width: none; /* Firefox */
}
.hide-scrollbar::-webkit-scrollbar {
  display: none; /* Chrome, Safari and Opera */
}
</style>
