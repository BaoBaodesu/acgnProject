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
              <div class="text-xs font-bold text-red-600 uppercase tracking-wider mb-2">Playlist</div>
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
              <span class="w-1 h-1 bg-gray-300 rounded-full hidden sm:block"></span>
              <span class="hidden sm:inline">更新于 {{ playlistData.playlist.updatedAt }}</span>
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
            :sortable="true"
            :current-track-id="playerStore.currentTrack?.id"
            @play-track="handlePlayTrack"
            @more-click="handleMoreClick"
        />
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue';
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

// 引入子组件
import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const playerStore = useMusicPlayerStore();

// 状态
const loading = ref(true);
const playlistData = ref(null); // { playlist, tracks }
const isFavorite = ref(false);

// ----------------------------------------------------------------
// Mock Data Fetching
// ----------------------------------------------------------------

const getPlaylistDetail = async (id) => {
  loading.value = true;
  // 模拟网络延迟
  await new Promise(resolve => setTimeout(resolve, 600));

  // 模拟根据 ID 返回不同数据 (这里只写死一份做演示)
  playlistData.value = {
    playlist: {
      id: id,
      title: '二次元燃曲精选：燃烧你的中二魂',
      description: '精选近年来最热门的 ACG 燃向歌曲，涵盖热血战斗、运动番、机甲番等多种题材。戴上耳机，此刻就是觉醒之时！',
      coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=600&h=600&fit=crop',
      tags: ['ACG', 'J-Pop', 'Rock', '热血'],
      trackCount: 32,
      totalDurationText: '2 小时 15 分钟',
      updatedAt: '2023-11-15'
    },
    tracks: [
      { id: 'p-101', title: 'Idol (アイドル)', artistName: 'YOASOBI', albumName: 'Oshi no Ko', duration: 213, coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=100&h=100&fit=crop' },
      { id: 'p-102', title: 'Kick Back', artistName: 'Kenshi Yonezu', albumName: 'Chainsaw Man', duration: 193, coverUrl: 'https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=100&h=100&fit=crop' },
      { id: 'p-103', title: 'Gurenge (紅蓮華)', artistName: 'LiSA', albumName: 'Demon Slayer', duration: 238, coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=100&h=100&fit=crop' },
      { id: 'p-104', title: 'Mixed Nuts', artistName: 'Official HIGE DANdism', albumName: 'Spy x Family', duration: 213, coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=100&h=100&fit=crop' },
      { id: 'p-105', title: 'Seishun Complex', artistName: 'Kessoku Band', albumName: 'Bocchi the Rock!', duration: 203, coverUrl: 'https://images.unsplash.com/photo-1493225255756-d9584f8606e9?w=100&h=100&fit=crop' },
      { id: 'p-106', title: 'Kaikai Kitan', artistName: 'Eve', albumName: 'Jujutsu Kaisen', duration: 221, coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=100&h=100&fit=crop' },
      { id: 'p-107', title: 'Inferno', artistName: 'Mrs. GREEN APPLE', albumName: 'Fire Force', duration: 214, coverUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=100&h=100&fit=crop' },
      { id: 'p-108', title: 'The Rumbling', artistName: 'SiM', albumName: 'Attack on Titan', duration: 220, coverUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=100&h=100&fit=crop' },
    ]
  };

  loading.value = false;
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

  // 深拷贝并打乱数组 (Fisher-Yates shuffle)
  const shuffledTracks = [...tracks];
  for (let i = shuffledTracks.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffledTracks[i], shuffledTracks[j]] = [shuffledTracks[j], shuffledTracks[i]];
  }

  // 设置随机模式 (或者这里只负责打乱队列，模式依然可以是 sequence，取决于 Store 实现)
  // 为了让 Store 知道我们在“随机播放”，这里显式设置模式
  playerStore.setPlayMode('shuffle');

  // 播放打乱后列表的第一首
  playerStore.play(shuffledTracks[0], shuffledTracks);
};

// 播放单曲 (从列表中点击)
const handlePlayTrack = ({ track, index }) => {
  // 播放点击的歌曲，并将当前歌单设置为队列
  // 注意：这里我们传入原始顺序的 tracks，
  // 这样用户点击第三首时，下一首自然是第四首
  playerStore.play(track, playlistData.value.tracks);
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
