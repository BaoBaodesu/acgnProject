<template>
  <div class="px-6 py-6">
    <div v-if="loading" class="flex items-center justify-center h-64">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="album" class="space-y-6">
      <div class="flex gap-6 items-start">
        <img
          :src="album.coverUrl"
          class="h-44 w-44 rounded-2xl object-cover"
          alt=""
        />

        <div class="flex-1">
          <div class="text-2xl font-bold">{{ album.title }}</div>
          <div class="text-gray-400 mt-1">{{ album.artistName }}</div>

          <div class="mt-4 flex items-center gap-3">
            <button
              class="h-12 w-12 rounded-full bg-red-500 flex items-center justify-center"
              type="button"
              @click="playAlbumFirst"
              aria-label="播放专辑"
            >
              <Play class="h-6 w-6 text-white fill-current ml-0.5" />
            </button>

            <div class="text-sm text-gray-400">
              {{ album.tracks.length }} 首
            </div>
          </div>
        </div>
      </div>

      <TrackList
        v-if="album.tracks.length"
        :tracks="album.tracks"
        :show-header="true"
        :sortable="false"
        :current-track-id="playerStore.currentTrack?.id"
        @play-track="handlePlayTrack"
        @dblclick-track="handleDblClickTrack"
      />
    </div>

    <div v-else class="flex flex-col items-center justify-center h-64 text-gray-400">
      <div class="text-base font-medium">{{ errorMessage || '暂无专辑内容' }}</div>
      <div class="mt-2 text-sm">请返回上一页或稍后再试</div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { Play } from 'lucide-vue-next';
import TrackList from '@/components/music/TrackList.vue';
import { getAlbumDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';

const route = useRoute();
const playerStore = useMusicPlayerStore();
const loading = ref(false);
const album = ref(null);
const errorMessage = ref('');

const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl)
});

const resolvePayload = (response) => response?.data?.data ?? response?.data ?? response;

const loadAlbumDetail = async (id) => {
  if (!id) return;
  loading.value = true;
  errorMessage.value = '';
  try {
    const res = await getAlbumDetail(id);
    if (res?.code && res.code !== 200) {
      throw new Error(res?.message || '获取专辑失败');
    }
    const data = resolvePayload(res);
    if (!data) {
      album.value = null;
      errorMessage.value = '未找到专辑内容';
      return;
    }
    album.value = {
      id: data?.id,
      title: data?.title,
      artistName: data?.artistName,
      coverUrl: toAbsoluteUrl(data?.coverUrl),
      tracks: (data?.tracks || []).map(mapTrack)
    };
    if (!album.value?.id) {
      errorMessage.value = '未找到专辑内容';
      album.value = null;
    }
  } catch (error) {
    album.value = null;
    errorMessage.value = error?.message || '加载专辑失败';
  } finally {
    loading.value = false;
  }
};

watch(() => route.params.id, (id) => {
  loadAlbumDetail(id);
}, { immediate: true });

function playAlbumFirst() {
  if (!album.value?.tracks?.length) return;
  playerStore.playQueue(album.value.tracks, 0, { sourceType: 'album', sourceId: album.value.id });
}

function handleDblClickTrack({ track }) {
  const idx = album.value?.tracks?.findIndex((item) => item.id === track?.id) ?? -1;
  if (idx < 0) return;
  playerStore.playQueue(album.value.tracks, idx, { sourceType: 'album', sourceId: album.value.id });
}

function handlePlayTrack({ track }) {
  const idx = album.value?.tracks?.findIndex((item) => item.id === track?.id) ?? -1;
  if (idx < 0) return;
  playerStore.playQueue(album.value.tracks, idx, { sourceType: 'album', sourceId: album.value.id });
}
</script>
