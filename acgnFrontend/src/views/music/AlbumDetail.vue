<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="albumData" class="flex flex-col">
      <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">
        <div class="absolute inset-0 z-0 overflow-hidden">
          <img
            :src="albumData.album.coverUrl"
            class="w-full h-full object-cover blur-3xl opacity-30 scale-125 origin-center"
            alt="bg"
          />
          <div class="absolute inset-0 bg-white/40"></div>
        </div>

        <div class="relative z-10 max-w-7xl mx-auto px-8 py-10 flex flex-col md:flex-row gap-8 items-start md:items-end">
          <div class="flex-shrink-0 w-52 h-52 md:w-64 md:h-64 shadow-2xl rounded-xl overflow-hidden bg-gray-200">
            <img
              :src="albumData.album.coverUrl"
              :alt="albumData.album.title"
              class="w-full h-full object-cover"
            />
          </div>

          <div class="flex flex-col flex-1 min-w-0 space-y-4">
            <div>
              <div class="text-xs font-bold text-red-600 uppercase tracking-wider mb-2">Album</div>
              <h1 class="text-3xl md:text-5xl font-black text-gray-900 tracking-tight leading-tight mb-2">
                {{ albumData.album.title }}
              </h1>
              <p class="text-gray-600 text-sm md:text-base leading-relaxed max-w-3xl">
                {{ albumData.album.artistName || '未知艺人' }}
              </p>
            </div>

            <div class="flex flex-wrap items-center gap-4 text-sm font-medium text-gray-500">
              <span class="flex items-center">
                <Music2 class="w-4 h-4 mr-1.5" />
                {{ albumData.album.trackCount }} 首歌
              </span>
              <span class="w-1 h-1 bg-gray-300 rounded-full"></span>
              <span class="flex items-center">
                <Clock class="w-4 h-4 mr-1.5" />
                {{ albumData.album.totalDurationText }}
              </span>
              <span v-if="albumData.album.releaseDate" class="w-1 h-1 bg-gray-300 rounded-full hidden sm:block"></span>
              <span v-if="albumData.album.releaseDate" class="hidden sm:inline">发行于 {{ albumData.album.releaseDate }}</span>
            </div>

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
            </div>
          </div>
        </div>
      </div>

      <div class="max-w-7xl mx-auto w-full px-8 py-8">
        <TrackList
          :tracks="albumData.tracks"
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
import { ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Play, Shuffle, Clock, Music2 } from 'lucide-vue-next';
import { fetchAlbumDetail } from '@/api/musicApi';

import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const playerStore = useMusicPlayerStore();

const loading = ref(true);
const albumData = ref(null); // { album, tracks }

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
  coverUrl: track.coverUrl
});

const getAlbumDetail = async (id) => {
  loading.value = true;
  try {
    const response = await fetchAlbumDetail(id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    albumData.value = {
      album: {
        id: data?.id,
        title: data?.title,
        coverUrl: data?.coverUrl,
        artistName: data?.artistName,
        releaseDate: data?.releaseDate,
        trackCount: tracks.length,
        totalDurationText: formatDurationText(data?.totalDurationSeconds)
      },
      tracks
    };
  } catch (error) {
    albumData.value = null;
  } finally {
    loading.value = false;
  }
};

watch(() => route.params.id, (newId) => {
  if (newId) {
    getAlbumDetail(newId);
  }
}, { immediate: true });

const handlePlayAll = () => {
  const { tracks } = albumData.value;
  if (!tracks || tracks.length === 0) return;

  playerStore.setPlayMode('sequence');
  playerStore.play(tracks[0], tracks);
};

const handleShufflePlay = () => {
  const { tracks } = albumData.value;
  if (!tracks || tracks.length === 0) return;

  const shuffledTracks = [...tracks];
  for (let i = shuffledTracks.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffledTracks[i], shuffledTracks[j]] = [shuffledTracks[j], shuffledTracks[i]];
  }

  playerStore.setPlayMode('shuffle');
  playerStore.play(shuffledTracks[0], shuffledTracks);
};

const handlePlayTrack = ({ track }) => {
  playerStore.play(track, albumData.value.tracks);
};

const handleMoreClick = ({ track }) => {
  console.log('Track more options:', track.title);
};
</script>
