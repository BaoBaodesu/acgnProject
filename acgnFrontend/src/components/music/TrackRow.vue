<template>
  <div
      class="group flex items-center py-2 px-4 rounded-md select-none transition-colors duration-200 cursor-default"
      :class="[
        active ? 'bg-gray-100/80' : 'hover:bg-gray-100/60',
        !hasSource && 'opacity-70 cursor-not-allowed'
      ]"
      :title="!hasSource ? '暂无音源' : undefined"
      @dblclick="handleDblClick"
      @contextmenu.prevent="handleContextMenu"
  >

    <div class="w-6 flex-none flex items-center justify-center mr-1 shrink-0">
      <HeartIcon v-if="isLiked" class="w-4 h-4 text-red-500 shrink-0" />
    </div>

    <div class="w-10 flex-none flex items-center justify-center mr-2 text-sm text-gray-400 font-medium">

      <div v-if="active" class="flex items-center justify-center text-red-600 relative">
        <!-- 正在播放时：悬停显示暂停按钮 -->
        <div v-if="isPlaying && hasSource" class="hidden group-hover:block cursor-pointer" @click="handlePause">
          <Pause class="w-4 h-4 fill-current" />
        </div>
        <!-- 正在播放动画 -->
        <div :class="{ 'block group-hover:hidden': isPlaying && hasSource, 'block': !isPlaying || !hasSource }">
          <AudioLines class="w-4 h-4 animate-pulse" />
        </div>
        <!-- 未播放时悬停显示播放按钮 -->
        <div v-if="!isPlaying && hasSource" class="hidden group-hover:block cursor-pointer" @click="handlePlay">
          <Play class="w-4 h-4 fill-current" />
        </div>
        <div v-if="!isPlaying && !hasSource" class="hidden group-hover:flex items-center justify-center" title="暂无音源">
          <Play class="w-4 h-4 fill-current text-gray-300" />
        </div>
      </div>

      <div v-else class="flex items-center justify-center w-full h-full relative">
        <span class="block group-hover:hidden tabular-nums w-full text-right pr-1">
          {{ showIndex ? index + 1 : '' }}
        </span>
        <button
            v-if="hasSource"
            class="hidden group-hover:flex items-center justify-center text-gray-800 hover:text-red-600 transition-colors cursor-pointer"
            @click="handlePlay"
            title="播放"
        >
          <Play class="w-4 h-4 fill-current ml-0.5" />
        </button>
        <span v-else class="hidden group-hover:flex items-center justify-center text-gray-300" title="暂无音源">
          <Play class="w-4 h-4 fill-current ml-0.5" />
        </span>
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

    <div class="w-1/4 hidden md:block pr-4 text-sm truncate min-w-0">
      <span v-if="displayArtists.length === 0" class="text-gray-500" :title="track.artistName">{{ track.artistName || '-' }}</span>
      <span v-else class="inline-flex flex-wrap items-center gap-x-0.5 truncate">
        <template v-for="(a, i) in displayArtists" :key="a.id ?? i">
          <button
              v-if="a.id"
              class="text-gray-500 hover:text-red-600 hover:underline transition-colors cursor-pointer shrink-0"
              :title="a.name"
              @click.stop="handleArtistClick(a.id)"
          >
            {{ a.name || '-' }}
          </button>
          <span v-else class="text-gray-500 shrink-0">{{ a.name || '-' }}</span>
          <span v-if="i < displayArtists.length - 1" class="text-gray-400 shrink-0"> / </span>
        </template>
      </span>
    </div>

    <div class="w-1/4 hidden lg:block pr-4 text-sm truncate">
      <button
          v-if="track.albumContentId || track.albumId"
          class="text-gray-500 hover:text-gray-800 hover:underline transition-colors text-left truncate w-full cursor-pointer"
          :title="track.albumName"
          @click.stop="handleAlbumClick"
      >
        {{ track.albumName || '-' }}
      </button>
      <span v-else class="text-gray-500" :title="track.albumName">{{ track.albumName || '-' }}</span>
    </div>

    <div class="w-24 flex-none flex items-center justify-end gap-2 text-sm text-gray-400 font-mono">
      <span class="block tabular-nums">
        {{ formattedDuration }}
      </span>

      <button
          class="p-1 text-gray-400 rounded-full transition-all opacity-0 group-hover:opacity-100 hover:text-gray-800 hover:bg-gray-200"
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
import { HeartIcon } from '@heroicons/vue/24/solid';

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
  },
  /** 该曲目是否已加入喜爱歌单，为 true 时在行最左侧显示小爱心 */
  isLiked: {
    type: Boolean,
    default: false
  }
});


const emit = defineEmits(['play', 'pause', 'more-click', 'dblclick']);
const router = useRouter();

// 格式化时长
const hasSource = computed(() => props.track.hasSource !== false);

/** 用于展示与点击的艺人列表：多艺人用 track.artists；单条且名含 " / " 时拆成多段，每人单独链接 */
const displayArtists = computed(() => {
  const t = props.track;
  if (Array.isArray(t.artists) && t.artists.length > 0) {
    const list = t.artists.map((a) => ({ id: a.id, name: (a.name ?? '').trim() }));
    if (list.length === 1 && list[0].name && list[0].name.includes(' / ')) {
      return list[0].name.split(' / ').map((part, i) => ({
        id: i === 0 ? list[0].id : null,
        name: part.trim()
      })).filter((a) => a.name);
    }
    return list;
  }
  const id = t.primaryArtistId ?? t.artistId;
  const name = (t.artistName ?? t.primaryArtistName ?? '').trim();
  if (!name) return [];
  if (name.includes(' / ')) {
    return name.split(' / ').map((part, i) => ({
      id: i === 0 ? (id ?? null) : null,
      name: part.trim()
    })).filter((a) => a.name);
  }
  return [{ id: id ?? null, name }];
});

const formattedDuration = computed(() => {
  const raw = props.track.duration ?? props.track.durationSeconds;
  const seconds = Number(raw);
  if (!Number.isFinite(seconds) || seconds <= 0) return '-:-';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
});

const handlePlay = (e) => {
  e.stopPropagation();
  if (!hasSource.value) return;
  emit('play', props.track);
};

const handlePause = (e) => {
  e.stopPropagation();
  emit('pause', props.track);
};

const handleDblClick = () => {
  if (!hasSource.value) return;
  emit('dblclick', props.track);
};

const handleMore = (e) => {
  e.stopPropagation();
  emit('more-click', { track: props.track, event: e });
};

const handleContextMenu = (e) => {
  emit('more-click', { track: props.track, event: e });
};

const handleArtistClick = (artistId) => {
  const id = artistId ?? props.track.primaryArtistId ?? props.track.artistId
    ?? (Array.isArray(props.track.artistIds) ? props.track.artistIds[0] : null);
  if (id) {
    router.push({ name: 'artist-detail', params: { id: String(id) } });
  }
};

const handleAlbumClick = () => {
  const albumId = props.track.albumContentId ?? props.track.albumId;
  if (albumId != null) {
    router.push({ name: 'musicAlbumDetail', params: { id: String(albumId) } });
  }
};

</script>
