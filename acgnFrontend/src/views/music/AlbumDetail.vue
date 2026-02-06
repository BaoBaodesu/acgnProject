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

            <button
                @click="handleAddPage"
                class="ml-2 px-4 py-2 rounded-full bg-white border border-gray-200 text-gray-900 text-sm font-semibold hover:bg-gray-50"
            >
              + 添加
            </button>

            <button
                @click="handleStarPage"
                class="p-2 rounded-full bg-white border border-gray-200 hover:bg-gray-50"
                :class="{ 'border-red-200 bg-red-50': isStarred }"
                title="喜爱"
            >
              <StarIcon class="w-5 h-5" :class="isStarred ? 'text-red-600' : 'text-gray-600'" />
            </button>

            <button
                @click="handleDownloadPage"
                class="p-2 rounded-full bg-white border border-gray-200 hover:bg-gray-50"
                title="下载"
            >
              <ArrowDownTrayIcon class="w-5 h-5 text-gray-600" />
            </button>

          </div>
        </div>
      </div>

      <TrackList
          v-if="album.tracks.length"
          :tracks="album.tracks"
          :show-header="true"
          :sortable="false"
          :current-track-id="playerStore.currentTrack?.id"
          :is-playing="playerStore.isPlaying"
          @play-track="handlePlayTrack"
          @pause-track="handlePauseTrack"
          @dblclick-track="handleDblClickTrack"
          @more-click="handleMoreClick"
      />

    </div>

    <div v-else class="flex flex-col items-center justify-center h-64 text-gray-400">
      <div class="text-base font-medium">{{ errorMessage || '暂无专辑内容' }}</div>
      <div class="mt-2 text-sm">请返回上一页或稍后再试</div>
    </div>
  </div>
  <teleport to="body">
    <div v-if="menuState.open" class="fixed inset-0 z-50" @click="closeMenu">
      <div
          class="absolute w-56 bg-white rounded-xl shadow-xl border border-gray-200 py-2"
          :style="{ left: menuState.x + 'px', top: menuState.y + 'px' }"
          @click.stop
      >
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToLibrary">
          加入资料库
        </button>
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuFavorite">
          喜爱
        </button>
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuDownload">
          下载
        </button>
        <div class="my-1 h-px bg-gray-200"></div>
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToPlaylist">
          添加到歌单
        </button>
      </div>
    </div>
  </teleport>

  <teleport to="body">
    <div v-if="playlistPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="playlistPickerOpen=false">
      <div class="w-[520px] max-w-[92vw] bg-white rounded-2xl p-5" @click.stop>
        <div class="text-lg font-bold">添加到歌单</div>

        <div class="mt-3 max-h-64 overflow-y-auto border border-gray-200 rounded-xl">
          <button
              v-for="pl in myPlaylists"
              :key="pl.id"
              class="w-full px-4 py-3 text-left text-sm hover:bg-gray-50 border-b border-gray-100 last:border-b-0"
              @click="handlePickPlaylist(pl.id)"
          >
            {{ pl.title }}
          </button>

          <div v-if="!myPlaylists.length" class="px-4 py-8 text-sm text-gray-500">
            你还没有歌单，可以先创建一个
          </div>
        </div>

        <div class="mt-4 flex items-center gap-2">
          <input
              v-model="newPlaylistTitle"
              class="flex-1 border border-gray-300 rounded-xl px-3 py-2 text-sm"
              placeholder="新建歌单名称"
          />
          <button class="px-4 py-2 rounded-xl bg-gray-900 text-white text-sm" @click="handleCreatePlaylist">
            创建
          </button>
        </div>
      </div>
    </div>
  </teleport>

  <teleport to="body">
    <div v-if="qualityPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="qualityPickerOpen=false">
      <div class="w-[420px] max-w-[92vw] bg-white rounded-2xl p-5" @click.stop>
        <div class="text-lg font-bold">选择音质</div>

        <div class="mt-3 space-y-2">
          <label
              v-for="q in qualityOptions"
              :key="q.value"
              class="flex items-center justify-between px-4 py-3 rounded-xl border border-gray-200 text-sm hover:bg-gray-50 cursor-pointer"
          >
            <span>{{ q.label }}</span>
            <input type="radio" v-model="selectedQuality" :value="q.value" />
          </label>
        </div>

        <div class="mt-4 flex justify-end gap-2">
          <button
              class="px-4 py-2 rounded-xl border border-gray-200 cursor-pointer"
              @click="qualityPickerOpen=false"
          >
            取消
          </button>

          <button
              class="px-4 py-2 rounded-xl bg-gray-900 text-white cursor-pointer"
              @click="doDownload"
          >
            下载
          </button>
        </div>

      </div>
    </div>
  </teleport>
</template>

