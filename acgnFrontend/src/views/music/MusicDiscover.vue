<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50 sticky top-0 bg-white/95 backdrop-blur z-10">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">新发现</h1>
    </div>

    <div v-if="loading" class="flex justify-center items-center h-80">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else class="space-y-2">

      <!-- 顶部双大卡 -->
      <section
        v-if="featuredPlaylist || featuredAlbum"
        class="px-6 sm:px-8 pt-6 pb-2"
      >
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 md:gap-5">
          <!-- 左卡：歌单 -->
          <button
            v-if="featuredPlaylist"
            type="button"
            class="group relative text-left rounded-xl overflow-hidden bg-gray-100 shadow-sm hover:shadow-lg transition-shadow focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-2 cursor-pointer"
            @click="goPlaylist(featuredPlaylist.id)"
          >
            <div class="aspect-[4/3] relative">
              <img
                v-if="featuredPlaylist.coverUrl"
                :src="resolvedUrl(featuredPlaylist.coverUrl)"
                alt=""
                class="absolute inset-0 w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div v-else class="absolute inset-0 bg-gradient-to-br from-rose-400 via-pink-500 to-purple-600" />
              <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/10 to-transparent" />
              <div class="absolute top-3 left-3">
                <span class="text-[11px] font-semibold uppercase tracking-wider text-white/90">歌单已更新</span>
              </div>
              <div class="absolute bottom-0 left-0 right-0 p-4 md:p-5">
                <h3 class="text-lg md:text-xl font-bold text-white drop-shadow-md line-clamp-1">{{ featuredPlaylist.title }}</h3>
                <p v-if="featuredPlaylist.description" class="text-sm text-white/80 mt-0.5 line-clamp-1">{{ featuredPlaylist.description }}</p>
              </div>
            </div>
          </button>

          <!-- 右卡：专辑 -->
          <button
            v-if="featuredAlbum"
            type="button"
            class="group relative text-left rounded-xl overflow-hidden bg-gray-100 shadow-sm hover:shadow-lg transition-shadow focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-2 cursor-pointer"
            @click="goAlbum(featuredAlbum.id)"
          >
            <div class="aspect-[4/3] relative">
              <img
                v-if="featuredAlbum.coverUrl"
                :src="resolvedUrl(featuredAlbum.coverUrl)"
                alt=""
                class="absolute inset-0 w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div v-else class="absolute inset-0 bg-gradient-to-br from-sky-400 via-blue-500 to-indigo-600" />
              <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/10 to-transparent" />
              <div class="absolute top-3 left-3">
                <span class="text-[11px] font-semibold uppercase tracking-wider text-white/90">新 EP</span>
              </div>
              <div class="absolute bottom-0 left-0 right-0 p-4 md:p-5">
                <h3 class="text-lg md:text-xl font-bold text-white drop-shadow-md line-clamp-1">{{ featuredAlbum.title }}</h3>
                <p v-if="featuredAlbum.artistName" class="text-sm text-white/80 mt-0.5 line-clamp-1">{{ featuredAlbum.artistName }}</p>
              </div>
            </div>
          </button>
        </div>
      </section>

      <!-- 最新发行 -->
      <section v-if="newAlbums.length" class="flex flex-col py-6 border-b border-gray-100/50">
        <div class="flex items-end justify-between px-6 sm:px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">最新发行</h2>
          <router-link
            :to="{ name: 'music-albums' }"
            class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors"
          >
            查看全部
            <ChevronRight class="w-4 h-4 ml-0.5 transition-transform group-hover:translate-x-0.5" />
          </router-link>
        </div>
        <div class="px-6 sm:px-8 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-5">
          <MusicCard
            v-for="album in newAlbums"
            :key="album.id"
            v-bind="album"
            @click="goAlbum(album.id)"
            @play="playAlbum(album.id)"
          />
        </div>
      </section>

      <!-- 最新歌曲 -->
      <section v-if="newTracks.length" class="flex flex-col py-6">
        <div class="flex items-end justify-between px-6 sm:px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">最新歌曲</h2>
        </div>
        <div class="px-6 sm:px-8">
          <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-x-6 gap-y-1">
            <div
              v-for="(track, idx) in newTracks"
              :key="track.contentId || track.id"
              role="button"
              tabindex="0"
              class="group flex items-center gap-3 py-2.5 px-2 rounded-lg hover:bg-gray-50 transition-colors text-left w-full cursor-pointer"
              @click="handleRowClick(track)"
              @dblclick.stop="handleRowDblClick(track)"
              @keydown.enter="handleRowClick(track)"
            >
              <div class="relative flex-shrink-0 w-11 h-11 rounded-md overflow-hidden bg-gray-200">
                <img
                  v-if="track.coverUrl"
                  :src="track.coverUrl"
                  alt=""
                  class="w-full h-full object-cover"
                />
                <div v-else class="w-full h-full flex items-center justify-center text-gray-400">
                  <Music2 class="w-5 h-5" />
                </div>
                <button
                  type="button"
                  class="absolute inset-0 flex items-center justify-center bg-black/40 opacity-0 group-hover:opacity-100 transition-opacity rounded-md focus:opacity-100 focus:outline-none"
                  aria-label="播放"
                  @click.stop="handleCoverClick(track)"
                >
                  <PlayIcon v-if="!isTrackPlaying(track)" class="w-6 h-6 text-white" />
                  <PauseIcon v-else class="w-6 h-6 text-white" />
                </button>
              </div>
              <div class="flex-1 min-w-0">
                <div class="text-sm font-medium text-gray-900 truncate">{{ track.title }}</div>
                <div class="text-xs text-gray-500 truncate">{{ track.artistName }}</div>
              </div>
              <button
                type="button"
                class="flex-shrink-0 p-1 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100 opacity-0 group-hover:opacity-100 transition"
                @click.stop="openTrackMenu(track, $event)"
              >
                <EllipsisHorizontalIcon class="w-5 h-5" />
              </button>
            </div>
          </div>
        </div>
      </section>

    </div>

    <!-- 最新歌曲行的操作菜单与弹窗 -->
  <teleport to="body">
    <div v-if="menuState.open" class="fixed inset-0 z-50" @click="closeMenu">
      <div
        class="absolute w-56 bg-white rounded-xl shadow-xl border border-gray-200 py-2"
        :style="{ left: menuState.x + 'px', top: menuState.y + 'px' }"
        @click.stop
      >
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToNext">
          添加到下一曲播放
        </button>
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToLibrary">
          {{ libraryMenuLabel }}
        </button>
        <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuFavorite">
          {{ favoriteMenuLabel }}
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
    <div v-if="playlistPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="playlistPickerOpen = false">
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
    <div v-if="qualityPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="qualityPickerOpen = false">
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
            @click="qualityPickerOpen = false"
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

  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import { ChevronRightIcon as ChevronRight, EllipsisHorizontalIcon, PlayIcon, PauseIcon } from '@heroicons/vue/24/outline';
