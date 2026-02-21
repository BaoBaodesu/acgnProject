<template>
  <div
      class="group flex items-center py-2 px-4 rounded-md select-none transition-colors duration-200 hover:bg-gray-100/60 cursor-default"
      :class="{ 'bg-gray-100/80': active }"
      @dblclick="handleDblClick"
      @contextmenu.prevent="handleContextMenu"
  >

    <div class="w-10 flex-none flex items-center justify-center mr-2 text-sm text-gray-400 font-medium">

      <div v-if="active" class="flex items-center justify-center text-red-600 relative">
        <!-- 正在播放时：悬停显示暂停按钮 -->
        <div v-if="isPlaying" class="hidden group-hover:block cursor-pointer" @click="handlePause">
          <Pause class="w-4 h-4 fill-current" />
        </div>
        <!-- 正在播放动画 -->
        <div :class="{ 'block group-hover:hidden': isPlaying, 'block': !isPlaying }">
          <AudioLines class="w-4 h-4 animate-pulse" />
        </div>
        <!-- 未播放时悬停显示播放按钮 -->
        <div v-if="!isPlaying" class="hidden group-hover:block cursor-pointer" @click="handlePlay">
          <Play class="w-4 h-4 fill-current" />
        </div>
      </div>

      <div v-else class="flex items-center justify-center w-full h-full relative">
        <span class="block group-hover:hidden tabular-nums w-full text-right pr-1">
          {{ showIndex ? index + 1 : '' }}
        </span>
        <button
            class="hidden group-hover:flex items-center justify-center text-gray-800 hover:text-red-600 transition-colors cursor-pointer"
            @click="handlePlay"
            title="播放"
        >
          <Play class="w-4 h-4 fill-current ml-0.5" />
        </button>
      </div>
    </div>

    <div class="flex-1 min-w-0 pr-4 flex flex-col justify-center">
      <div
          class="text-sm font-medium truncate"
          :class="active ? 'text-red-600' : 'text-gray-900'"
      >
        {{ track.title }}
      </div>
    </div>

    <div class="w-1/4 hidden md:block pr-4 text-sm truncate">
      <button
          v-if="track.primaryArtistId || track.artistId"
          class="text-gray-500 hover:text-red-600 hover:underline transition-colors text-left truncate w-full cursor-pointer"
          :title="track.artistName"
          @click.stop="handleArtistClick"
      >
        {{ track.artistName }}
      </button>
      <span v-else class="text-gray-500" :title="track.artistName">
        {{ track.artistName }}
      </span>
    </div>

    <div class="w-1/4 hidden lg:block pr-4 text-sm truncate">
      <button
          v-if="track.albumId"
          class="text-gray-500 hover:text-gray-800 hover:underline transition-colors text-left truncate w-full cursor-pointer"
          :title="track.albumName"
          @click.stop="handleAlbumClick"
      >
        {{ track.albumName }}
      </button>
      <span v-else class="text-gray-500" :title="track.albumName">{{ track.albumName || '-' }}</span>
    </div>

    <div class="w-16 flex-none flex items-center justify-end text-sm text-gray-400 font-mono">
      <span class="block group-hover:hidden">
        {{ formattedDuration }}
      </span>

      <button
          class="hidden group-hover:block p-1 text-gray-400 hover:text-gray-800 rounded-full hover:bg-gray-200 transition-colors"
          @click.stop="handleMore($event)"
          title="更多操作"
      >
        <MoreHorizontal class="w-4 h-4" />
      </button>
    </div>

  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { Play, Pause, AudioLines, MoreHorizontal } from 'lucide-vue-next';

const props = defineProps({
  track: {
    type: Object,
    required: true
  },
  index: {
    type: Number,
    required: true
  },
  active: {
    type: Boolean,
    default: false
  },
  isPlaying: { // 补充：用于区分是仅仅选中还是正在播放
    type: Boolean,
    default: false
  },
  showIndex: {
    type: Boolean,
    default: true
  }
});


const emit = defineEmits(['play', 'pause', 'more-click', 'dblclick']);
const router = useRouter();

// 格式化时长
const formattedDuration = computed(() => {
  if (!props.track.duration) return '-:-';
  const m = Math.floor(props.track.duration / 60);
  const s = Math.floor(props.track.duration % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
});

const handlePlay = (e) => {
  e.stopPropagation();
  emit('play', props.track);
};

const handlePause = (e) => {
  e.stopPropagation();
  emit('pause', props.track);
};

const handleDblClick = () => {
  emit('dblclick', props.track);
};

const handleMore = (e) => {
  e.stopPropagation();
  emit('more-click', { track: props.track, event: e });
};

const handleContextMenu = (e) => {
  emit('more-click', { track: props.track, event: e });
};

const handleArtistClick = () => {
  const artistId = props.track.primaryArtistId
    ?? props.track.artistId
    ?? (Array.isArray(props.track.artistIds) ? props.track.artistIds[0] : null);
  if (artistId) {
    router.push({ name: 'artist-detail', params: { id: String(artistId) } });
  }
};

const handleAlbumClick = () => {
  const albumId = props.track.albumContentId ?? props.track.albumId;
  if (albumId != null) {
    router.push({ name: 'musicAlbumDetail', params: { id: String(albumId) } });
  }
};

</script>
