<template>
  <div
    class="group flex flex-col"
    :class="variant === 'apple' ? 'max-w-[192px] w-full' : 'max-w-[176px] w-full'"
  >
    <template v-if="variant === 'apple'">
      <div
        class="relative w-full overflow-hidden rounded-2xl shadow-lg cursor-pointer
               transition-all duration-300 group-hover:shadow-2xl group-hover:scale-[1.02]"
        style="aspect-ratio: 3/4;"
        @click="goDetail"
      >
        <div class="absolute inset-0 overflow-hidden">
          <img
            v-if="resolvedCoverUrl"
            :src="resolvedCoverUrl"
            alt=""
            aria-hidden="true"
            class="w-full h-full object-cover scale-125 blur-2xl brightness-75 saturate-150 transform-gpu"
            loading="lazy"
          />
          <div v-else class="w-full h-full bg-gradient-to-br from-gray-700 to-gray-900" />
        </div>

        <div
          class="absolute top-0 left-0 right-0 overflow-hidden"
          style="height: 75%;"
        >
          <img
            v-if="resolvedCoverUrl"
            :src="resolvedCoverUrl"
            :alt="title"
            class="w-full h-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"
            loading="lazy"
          />
          <div v-else class="w-full h-full flex items-center justify-center">
            <StarSolidIcon v-if="isLikedPlaylist" class="w-16 h-16 text-red-400 drop-shadow-lg" />
            <Music v-else class="w-12 h-12 text-white/50" />
          </div>
        </div>

        <div
          class="absolute left-0 right-0 pointer-events-none"
          style="top: 58%; height: 18%;
                 background: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,0.5) 100%);"
        />

        <div
          class="absolute bottom-0 left-0 right-0"
          style="height: 28%;
                 backdrop-filter: blur(20px) saturate(1.6) brightness(0.5);
                 -webkit-backdrop-filter: blur(20px) saturate(1.6) brightness(0.5);
                 background: rgba(8, 8, 12, 0.45);"
        >
          <div class="mx-3 border-t border-white/10" />

          <div class="px-3 pt-2 pb-3 flex flex-col gap-1">
            <h3 class="text-[0.8rem] font-semibold text-white leading-snug line-clamp-1 drop-shadow">
              {{ title }}
            </h3>
            <p class="text-[0.68rem] text-white/60 leading-snug line-clamp-2">
              {{ description }}
            </p>
          </div>
        </div>

        <div
          v-if="badge"
          class="absolute top-2.5 right-2.5 z-30 px-2 py-0.5 rounded-md
                 text-[10px] font-bold text-white uppercase tracking-wide"
          style="background: rgba(0,0,0,0.50); backdrop-filter: blur(8px);"
        >
          {{ badge }}
        </div>

        <div
          class="absolute inset-0 z-20 bg-black/0 transition-colors duration-300
                 group-hover:bg-black/10 pointer-events-none rounded-2xl"
        />

        <button
          v-if="showCoverButton"
          @click.stop="handleCoverButtonClick"
          class="absolute z-30 w-9 h-9 bg-red-500/90 text-white rounded-full
                 flex items-center justify-center shadow-xl
                 opacity-0 translate-y-2 scale-90
                 transition-all duration-300
                 group-hover:opacity-100 group-hover:translate-y-0 group-hover:scale-100
                 hover:!bg-red-600 hover:!scale-110 focus:outline-none"
          style="right: 0.65rem; bottom: calc(28% + 0.65rem);"
        >
          <Play class="w-4 h-4 fill-current ml-0.5" />
        </button>
      </div>
    </template>

    <template v-else>
      <div
        class="relative w-full mb-3 overflow-hidden rounded-lg bg-gray-200 shadow-sm
               transition-shadow duration-300 group-hover:shadow-md cursor-pointer"
        :class="coverRatioClass"
        @click="goDetail"
      >
        <template v-if="ratio === '4:5'">
          <div v-if="resolvedCoverUrl" class="absolute inset-0 overflow-hidden">
            <img
              :src="resolvedCoverUrl"
              alt="Cover blur"
              class="w-full h-full object-cover scale-110 blur-2xl transform-gpu"
              loading="lazy"
              aria-hidden="true"
            />
          </div>
          <div class="relative z-10 w-full h-full flex justify-center">
            <div class="w-full aspect-square">
              <img
                v-if="resolvedCoverUrl"
                :src="resolvedCoverUrl"
                alt="Cover"
                class="w-full h-full object-cover rounded-lg transition-transform duration-500 ease-out group-hover:scale-105"
                loading="lazy"
              />
              <div v-else class="w-full h-full rounded-lg overflow-hidden">
                <div
                  v-if="isPlaylist"
                  class="w-full h-full relative bg-gradient-to-br from-gray-200 via-gray-100 to-gray-300"
                >
                  <div v-if="isLikedPlaylist" class="absolute inset-0 flex items-center justify-center">
                    <StarSolidIcon class="w-20 h-20 text-red-500" />
                  </div>
                  <div v-else class="absolute inset-0 p-4 flex items-start">
                    <div class="text-gray-900 font-extrabold text-lg leading-tight line-clamp-3">
                      {{ title }}
                    </div>
                  </div>
                </div>
                <div v-else class="w-full h-full flex items-center justify-center text-gray-400 bg-gray-200">
                  <Music class="w-12 h-12" />
                </div>
              </div>
            </div>
          </div>
        </template>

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
            <div v-else class="w-full h-full">
              <div
                v-if="isPlaylist"
                class="w-full h-full relative bg-gradient-to-br from-gray-200 via-gray-100 to-gray-300 flex items-center justify-center"
              >
                <StarSolidIcon v-if="isLikedPlaylist" class="w-20 h-20 text-red-500" />
                <div v-else class="absolute inset-0 p-4 flex items-start">
                  <div class="text-gray-900 font-extrabold text-lg leading-tight line-clamp-3">
                    {{ title }}
                  </div>
                </div>
              </div>
              <div v-else class="w-full h-full flex items-center justify-center text-gray-400">
                <Music class="w-12 h-12" />
              </div>
            </div>
          </div>
        </template>

        <div
          class="absolute inset-0 z-20 bg-black/0 transition-colors duration-300 group-hover:bg-black/5"
        />

        <button
          v-if="showCoverButton"
          @click.stop="handleCoverButtonClick"
          class="absolute bottom-3 right-3 z-30 w-10 h-10 bg-red-500/90 text-white rounded-full
                 flex items-center justify-center shadow-lg
                 opacity-0 translate-y-2 scale-90
                 transition-all duration-300
                 group-hover:opacity-100 group-hover:translate-y-0 group-hover:scale-100
                 hover:!bg-red-600 hover:!scale-110 focus:outline-none backdrop-blur-sm"
          :title="props.type === 'album' ? '进入详情' : '播放'"
          style="cursor: pointer;"
        >
          <Play class="w-5 h-5 fill-current ml-0.5" />
        </button>

        <div
          v-if="badge"
          class="absolute top-2 left-2 z-30 px-2 py-0.5 bg-black/60 backdrop-blur-md rounded
                 text-[10px] font-bold text-white uppercase tracking-wide"
        >
          {{ badge }}
        </div>
      </div>

      <div class="flex flex-col space-y-0.5">
        <h3
          class="text-[0.9rem] font-medium text-gray-900 truncate leading-snug
                 group-hover:text-red-600 transition-colors"
        >
          {{ title }}
        </h3>
        <p class="text-xs text-gray-500 truncate">
          {{ description }}
        </p>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { Play, Music } from 'lucide-vue-next';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { StarIcon as StarSolidIcon } from '@heroicons/vue/24/solid';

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
  },
  variant: {
    type: String,
    default: 'default'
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

const coverRatioClass = computed(() => ratioClassMap[props.ratio] || ratioClassMap['1:1']);

const isPlaylist = computed(() => props.type === 'playlist');
const isLikedPlaylist = computed(() => isPlaylist.value && props.title === '喜爱歌曲');

const resolvedCoverUrl = computed(() => (props.coverUrl ? toAbsoluteUrl(props.coverUrl) : ''));
const showCoverButton = computed(() => true);

const goDetail = () => {
  if (props.type === 'track') return;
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
  emit('play', props.id);
};
</script>