import { Music2 } from 'lucide-vue-next';
import MusicCard from '@/components/music/MusicCard.vue';
import { ElMessage } from 'element-plus';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import {
  fetchMusicDiscover,
  fetchAlbumDetail,
  fetchTrackDetail,
  fetchMyPlaylists,
  createMyPlaylist,
  addTracksToPlaylist,
  addTracksToLibrary,
  favoriteTracks,
  removeTracksFromLibrary,
  unfavoriteTracks,
} from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { isTokenValid } from '@/js/auth';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const loading = ref(true);
const featuredPlaylist = ref(null);
const featuredAlbum = ref(null);
const newAlbums = ref([]);
const newTracks = ref([]);

const resolvedUrl = (url) => toAbsoluteUrl(url);

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' · '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album',
});

const mapTrack = (track) => {
  const artistName = track.primaryArtistName ?? track.artistName;
  return {
    id: track.contentId ?? track.id,
    contentId: track.contentId ?? track.id,
    albumId: track.albumId,
    albumContentId: track.albumContentId,
    title: track.title,
    artistName,
    primaryArtistId: track.primaryArtistId ?? track.artistId,
    albumName: track.albumTitle ?? track.albumName,
    coverUrl: toAbsoluteUrl(track.coverUrl),
    duration: track.durationSeconds ?? track.duration,
    hasSource: track.hasSource !== false,
  };
};

const loadDiscover = async () => {
  loading.value = true;
  try {
    const res = await fetchMusicDiscover();
    const data = res?.data ?? res ?? {};

    if (data.featuredPlaylist) {
      featuredPlaylist.value = {
        ...data.featuredPlaylist,
        coverUrl: toAbsoluteUrl(data.featuredPlaylist.coverUrl),
      };
    }
    if (data.featuredAlbum) {
      featuredAlbum.value = {
        ...data.featuredAlbum,
        coverUrl: toAbsoluteUrl(data.featuredAlbum.coverUrl),
      };
    }
    newAlbums.value = (data.newAlbums || []).map(mapAlbumCard).slice(0, 10);
    newTracks.value = (data.newTracks || []).map(mapTrack);
  } catch {
    featuredPlaylist.value = null;
    featuredAlbum.value = null;
    newAlbums.value = [];
    newTracks.value = [];
  } finally {
    loading.value = false;
  }
};

