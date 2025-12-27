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
import { ref, computed, watch } from 'vue';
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
import { fetchPlaylistDetail } from '@/api/music';
import TrackList from '@/components/music/TrackList.vue';
import { formatDurationText, mapTrackSummary } from '@/js/musicMapper';
import { useMusicPlayback } from '@/js/useMusicPlayback';

const route = useRoute();
const playerStore = useMusicPlayerStore();
const { playTrackById } = useMusicPlayback();

const loading = ref(true);
const playlistData = ref(null);
const isFavorite = ref(false);

const loadPlaylist = async (id) => {
  loading.value = true;
  const res = await fetchPlaylistDetail(id);
  if (res?.code === 200 && res.data) {
    const tracks = (res.data.tracks || []).map(mapTrackSummary);
    playlistData.value = {
      playlist: {
        id: res.data.id,
        title: res.data.title,
        description: res.data.description,
        coverUrl: res.data.coverUrl,
        tags: res.data.tags,
        trackCount: res.data.trackCount,
        totalDurationText: formatDurationText(res.data.totalDurationSeconds),
        updatedAt: '',
      },
      tracks,
    };
  }
  loading.value = false;
};

const playlistTracks = computed(() => playlistData.value?.tracks || []);

watch(() => route.params.id, (newId) => {
  if (newId) {
    loadPlaylist(newId);
  }
}, { immediate: true });

const handlePlayAll = async () => {
  if (!playlistTracks.value.length) return;
  playerStore.setPlayMode('sequence');
  await playTrackById(playlistTracks.value[0].id, playlistTracks.value);
};

const handleShufflePlay = async () => {
  if (!playlistTracks.value.length) return;
  const shuffledTracks = [...playlistTracks.value];
  for (let i = shuffledTracks.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffledTracks[i], shuffledTracks[j]] = [shuffledTracks[j], shuffledTracks[i]];
  }
  playerStore.setPlayMode('shuffle');
  await playTrackById(shuffledTracks[0].id, shuffledTracks);
};

const handlePlayTrack = async ({ track }) => {
  await playTrackById(track.id, playlistTracks.value);
};

const toggleFavorite = () => {
  isFavorite.value = !isFavorite.value;
};

const handleMoreClick = ({ track }) => {
  console.log('Track more options:', track.title);
};

</script>
