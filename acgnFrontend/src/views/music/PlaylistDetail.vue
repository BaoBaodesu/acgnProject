<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="playlistData" class="flex flex-col">

      <!-- 1. 歌单头部区域 -->
      <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">

        <!-- 背景高斯模糊层 -->
        <div class="absolute inset-0 z-0 overflow-hidden">
          <img
              :src="playlistData.playlist.coverUrl"
              class="w-full h-full object-cover blur-3xl opacity-30 scale-125 origin-center"
              alt="bg"
          />
          <div class="absolute inset-0 bg-white/40"></div>
        </div>

        <div class="relative z-10 max-w-7xl mx-auto px-8 py-10 flex flex-col md:flex-row gap-8 items-start md:items-end">

          <!-- 封面图 -->
          <div class="flex-shrink-0 w-52 h-52 md:w-64 md:h-64 shadow-2xl rounded-xl overflow-hidden bg-gray-200">
            <img
                :src="playlistData.playlist.coverUrl"
                :alt="playlistData.playlist.title"
                class="w-full h-full object-cover"
            />
          </div>

          <!-- 文本信息 -->
          <div class="flex flex-col flex-1 min-w-0 space-y-4">

            <div>
              <div class="text-xs font-bold text-red-600 uppercase tracking-wider mb-2">{{ pageTypeLabel }}</div>
              <h1 class="text-3xl md:text-5xl font-black text-gray-900 tracking-tight leading-tight mb-2">
                {{ playlistData.playlist.title }}
              </h1>
              <p class="text-gray-600 text-sm md:text-base line-clamp-2 md:line-clamp-3 leading-relaxed max-w-3xl">
                {{ playlistData.playlist.description }}
              </p>
            </div>

            <!-- Meta 信息 -->
            <div class="flex flex-wrap items-center gap-4 text-sm font-medium text-gray-500">
              <span class="flex items-center">
                <Music2 class="w-4 h-4 mr-1.5" />
                {{ playlistData.playlist.trackCount }} 首歌
              </span>
              <span class="w-1 h-1 bg-gray-300 rounded-full"></span>
              <span class="flex items-center">
                <Clock class="w-4 h-4 mr-1.5" />
                {{ playlistData.playlist.totalDurationText }}
              </span>
              <span v-if="playlistData.playlist.updatedAt" class="w-1 h-1 bg-gray-300 rounded-full hidden sm:block"></span>
              <span v-if="playlistData.playlist.updatedAt" class="hidden sm:inline">更新于 {{ playlistData.playlist.updatedAt }}</span>
            </div>

            <!-- 标签 Chips -->
            <div v-if="playlistData.playlist.tags" class="flex flex-wrap gap-2">
              <span
                  v-for="tag in playlistData.playlist.tags"
                  :key="tag"
                  class="px-2.5 py-0.5 rounded-full bg-black/5 backdrop-blur-sm border border-black/5 text-xs font-semibold text-gray-600"
              >
                {{ tag }}
              </span>
            </div>

            <!-- 操作按钮 -->
            <div class="flex items-center gap-3 pt-2">
              <button
                  @click="handlePlayAll"
                  class="flex items-center px-8 py-3 bg-red-600 hover:bg-red-700 text-white rounded-full font-bold shadow-lg hover:shadow-xl transition-all active:scale-95"
              >
                <Play class="w-5 h-5 mr-2 fill-current" />
                播放全部
              </button>

              <button
                  @click="handleShufflePlay"
                  class="flex items-center px-6 py-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 text-gray-900 rounded-full font-bold shadow-sm hover:shadow-md transition-all active:scale-95"
              >
                <Shuffle class="w-5 h-5 mr-2" />
                随机播放
              </button>

              <button
                  @click="toggleFavorite"
                  class="p-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  :class="{ 'border-red-200 bg-red-50': isFavorite }"
              >
                <Heart
                    class="w-6 h-6 transition-colors"
                    :class="isFavorite ? 'fill-red-500 text-red-500' : 'text-gray-500 group-hover:text-red-500'"
                />
              </button>

              <button class="p-3 text-gray-500 hover:bg-black/5 rounded-full transition-colors">
                <MoreHorizontal class="w-6 h-6" />
              </button>
            </div>

          </div>
        </div>
      </div>

      <!-- 2. 歌曲列表区域 -->
      <div class="max-w-7xl mx-auto w-full px-8 py-8">
        <TrackList
            :tracks="playlistData.tracks"
            :show-header="true"
            :sortable="false"
            :current-track-id="playerStore.currentTrack?.id"
            @play-track="handlePlayTrack"
            @dblclick-track="handleDblClickTrack"
            @more-click="handleMoreClick"
        />
      </div>

    </div>

    <div v-else class="flex flex-col items-center justify-center h-64 text-gray-400">
      <div class="text-base font-medium">{{ errorMessage || '暂无歌单内容' }}</div>
      <div class="mt-2 text-sm">请返回上一页或稍后再试</div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import {
  Play,
  Shuffle,
  Heart,
  MoreHorizontal,
  Clock,
  Music2
} from 'lucide-vue-next';
import { fetchAlbumDetail, fetchPlaylistDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

// 引入子组件
import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const playerStore = useMusicPlayerStore();

// 状态
const loading = ref(true);
const playlistData = ref(null); // { playlist, tracks }
const isFavorite = ref(false);
const errorMessage = ref('');

const formatDurationText = (seconds) => {
  if (!seconds || Number.isNaN(Number(seconds))) return '-:-';
  const totalMinutes = Math.round(seconds / 60);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (hours > 0) {
    return `${hours} 小时 ${minutes} 分钟`;
  }
  return `${minutes} 分钟`;
};

const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl)
});

