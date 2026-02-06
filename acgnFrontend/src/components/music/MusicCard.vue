<template>
  <div class="group flex flex-col w-44">
    <!-- 封面区域 -->
    <div
        class="relative w-full mb-3 overflow-hidden rounded-lg bg-gray-200 shadow-sm transition-shadow duration-300 group-hover:shadow-md cursor-pointer"
        :class="coverRatioClass"
        @click="goDetail"
    >
      <!-- ratio = 4:5 时，使用：底层模糊 + 上层 1:1 封面 -->
      <template v-if="ratio === '4:5'">
        <!-- 底层模糊背景，撑满 4:5 区域 -->
        <div v-if="resolvedCoverUrl" class="absolute inset-0 overflow-hidden">
          <img
              :src="resolvedCoverUrl"
              alt="Cover blur"
              class="w-full h-full object-cover scale-110 blur-2xl transform-gpu"
              loading="lazy"
              aria-hidden="true"
          />
        </div>

        <!-- 上层 1:1 正方形封面，靠上居中 -->
        <div class="relative z-10 w-full h-full flex justify-center">
          <div class="w-full aspect-square">
            <img
                v-if="resolvedCoverUrl"
                :src="resolvedCoverUrl"
                alt="Cover"
                class="w-full h-full object-cover rounded-lg transition-transform duration-500 ease-out group-hover:scale-105"
                loading="lazy"
            />
            <div
                v-else
                class="w-full h-full flex items-center justify-center text-gray-400 bg-gray-200 rounded-lg"
            >
              <Music class="w-12 h-12" />
            </div>
          </div>
        </div>
      </template>

      <!-- 其它比例：保持原来的整图样式 -->
      <template v-else>
        <div v-if="resolvedCoverUrl" class="absolute inset-0 overflow-hidden">
          <img
              :src="resolvedCoverUrl"
              alt="Cover blur"
              class="w-full h-full object-cover scale-110 blur-xl transform-gpu"
              loading="lazy"
              aria-hidden="true"
          />
        </div>
        <div class="relative z-10 w-full h-full">
          <img
              v-if="resolvedCoverUrl"
              :src="resolvedCoverUrl"
              alt="Cover"
              class="w-full h-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"
              loading="lazy"
          />
          <div
              v-else
              class="w-full h-full flex items-center justify-center text-gray-400"
          >
            <Music class="w-12 h-12" />
          </div>
        </div>
      </template>

      <!-- hover 遮罩 -->
      <div
          class="absolute inset-0 z-20 bg-black/0 transition-colors duration-300 group-hover:bg-black/5"
      ></div>

      <!-- 播放按钮 -->
      <button
          v-if="showCoverButton"
          @click.stop="handleCoverButtonClick"
          class="absolute bottom-3 right-3 z-30 w-10 h-10 bg-red-500/90 text-white rounded-full flex items-center justify-center shadow-lg opacity-0 translate-y-2 scale-90 transition-all duration-300 group-hover:opacity-100 group-hover:translate-y-0 group-hover:scale-100 hover:!bg-red-600 hover:!scale-110 focus:outline-none backdrop-blur-sm"
          :title="props.type === 'album' ? '进入详情' : '播放'"
      >
        <Play class="w-5 h-5 fill-current ml-0.5" />
      </button>

      <!-- 角标 -->
      <div
          v-if="badge"
          class="absolute top-2 left-2 z-30 px-2 py-0.5 bg-black/60 backdrop-blur-md rounded text-[10px] font-bold text-white uppercase tracking-wide"
      >
        {{ badge }}
      </div>
    </div>

    <!-- 文本信息 -->
    <div class="flex flex-col space-y-0.5">
      <h3
          class="text-[0.9rem] font-medium text-gray-900 truncate leading-snug group-hover:text-red-600 transition-colors"
      >
        {{ title }}
      </h3>
      <p class="text-xs text-gray-500 truncate">
        {{ description }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { Play, Music } from 'lucide-vue-next';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const props = defineProps({
  id: {
    type: [String, Number],
    required: true
  },
  coverUrl: {
    type: String,
    default: ''
  },
  title: {
    type: String,
    default: '未知标题'
  },
  description: {
    type: String,
    default: ''
  },
  // 'album' | 'playlist' | 'artist'
  type: {
    type: String,
    default: 'album'
  },
  badge: {
    type: String,
    default: ''
  },
  ratio: {
    type: String,
    default: '1:1'
  }
});

const emit = defineEmits(['click', 'play']);
const router = useRouter();

const ratioClassMap = {
  '1:1': 'aspect-square',
  square: 'aspect-square',
  '3:4': 'aspect-[3/4]',
  '4:5': 'aspect-[4/5]',
  '2:3': 'aspect-[2/3]'
};

const coverRatioClass = computed(
    () => ratioClassMap[props.ratio] || ratioClassMap['1:1']
);

// 将相对路径转换为完整访问路径
const resolvedCoverUrl = computed(() => toAbsoluteUrl(props.coverUrl));
const showCoverButton = computed(() => true);

const goDetail = () => {
  if (props.type === 'album') {
    router.push({ name: 'musicAlbumDetail', params: { id: String(props.id) } });
    return;
  }
  if (props.type === 'playlist') {
    router.push({ name: 'playlist-detail', params: { id: String(props.id) } });
    return;
  }
  if (props.type === 'artist') {
    router.push({ name: 'artist-detail', params: { id: String(props.id) } });
    return;
  }
  emit('click', props.id);
};

const handleCoverButtonClick = () => {
  if (props.type === 'album') {
    goDetail();
    return;
  }
  emit('play', props.id);
};
</script>
