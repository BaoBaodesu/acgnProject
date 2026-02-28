<template>
  <div class="w-full flex flex-col">

    <div
        v-if="showHeader"
        class="flex items-center px-4 pb-2 mb-1 border-b border-gray-200/60 text-xs font-medium text-gray-500 uppercase tracking-wider sticky top-0 bg-white/95 backdrop-blur z-10"
    >
      <div class="w-6 flex-none mr-1 shrink-0"></div>
      <div class="w-10 flex-none text-center mr-2">#</div>

      <div
          class="flex-1 cursor-pointer hover:text-gray-800 transition-colors"
          @click="handleSort('title')"
      >
        标题
      </div>

      <div
          class="w-1/4 hidden md:block cursor-pointer hover:text-gray-800 transition-colors"
          @click="handleSort('artist')"
      >
        艺人
      </div>

      <div
          class="w-1/4 hidden lg:block cursor-pointer hover:text-gray-800 transition-colors"
          @click="handleSort('album')"
      >
        专辑
      </div>

      <div class="w-16 flex-none text-right pr-10">
        <Clock class="w-4 h-4 ml-auto" />
      </div>
    </div>

    <div class="flex flex-col pb-10">
      <TrackRow
          v-for="(track, index) in tracks"
          :key="track.id || index"
          :track="track"
          :index="index"
          :active="currentTrackId === track.id"
          :is-playing="props.isPlaying && currentTrackId === track.id"
          :is-liked="isTrackLiked(track)"
          @play="onPlay(track, index)"
          @pause="onPause(track, index)"
          @dblclick="onDblClick(track, index)"
          @more-click="onMoreClick($event, index)"
      />

      <div v-if="tracks.length === 0" class="py-10 text-center text-gray-400 text-sm">
        没有找到歌曲
      </div>
    </div>

  </div>
</template>

<script setup>
import { computed } from 'vue';
import { Clock } from 'lucide-vue-next';
import TrackRow from './TrackRow.vue';

const props = defineProps({
  tracks: {
    type: Array,
    default: () => []
  },
  showHeader: {
    type: Boolean,
    default: true
  },
  sortable: {
    type: Boolean,
    default: false
  },
  // 用于判定哪一行高亮
  currentTrackId: {
    type: [String, Number],
    default: null
  },
  isPlaying: {
    type: Boolean,
    default: false
  },
  /** 已加入喜爱歌单的曲目 id 列表，用于在行最左侧显示爱心 */
  likedTrackIds: {
    type: Array,
    default: () => []
  }
});

const likedSet = computed(() => {
  const ids = props.likedTrackIds || [];
  return new Set(ids.map((id) => String(id)).filter(Boolean));
});

function isTrackLiked(track) {
  const id = track.contentId ?? track.id;
  return id != null && likedSet.value.has(String(id));
}

const emit = defineEmits(['play-track', 'pause-track', 'dblclick-track', 'more-click', 'sort-change']);

// 处理排序点击
const handleSort = (field) => {
  if (!props.sortable) return;
  // 简单起见，这里只传出字段名，具体排序逻辑（升序/降序）由父组件维护
  emit('sort-change', { field });
};

// 事件转发
const onPlay = (track, index) => {
  emit('play-track', { track, index });
};

const onPause = (track, index) => {
  emit('pause-track', { track, index });
};

const onDblClick = (track, index) => {
  emit('dblclick-track', { track, index });
};

const onMoreClick = (payload, index) => {
  const track = payload?.track ?? props.tracks[index];
  const event = payload?.event;
  emit('more-click', { track, index, event });
};

</script>
