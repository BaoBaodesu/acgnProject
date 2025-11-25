<template>
  <div
      class="group flex flex-col w-44 cursor-pointer"
      @click="handleClick"
  >
    <div class="relative aspect-square w-full mb-3 overflow-hidden rounded-lg bg-gray-200 shadow-sm transition-shadow duration-300 group-hover:shadow-md">

      <img
          v-if="coverUrl"
          :src="coverUrl"
          alt="Cover"
          class="w-full h-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"
          loading="lazy"
      />
      <div v-else class="w-full h-full flex items-center justify-center text-gray-400">
        <Music class="w-12 h-12" />
      </div>

      <div class="absolute inset-0 bg-black/0 transition-colors duration-300 group-hover:bg-black/5"></div>

      <button
          @click="handlePlay"
          class="absolute bottom-3 right-3 w-10 h-10 bg-red-500/90 text-white rounded-full flex items-center justify-center shadow-lg opacity-0 translate-y-2 scale-90 transition-all duration-300 group-hover:opacity-100 group-hover:translate-y-0 group-hover:scale-100 hover:!bg-red-600 hover:!scale-110 focus:outline-none backdrop-blur-sm"
          title="播放"
      >
        <Play class="w-5 h-5 fill-current ml-0.5" />
      </button>

      <div
          v-if="badge"
          class="absolute top-2 left-2 px-2 py-0.5 bg-black/60 backdrop-blur-md rounded text-[10px] font-bold text-white uppercase tracking-wide"
      >
        {{ badge }}
      </div>
    </div>

    <div class="flex flex-col space-y-0.5">
      <h3 class="text-[0.9rem] font-medium text-gray-900 truncate leading-snug group-hover:text-red-600 transition-colors">
        {{ title }}
      </h3>
      <p class="text-xs text-gray-500 truncate">
        {{ description }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { Play, Music } from 'lucide-vue-next';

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
  }
});

const emit = defineEmits(['click', 'play']);

const handleClick = () => {
  emit('click', props.id);
};

const handlePlay = (event) => {
  // 阻止冒泡，避免触发进入详情页
  event.stopPropagation();
  emit('play', props.id);
};
</script>

