<template>
  <div class="h-[84px] flex items-center justify-between px-6 border-t border-[#d1d1d1] bg-[#f9f9f9]/85 backdrop-blur-xl select-none transition-all duration-300 z-50">

    <div class="flex items-center w-[30%] min-w-[200px] gap-4">
      <div
          class="relative w-12 h-12 flex-shrink-0 rounded-[6px] overflow-hidden shadow-[0_2px_8px_rgba(0,0,0,0.1)] group bg-gray-200 cursor-pointer"
          @click="handleCoverClick"
      >
        <img
            v-if="trackCoverUrl"
            :src="trackCoverUrl"
            :alt="track.title"
            class="w-full h-full object-cover"
        />
        <div v-else class="w-full h-full flex items-center justify-center text-gray-400 bg-[#e5e5e5]">
          <Music2 class="w-5 h-5" />
        </div>
        <div class="absolute inset-0 bg-black/10 group-hover:bg-black/20 transition-colors flex items-center justify-center opacity-0 group-hover:opacity-100">
          <Maximize2 class="w-5 h-5 text-white drop-shadow-md" />
        </div>
      </div>

      <div class="flex flex-col justify-center overflow-hidden">
        <div class="flex items-center">
          <span v-if="track" class="font-medium text-[14px] text-[#1c1c1e] truncate cursor-default" :title="track.title">
            {{ track.title }}
          </span>
          <span v-else class="font-medium text-[14px] text-gray-400">未播放</span>
        </div>
        <span
          v-if="track"
          class="text-[12px] text-[#8e8e93] truncate cursor-pointer hover:underline hover:text-[#fa233b]"
          :title="track.artistName"
          @click="handleArtistClick"
        >
          {{ track.artistName }}
        </span>
        <span v-else class="text-[12px] text-gray-300">ACGN Music</span>
      </div>
    </div>

    <div class="flex flex-col items-center justify-center w-[40%] max-w-2xl gap-1">
      <div class="flex items-center gap-6 mb-1">
        <button
            @click="toggleShuffle"
            :class="[
              'p-1 transition-colors',
              playMode === 'shuffle' ? 'text-[#fa233b]' : 'text-[#9ca3af] hover:text-[#5e5e5e]'
            ]"
            title="随机播放"
        >
          <Shuffle class="w-[18px] h-[18px]" />
        </button>

        <button
            @click="emit('prev')"
            class="text-[#454545] hover:text-black transition-colors active:scale-95"
            title="上一首"
        >
          <SkipBack class="w-[26px] h-[26px] fill-current" />
        </button>

        <button
            @click="emit('toggle-play')"
            class="bg-[#e5e5e5] hover:bg-[#d4d4d4] text-black rounded-full p-3 transition-all shadow-sm hover:scale-105 active:scale-95 flex items-center justify-center"
            title="播放/暂停"
        >
          <component
              :is="isPlaying ? Pause : Play"
              class="w-[28px] h-[28px] fill-current ml-0.5"
          />
        </button>

        <button
            @click="emit('next')"
            class="text-[#454545] hover:text-black transition-colors active:scale-95"
            title="下一首"
        >
          <SkipForward class="w-[26px] h-[26px] fill-current" />
        </button>

        <button
            @click="toggleRepeat"
            :class="[
              'p-1 transition-colors',
              (playMode === 'repeat-one' || playMode === 'loop') ? 'text-[#fa233b]' : 'text-[#9ca3af] hover:text-[#5e5e5e]'
            ]"
            title="循环播放"
        >
          <Repeat1 v-if="playMode === 'repeat-one'" class="w-[18px] h-[18px]" />
          <Repeat v-else class="w-[18px] h-[18px]" />
        </button>
      </div>

      <div class="flex items-center w-full gap-3 group">
        <span class="text-[11px] text-[#8e8e93] font-mono tabular-nums w-8 text-right">
          {{ formatTime(currentTime) }}
        </span>

        <div class="relative flex-1 h-1 flex items-center group/slider">
          <div class="absolute w-full h-1 bg-[#e5e5e5] rounded-full overflow-hidden">
            <div
                class="h-full bg-[#fa233b] rounded-full"
                :style="{ width: `${progressPercent}%` }"
            ></div>
          </div>
          <input
              type="range"
              min="0"
              max="100"
              step="0.1"
              v-model="progressPercent"
              :disabled="!track"
              class="absolute w-full h-full opacity-0 cursor-pointer z-10"
          />
          <div
              class="absolute h-3 w-3 bg-[#fa233b] rounded-full shadow-[0_2px_4px_rgba(0,0,0,0.2)] pointer-events-none transition-transform scale-0 group-hover/slider:scale-100"
              :style="{ left: `${progressPercent}%`, transform: 'translateX(-50%) scale(' + (isDragging ? 1 : '') + ')' }"
          ></div>
        </div>

        <span class="text-[11px] text-[#8e8e93] font-mono tabular-nums w-8 text-left">
          {{ formatTime(duration) }}
        </span>
      </div>
    </div>

    <div class="flex items-center justify-end w-[30%] min-w-[180px] gap-4">
      <div v-if="qualityOptions.length" class="flex items-center gap-2 text-[12px] text-[#8e8e93]">
        <span>音质</span>
        <select
            class="text-[12px] text-[#1c1c1e] bg-white/80 border border-[#d1d1d1] rounded-md px-2 py-1 focus:outline-none cursor-pointer"
            :value="effectiveQualityLevel ?? qualityOptions[0]?.value"
            @change="onQualityChange"
        >
          <option v-for="item in qualityOptions" :key="item.value" :value="item.value">
            {{ item.label }}
          </option>
        </select>
      </div>

      <div class="flex items-center gap-2 group w-28">
        <button @click="emit('change-volume', volume === 0 ? 0.5 : 0)">
          <component :is="volumeIcon" class="w-5 h-5 text-[#8e8e93] group-hover:text-[#454545]" />
        </button>
        <div class="relative flex-1 h-1 flex items-center">
          <input
              type="range"
              min="0"
              max="100"
              v-model="volumePercent"
              class="absolute z-10 w-full h-1 opacity-0 cursor-pointer"
          />
          <div class="w-full h-1 bg-[#e5e5e5] rounded-full overflow-hidden">
            <div class="h-full bg-[#8e8e93] group-hover:bg-[#454545] transition-colors" :style="{ width: `${volumePercent}%` }"></div>
          </div>
        </div>
      </div>

      <button
          @click="emit('toggle-queue-panel')"
          :class="[
            'p-1.5 rounded-md transition-all',
            isQueueOpen ? 'bg-[#e5e5e5] text-[#fa233b]' : 'hover:bg-[#f0f0f0] text-[#8e8e93]'
          ]"
          title="待播清单"
      >
        <ListMusic class="w-5 h-5" />
      </button>
    </div>

  </div>