<script setup>
import { ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { Play } from 'lucide-vue-next';
import { StarIcon, ArrowDownTrayIcon } from '@heroicons/vue/24/outline';
import TrackList from '@/components/music/TrackList.vue';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import {
  getAlbumDetail,
  fetchTrackDetail,
  fetchMyPlaylists,
  createMyPlaylist,
  addTracksToPlaylist,
  addTracksToLibrary,
  favoriteTracks,
} from '@/api/musicApi';

import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';

const route = useRoute();
const playerStore = useMusicPlayerStore();
const loading = ref(false);
const album = ref(null);
const errorMessage = ref('');
const isStarred = ref(false);

const menuState = ref({ open: false, x: 0, y: 0, track: null });

const playlistPickerOpen = ref(false);
const myPlaylists = ref([]);
const newPlaylistTitle = ref('');
const pendingTrackIds = ref([]);

const qualityPickerOpen = ref(false);
const selectedQuality = ref(1);
const pendingDownloadTrackIds = ref([]);

const qualityOptions = [
  { value: 0, label: '标准' },
  { value: 1, label: '高品质' },
  { value: 2, label: '无损' },
];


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

function handlePauseTrack() {
  playerStore.pause();
}
const handleAddPage = async () => {
  if (!album.value?.tracks?.length) return;
  const ids = album.value.tracks.map(t => t.contentId);
  await addTracksToLibrary(ids);
};

const handleStarPage = async () => {
  if (!album.value?.tracks?.length) return;
  const ids = album.value.tracks.map(t => t.contentId);
  await addTracksToLibrary(ids);
  await favoriteTracks(ids);
  isStarred.value = true;
};

const handleDownloadPage = () => {
  if (!album.value?.tracks?.length) return;
  pendingDownloadTrackIds.value = album.value.tracks.map(t => t.contentId);
  qualityPickerOpen.value = true;
};
const closeMenu = () => {
  menuState.value.open = false;
  menuState.value.track = null;
};

const handleMoreClick = ({ track, event }) => {
  const e = event || window.event;
  menuState.value.track = track;
  menuState.value.open = true;
  menuState.value.x = e?.clientX ?? 0;
  menuState.value.y = e?.clientY ?? 0;
};

const onMenuAddToLibrary = async () => {
  const t = menuState.value.track;
  if (!t) return;
  await addTracksToLibrary([t.contentId]);
  closeMenu();
};

const onMenuFavorite = async () => {
  const t = menuState.value.track;
  if (!t) return;
  await favoriteTracks([t.contentId]);
  closeMenu();
};

const onMenuDownload = () => {
  const t = menuState.value.track;
  if (!t) return;
  pendingDownloadTrackIds.value = [t.contentId];
  qualityPickerOpen.value = true;
  closeMenu();
};

const ensureMyPlaylistsLoaded = async () => {
  const res = await fetchMyPlaylists();
  const list = res?.data?.data ?? res?.data ?? [];
  myPlaylists.value = Array.isArray(list) ? list : [];
};

const onMenuAddToPlaylist = async () => {
  const t = menuState.value.track;
  if (!t) return;
  pendingTrackIds.value = [t.contentId];
  await ensureMyPlaylistsLoaded();
  playlistPickerOpen.value = true;
  closeMenu();
};

const handleCreatePlaylist = async () => {
  const title = (newPlaylistTitle.value || '').trim();
  if (!title) return;
  await createMyPlaylist({ title });
  newPlaylistTitle.value = '';
  await ensureMyPlaylistsLoaded();
};

const handlePickPlaylist = async (playlistId) => {
  if (!playlistId) return;
  await addTracksToPlaylist(playlistId, pendingTrackIds.value);
  playlistPickerOpen.value = false;
};
const pickSourceByQuality = (sources, q) => {
  if (!Array.isArray(sources) || !sources.length) return null;
  return sources.find(s => Number(s.qualityLevel) === Number(q)) || sources[0];
};

const downloadByUrl = async (url, filename) => {
  const abs = toAbsoluteUrl(url);
  const resp = await fetch(abs);
  const blob = await resp.blob();
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(a.href);
};

const doDownload = async () => {
  const q = selectedQuality.value;
  const ids = pendingDownloadTrackIds.value || [];
  for (const id of ids) {
    const res = await fetchTrackDetail(id);
    const data = resolvePayload(res);
    const src = pickSourceByQuality(data?.sources || [], q);
    if (!src?.url) continue;
    const ext = (src.format || 'mp3').toLowerCase();
    const name = `${data?.primaryArtistName || ''}-${data?.title || id}.${ext}`.replace(/[\\/:*?"<>|]/g, '_');
    await downloadByUrl(src.url, name);
  }
  qualityPickerOpen.value = false;
};

</script>