onMounted(loadDiscover);

const goPlaylist = (id) => {
  if (id != null) router.push({ name: 'playlist-detail', params: { id } });
};
const goAlbum = (id) => {
  if (id != null) router.push({ name: 'musicAlbumDetail', params: { id } });
};

const playAlbum = async (id) => {
  if (!isTokenValid()) {
    ElMessage.info('请登录后播放');
    return;
  }
  try {
    const response = await fetchAlbumDetail(id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.setPlayMode('sequence');
      playerStore.play(tracks[0], tracks);
    }
  } catch {
    // ignore
  }
};

const isSameTrack = (a, b) => {
  if (!a || !b) return false;
  const aid = a.id ?? a.contentId;
  const bid = b.id ?? b.contentId;
  if (aid == null || bid == null) return false;
  return String(aid) === String(bid);
};

const playTrack = (track) => {
  if (!isTokenValid()) {
    ElMessage.info('请登录后播放');
    return;
  }
  playerStore.setPlayMode('sequence');
  playerStore.play(track, newTracks.value);
};

const handleCoverClick = (track) => {
  if (!isTokenValid()) {
    ElMessage.info('请登录后播放');
    return;
  }
  const current = playerStore.currentTrack;
  if (!current || !isSameTrack(current, track)) {
    playerStore.setPlayMode('sequence');
    playerStore.play(track, newTracks.value);
    return;
  }
  if (playerStore.isPlaying) {
    playerStore.pause();
  } else {
    playerStore.togglePlay();
  }
};

const handleRowClick = (track) => {
  if (!isTokenValid()) {
    ElMessage.info('请登录后播放');
    return;
  }
  const current = playerStore.currentTrack;
  if (current && isSameTrack(current, track)) {
    if (playerStore.isPlaying) {
      playerStore.pause();
    } else {
      playerStore.togglePlay();
    }
    return;
  }
  playerStore.setPlayMode('sequence');
  playerStore.play(track, newTracks.value);
};

const handleRowDblClick = (track) => {
  if (!isTokenValid()) {
    ElMessage.info('请登录后播放');
    return;
  }
  playerStore.setPlayMode('sequence');
  playerStore.play(track, [track]);
};

const isTrackPlaying = (track) => {
  return playerStore.isPlaying && isSameTrack(playerStore.currentTrack, track);
};

const menuState = ref({
  open: false,
  x: 0,
  y: 0,
  track: null,
});

const playlistPickerOpen = ref(false);
const myPlaylists = ref([]);
const newPlaylistTitle = ref('');
const pendingTrackIds = ref([]);

const likedTrackIdSet = ref(new Set());
const libraryTrackIdSet = ref(new Set());

const qualityPickerOpen = ref(false);
const selectedQuality = ref(1);
const pendingDownloadTrackIds = ref([]);

const qualityOptions = [
  { value: 0, label: 'Standard' },
  { value: 1, label: 'High' },
  { value: 2, label: 'Lossless' },
];

const resolvePayload = (response) => response?.data?.data ?? response?.data ?? response;

const resolveSuccess = (response, fallbackMessage) => {
  if (response?.code && response.code !== 200) {
    ElMessage.error(response?.message || fallbackMessage);
    return false;
  }
  return resolvePayload(response);
};

const openTrackMenu = (track, event) => {
  const e = event || window.event;
  menuState.value.track = track;
  menuState.value.open = true;
  menuState.value.x = e?.clientX ?? 0;
  menuState.value.y = e?.clientY ?? 0;
};

const closeMenu = () => {
  menuState.value.open = false;
  menuState.value.track = null;
};

const activeMenuTrackId = computed(() => {
  const t = menuState.value.track;
  return t ? (t.contentId ?? t.id) : null;
});

const activeMenuTrackInLibrary = computed(() => {
  const id = activeMenuTrackId.value;
  if (id == null) return false;
  return libraryTrackIdSet.value.has(String(id));
});

const activeMenuTrackLiked = computed(() => {
  const id = activeMenuTrackId.value;
  if (id == null) return false;
  return likedTrackIdSet.value.has(String(id));
});

const libraryMenuLabel = computed(() =>
  activeMenuTrackInLibrary.value ? '从资料库中移除' : '加入资料库'
);

const favoriteMenuLabel = computed(() =>
  activeMenuTrackLiked.value ? '移除喜爱' : '添加喜爱'
);