</template>

<script setup>
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  Play, Pause, SkipBack, SkipForward,
  Volume2, Volume1, VolumeX,
  ListMusic, Repeat, Repeat1, Shuffle,
  Music2, Maximize2
} from 'lucide-vue-next';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const props = defineProps({
  track: { type: Object, default: null },
  isPlaying: { type: Boolean, default: false },
  currentTime: { type: Number, default: 0 },
  duration: { type: Number, default: 0 },
  playMode: { type: String, default: 'sequence' }, // sequence, repeat-one, shuffle
  volume: { type: Number, default: 0.8 },
  isQueueOpen: { type: Boolean, default: false },
  qualityLevel: { type: Number, default: null }
});

const emit = defineEmits([
  'toggle-play', 'prev', 'next', 'seek',
  'change-volume', 'change-play-mode',
  'toggle-queue-panel', 'toggle-fullscreen',
  'change-quality'
]);

// 将相对路径转换为完整访问路径
const trackCoverUrl = computed(() => toAbsoluteUrl(props.track?.coverUrl));

const isDragging = ref(false);

const progressPercent = computed({
  get() {
    if (!props.duration) return 0;
    return (props.currentTime / props.duration) * 100;
  },
  set(val) {
    emit('seek', (val / 100) * props.duration);
  }
});

const volumePercent = computed({
  get() { return props.volume * 100; },
  set(val) { emit('change-volume', val / 100); }
});

const formatTime = (seconds) => {
  if (!seconds || isNaN(seconds)) return '0:00';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
};

const volumeIcon = computed(() => {
  if (props.volume === 0) return VolumeX;
  if (props.volume < 0.5) return Volume1;
  return Volume2;
});

const QUALITY_LABELS = {
  1: '标准',
  2: '高品质',
  3: '无损',
  4: 'Hi-Res'
};

const router = useRouter();

const qualityOptions = computed(() => {
  const sources = props.track?.sources || [];
  const map = new Map();
  sources.forEach((source) => {
    if (source?.qualityLevel == null) return;
    const label = QUALITY_LABELS[source.qualityLevel] || `音质${source.qualityLevel}`;
    if (!map.has(source.qualityLevel)) {
      map.set(source.qualityLevel, label);
    }
  });
  return Array.from(map.entries())
      .map(([value, label]) => ({ value, label }))
      .sort((a, b) => a.value - b.value);
});

// 根据当前播放的 audioUrl 从 sources 中反推实际音质等级，使下拉展示与真实播放一致
const currentSourceQualityLevel = computed(() => {
  const sources = props.track?.sources || [];
  const audioUrl = props.track?.audioUrl;
  if (!audioUrl || !sources.length) return null;
  const matched = sources.find((s) => s?.url && (s.url === audioUrl || audioUrl.endsWith(s.url) || s.url.endsWith(audioUrl)));
  return matched?.qualityLevel != null ? matched.qualityLevel : null;
});

const effectiveQualityLevel = computed(() => {
  const opts = qualityOptions.value;
  if (!opts.length) return null;
  const inOpts = (val) => opts.some((o) => o.value === val);
  if (currentSourceQualityLevel.value != null && inOpts(currentSourceQualityLevel.value)) {
    return currentSourceQualityLevel.value;
  }
  if (props.qualityLevel != null && inOpts(props.qualityLevel)) {
    return props.qualityLevel;
  }
  return opts[opts.length - 1]?.value ?? opts[0]?.value ?? null;
});

const handleCoverClick = () => {
  emit('toggle-fullscreen');
};

const handleArtistClick = () => {
  const artistId = props.track?.primaryArtistId ?? props.track?.artistId;
  if (artistId) {
    router.push({ name: 'artist-detail', params: { id: String(artistId) } });
  }
};

// 适配 Apple Music 风格的独立按钮逻辑
// 因为后端只支持互斥的 playMode，这里模拟独立开关
const toggleShuffle = () => {
  if (props.playMode === 'shuffle') {
    emit('change-play-mode', 'sequence');
  } else {
    emit('change-play-mode', 'shuffle');
  }
};

const toggleRepeat = () => {
  if (props.playMode === 'sequence') {
    emit('change-play-mode', 'loop');
  } else if (props.playMode === 'loop') {
    emit('change-play-mode', 'repeat-one');
  } else {
    emit('change-play-mode', 'sequence');
  }
};

const onQualityChange = (event) => {
  const value = Number(event.target.value);
  emit('change-quality', Number.isNaN(value) ? null : value);
};
</script>