const pageTypeLabel = computed(() => (route.name === 'musicAlbumDetail' ? 'Album' : 'Playlist'));

const resolvePayload = (response) => response?.data?.data ?? response?.data ?? response;

const getPlaylistDetail = async (id) => {
  loading.value = true;
  errorMessage.value = '';
  try {
    const response = route.name === 'musicAlbumDetail'
      ? await fetchAlbumDetail(id)
      : await fetchPlaylistDetail(id);
    if (response?.code && response.code !== 200) {
      throw new Error(response?.message || '获取歌单失败');
    }
    const data = resolvePayload(response);
    if (!data) {
      playlistData.value = null;
      errorMessage.value = '未找到歌单内容';
      return;
    }
    playlistData.value = {
      playlist: {
        id: data?.id,
        title: data?.title,
        description: data?.description,
        coverUrl: toAbsoluteUrl(data?.coverUrl),
        tags: data?.tags || [],
        trackCount: data?.trackCount ?? (data?.tracks || []).length,
        totalDurationText: formatDurationText(data?.totalDurationSeconds),
        updatedAt: data?.updatedAt
      },
      tracks: (data?.tracks || []).map(mapTrack)
    };
    if (!playlistData.value?.playlist?.id) {
      playlistData.value = null;
      errorMessage.value = '未找到歌单内容';
    }
  } catch (error) {
    playlistData.value = null;
    errorMessage.value = error?.message || '加载歌单失败';
  } finally {
    loading.value = false;
  }
};

// 监听路由参数变化
watch(() => route.params.id, (newId) => {
  if (newId) {
    getPlaylistDetail(newId);
  }
}, { immediate: true });

// ----------------------------------------------------------------
// 交互逻辑
// ----------------------------------------------------------------

// 播放全部
const handlePlayAll = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;

  // 设置顺序播放模式
  playerStore.setPlayMode('sequence');
  // 播放第一首，并设置整个列表为队列
  playerStore.play(tracks[0], tracks);
};


// 随机播放
const handleShufflePlay = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;

  // 设置随机模式
  playerStore.setPlayMode('shuffle');

  // 打乱数组（Fisher-Yates shuffle）
  const shuffledTracks = [...tracks];
  for (let i = shuffledTracks.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffledTracks[i], shuffledTracks[j]] = [shuffledTracks[j], shuffledTracks[i]];
  }

  // 播放打乱后列表的第一首
  playerStore.play(shuffledTracks[0], shuffledTracks);
};

// 单击歌曲行（不播放，仅用于显示）
const handlePlayTrack = ({ track }) => {
  const { tracks } = playlistData.value;
  if (!tracks || !tracks.length) return;
  playerStore.play(track, tracks);
};

// 双击歌曲行（播放该歌曲）
const handleDblClickTrack = ({ track }) => {
  const { tracks } = playlistData.value;
  // 播放双击的歌曲，并将当前专辑/歌单设置为队列
  playerStore.play(track, tracks);
};

// 收藏
const toggleFavorite = () => {
  isFavorite.value = !isFavorite.value;
};

// 更多操作
const handleMoreClick = ({ track }) => {
  console.log('Track more options:', track.title);
};

</script>