const onMenuAddToNext = () => {
  const t = menuState.value.track;
  if (!t) return;
  playerStore.addToNext({
    id: t.contentId ?? t.id,
    contentId: t.contentId ?? t.id,
    title: t.title,
    artistName: t.artistName,
    albumName: t.albumName,
    duration: t.duration,
    coverUrl: t.coverUrl,
    hasSource: t.hasSource,
    sources: t.sources,
  });
  ElMessage.success('已添加到下一曲播放');
  closeMenu();
};

const onMenuAddToLibrary = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const id = t.contentId ?? t.id;
  if (id == null) {
    ElMessage.warning('没有可操作的歌曲');
    return;
  }
  const tidStr = String(id);
  const inLib = libraryTrackIdSet.value.has(tidStr);
  if (inLib) {
    const ok = await resolveSuccess(await removeTracksFromLibrary([tidStr]), '移除失败');
    if (ok === false) {
      closeMenu();
      return;
    }
    libraryTrackIdSet.value.delete(tidStr);
    ElMessage.success('已从资料库移除');
  } else {
    const ok = await resolveSuccess(await addTracksToLibrary([tidStr]), '添加失败');
    if (ok === false) {
      closeMenu();
      return;
    }
    libraryTrackIdSet.value.add(tidStr);
    ElMessage.success('已加入资料库');
  }
  closeMenu();
};

const onMenuFavorite = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const id = t.contentId ?? t.id;
  if (id == null) {
    ElMessage.warning('没有可操作的歌曲');
    return;
  }
  const tidStr = String(id);
  const liked = likedTrackIdSet.value.has(tidStr);
  if (liked) {
    const ok = await resolveSuccess(await unfavoriteTracks([tidStr]), '移除失败');
    if (ok === false) {
      closeMenu();
      return;
    }
    likedTrackIdSet.value.delete(tidStr);
    ElMessage.success('已从喜爱中移除');
  } else {
    const ok = await resolveSuccess(await favoriteTracks([tidStr]), '添加失败');
    if (ok === false) {
      closeMenu();
      return;
    }
    likedTrackIdSet.value.add(tidStr);
    ElMessage.success('已添加到喜爱');
  }
  closeMenu();
};

const ensureMyPlaylistsLoaded = async () => {
  const res = await fetchMyPlaylists();
  const payload = resolveSuccess(res, '获取歌单失败') || [];
  const list = Array.isArray(payload?.items || payload?.records || payload?.list)
    ? payload.items || payload.records || payload.list
    : Array.isArray(payload)
      ? payload
      : [];
  myPlaylists.value = (list || [])
    .map((item) => ({
      id: item?.id ?? item?.playlistId,
      title: item?.title ?? item?.name ?? '',
    }))
    .filter((item) => item.id != null);
};

const openPlaylistPicker = async (ids) => {
  const uniqueIds = [...new Set((ids || []).map((v) => String(v)).filter(Boolean))];
  if (!uniqueIds.length) {
    ElMessage.warning('未选择歌曲');
    return;
  }
  pendingTrackIds.value = uniqueIds;
  await ensureMyPlaylistsLoaded();
  playlistPickerOpen.value = true;
};

const onMenuAddToPlaylist = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const id = t.contentId ?? t.id;
  if (id == null) {
    ElMessage.warning('未选择歌曲');
    return;
  }
  await openPlaylistPicker([id]);
  closeMenu();
};

const handlePickPlaylist = async (playlistId) => {
  if (!playlistId) return;
  const ids = pendingTrackIds.value || [];
  if (!ids.length) {
    ElMessage.warning('未选择歌曲');
    return;
  }
  const ok = await resolveSuccess(await addTracksToPlaylist(playlistId, ids), '添加失败');
  if (ok === false) return;
  ElMessage.success('已添加到歌单');
  playlistPickerOpen.value = false;
};

const handleCreatePlaylist = async () => {
  const title = (newPlaylistTitle.value || '').trim();
  if (!title) {
    ElMessage.warning('请输入歌单名称');
    return;
  }
  const res = await createMyPlaylist({ title });
  const playlistId = resolveSuccess(res, '创建失败');
  if (!playlistId) return;
  newPlaylistTitle.value = '';
  await ensureMyPlaylistsLoaded();
  ElMessage.success('歌单已创建');
};

const pickSourceByQuality = (sources, q) => {
  if (!Array.isArray(sources) || !sources.length) return null;
  const hit = sources.find((s) => Number(s.qualityLevel) === Number(q));
  return hit || sources[0];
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

const onMenuDownload = () => {
  const t = menuState.value.track;
  if (!t) return;
  const id = t.contentId ?? t.id;
  if (id == null) return;
  pendingDownloadTrackIds.value = [id];
  qualityPickerOpen.value = true;
  closeMenu();
};
</script>
