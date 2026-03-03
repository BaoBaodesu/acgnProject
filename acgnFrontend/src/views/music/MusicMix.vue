<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>
    <div v-else-if="tracks.length" class="flex flex-col">
      <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">
        <div class="absolute inset-0 z-0 overflow-hidden">
          <template v-if="tracks[0]?.coverUrl">
            <img
              :src="tracks[0].coverUrl"
              class="w-full h-full object-cover blur-3xl opacity-30 scale-125 origin-center"
              alt=""
            />
            <div class="absolute inset-0 bg-white/40"></div>
          </template>
          <template v-else>
            <div class="w-full h-full bg-gradient-to-br from-gray-200 via-gray-100 to-gray-300"></div>
            <div class="absolute inset-0 bg-white/35"></div>
          </template>
        </div>
        <div class="relative z-10 max-w-7xl mx-auto px-6 py-10 md:px-10 md:py-12 flex flex-col md:flex-row gap-8 md:gap-10 items-start md:items-end">
          <div class="flex-shrink-0 w-52 h-52 md:w-64 md:h-64 shadow-2xl rounded-xl overflow-hidden bg-gray-200">
            <img
              v-if="tracks[0]?.coverUrl"
              :src="tracks[0].coverUrl"
              :alt="pageTitle"
              class="w-full h-full object-cover"
            />
            <div v-else class="w-full h-full bg-gradient-to-br from-gray-300 to-gray-400 flex items-center justify-center">
              <Music class="w-28 h-28 text-gray-500" />
            </div>
          </div>
          <div class="flex flex-col flex-1 min-w-0 space-y-3 md:pb-2">
            <div class="text-xs font-bold text-red-600 uppercase tracking-wider">精选</div>
            <h1 class="text-3xl md:text-5xl font-black text-gray-900 tracking-tight leading-tight">
              {{ pageTitle }}
            </h1>
            <p class="text-gray-600 text-sm md:text-base">
              {{ tracks.length }} 首歌曲
            </p>
            <div class="flex items-center gap-3 pt-4">
              <button
                class="flex items-center px-6 py-2.5 bg-red-600 hover:bg-red-700 text-white rounded-lg font-bold shadow-md transition-transform active:scale-95"
                @click="handlePlayAll"
              >
                <Play class="w-5 h-5 mr-2 fill-current" />
                播放
              </button>
            </div>
          </div>
        </div>
      </div>
      <div class="max-w-7xl mx-auto w-full px-4 md:px-10 py-8">
        <TrackList
          :tracks="tracks"
          :show-header="true"
          :sortable="false"
          :current-track-id="playerStore.currentTrack?.id"
          :is-playing="playerStore.isPlaying"
          :liked-track-ids="Array.from(likedTrackIdSet)"
          @play-track="handlePlayTrack"
          @pause-track="handlePauseTrack"
          @dblclick-track="handleDblClickTrack"
          @more-click="() => {}"
        />
      </div>
    </div>
    <div v-else class="flex flex-col items-center justify-center h-64 text-gray-400">
      <div class="text-base font-medium">暂无曲目</div>
      <div class="mt-2 text-sm">请从音乐首页登录后进入专属精选推荐</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { Play, Music } from 'lucide-vue-next';
import TrackList from '@/components/music/TrackList.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchTracksByIds, fetchLibraryTrackIds } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { isTokenValid } from '@/js/auth';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

const loading = ref(true);
const tracks = ref([]);
const likedTrackIdSet = ref(new Set());

const pageTitle = computed(() => route.query?.title || '精选推荐');

const mapTrack = (track) => {
  const artistName = track.primaryArtistName ?? track.artistName;
  const primaryArtistId = track.primaryArtistId ?? track.artistId;
  const artists = Array.isArray(track.artists) && track.artists.length > 0
    ? track.artists.map((a) => ({ id: a.id, name: a.name ?? '' }))
    : (primaryArtistId || artistName ? [{ id: primaryArtistId, name: artistName ?? '' }] : []);
  return {
    id: track.contentId ?? track.id,
    contentId: track.contentId ?? track.id,
    albumId: track.albumId,
    albumContentId: track.albumContentId,
    title: track.title,
    artistName,
    primaryArtistId,
    artists,
    albumName: track.albumTitle ?? track.albumName,
    coverUrl: toAbsoluteUrl(track.coverUrl),
    duration: track.durationSeconds ?? track.duration,
    hasSource: track.hasSource !== false,
  };
};

const loadTracks = async () => {
  if (!isTokenValid()) {
    ElMessage.warning('请登录后查看精选推荐');
    router.replace({ name: 'LoginRegister', query: { redirect: route.fullPath } });
    loading.value = false;
    return;
  }
  const idsStr = route.query?.ids;
  if (!idsStr || typeof idsStr !== 'string') {
    tracks.value = [];
    loading.value = false;
    return;
  }
  const ids = idsStr.split(',').map((s) => s.trim()).filter(Boolean);
  if (ids.length === 0) {
    tracks.value = [];
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    const res = await fetchTracksByIds(ids);
    const data = res?.data ?? res ?? [];
    tracks.value = (Array.isArray(data) ? data : []).map(mapTrack);
    const libRes = await fetchLibraryTrackIds().catch(() => ({}));
    const libIds = libRes?.data ?? libRes ?? [];
    likedTrackIdSet.value = new Set((Array.isArray(libIds) ? libIds : []).map(String));
  } catch {
    tracks.value = [];
  } finally {
    loading.value = false;
  }
};

onMounted(loadTracks);
watch(() => route.query?.ids, loadTracks);

const handlePlayAll = () => {
  if (tracks.value.length) {
    playerStore.setPlayMode('sequence');
    playerStore.play(tracks.value[0], tracks.value);
  }
};

const handlePlayTrack = ({ track }) => {
  if (track) {
    playerStore.setPlayMode('sequence');
    playerStore.play(track, tracks.value);
  }
};

const handlePauseTrack = () => {
  playerStore.pause();
};

const handleDblClickTrack = ({ track }) => {
  if (track) {
    playerStore.setPlayMode('sequence');
    playerStore.play(track, tracks.value);
  }
};
</script>
