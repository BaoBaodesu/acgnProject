<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="playlistData" class="flex flex-col">

      <template v-if="isAlbumPage">
        <div class="px-6 py-6">
          <div class="flex gap-6 items-start">
            <img
                :src="playlistData.playlist.coverUrl"
                class="h-44 w-44 rounded-2xl object-cover"
                alt=""
            />

            <div class="flex-1">
              <div class="text-2xl font-bold">{{ playlistData.playlist.title }}</div>
              <button
                  v-if="playlistData.playlist.artistId"
                  class="text-gray-400 mt-1 hover:text-red-600 hover:underline transition-colors text-left"
                  type="button"
                  @click="handleArtistClick"
              >
                {{ playlistData.playlist.artistName }}
              </button>
              <div v-else class="text-gray-400 mt-1">
                {{ playlistData.playlist.artistName }}
              </div>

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
                  {{ playlistData.tracks.length }} 首
                </div>

                <button
                    @click="handleAddPage"
                    class="ml-2 px-4 py-2 rounded-full bg-white border border-gray-200 text-gray-900 text-sm font-semibold hover:bg-gray-50"
                >
                  {{ addButtonText }}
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
              v-if="playlistData.tracks.length"
              :tracks="playlistData.tracks"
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
      </template>

      <template v-else>
        <!-- 1. 歌单头部区域 -->
        <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">

        <!-- 背景高斯模糊层 -->
        <div class="absolute inset-0 z-0 overflow-hidden">
          <template v-if="playlistData.playlist.coverUrl">
            <img
                :src="playlistData.playlist.coverUrl"
                class="w-full h-full object-cover blur-3xl opacity-30 scale-125 origin-center"
                alt="bg"
            />
            <div class="absolute inset-0 bg-white/40"></div>
          </template>
          <template v-else>
            <div class="w-full h-full bg-gradient-to-br from-gray-200 via-gray-100 to-gray-300"></div>
            <div class="absolute inset-0 bg-white/35"></div>
          </template>
        </div>

        <div class="relative z-10 max-w-7xl mx-auto px-8 py-10 flex flex-col md:flex-row gap-8 items-start md:items-end">

          <!-- 封面图 -->
          <div class="flex-shrink-0 w-52 h-52 md:w-64 md:h-64 shadow-2xl rounded-xl overflow-hidden bg-gray-200">
            <img
                v-if="playlistData.playlist.coverUrl"
                :src="playlistData.playlist.coverUrl"
                :alt="playlistData.playlist.title"
                class="w-full h-full object-cover"
            />
            <div
                v-else
                class="w-full h-full relative bg-gradient-to-br from-gray-200 via-gray-100 to-gray-300 flex items-center justify-center"
            >
              <StarSolidIcon v-if="isLikedSongsPlaylist" class="w-28 h-28 text-red-500" />
              <div v-else class="absolute inset-0 p-6 flex items-start">
                <div class="text-gray-900 font-black text-2xl leading-tight line-clamp-3">
                  {{ playlistData.playlist.title }}
                </div>
              </div>
            </div>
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
              <!-- 喜爱歌曲：三个点放最左 -->
              <button
                  v-if="isLikedSongsPlaylist"
                  class="p-3 text-gray-500 hover:bg-black/5 rounded-full transition-colors"
                  type="button"
              >
                <MoreHorizontal class="w-6 h-6" />
              </button>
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
                  v-if="!isLikedSongsPlaylist"
                  @click="toggleFavorite"
                  class="p-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  :class="{ 'border-red-200 bg-red-50': isFavorite }"
              >
                <Heart
                    class="w-6 h-6 transition-colors"
                    :class="isFavorite ? 'fill-red-500 text-red-500' : 'text-gray-500 group-hover:text-red-500'"
                />
              </button>

              <button
                  v-if="!isLikedSongsPlaylist"
                  class="p-3 text-gray-500 hover:bg-black/5 rounded-full transition-colors"
                  type="button"
              >
                <MoreHorizontal class="w-6 h-6" />
              </button>

              <button
                  v-if="!isLikedSongsPlaylist"
                  @click="handleAddPage"
                  class="flex items-center px-6 py-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 text-gray-900 rounded-full font-bold shadow-sm hover:shadow-md transition-all active:scale-95"
              >
                {{ addButtonText }}
              </button>

              <button
                  v-if="!isLikedSongsPlaylist"
                  @click="handleStarPage"
                  class="p-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  :class="{ 'border-red-200 bg-red-50': isStarred }"
                  title="喜爱"
              >
                <StarIcon
                    class="w-6 h-6 transition-colors"
                    :class="isStarred ? 'text-red-600' : 'text-gray-500 group-hover:text-red-600'"
                />
              </button>

              <button
                  @click="handleDownloadPage"
                  class="p-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  title="下载"
              >
                <ArrowDownTrayIcon class="w-6 h-6 text-gray-500 group-hover:text-gray-800" />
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
              :is-playing="playerStore.isPlaying"
              @play-track="handlePlayTrack"
              @pause-track="handlePauseTrack"
              @dblclick-track="handleDblClickTrack"
              @more-click="handleMoreClick"
          />
        </div>
      </template>

    </div>

    <div v-else class="flex flex-col items-center justify-center h-64 text-gray-400">
      <div class="text-base font-medium">{{ errorMessage || emptyStateLabel }}</div>
      <div class="mt-2 text-sm">请返回上一页或稍后再试</div>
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

  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import {
  Play,
  Shuffle,
  Heart,
  MoreHorizontal,
  Clock,
  Music2
} from 'lucide-vue-next';
import { StarIcon, ArrowDownTrayIcon } from '@heroicons/vue/24/outline';
import { StarIcon as StarSolidIcon } from '@heroicons/vue/24/solid';
import { ElMessage } from 'element-plus';
import {
  fetchAlbumDetail,
  fetchPlaylistDetail,
  fetchTrackDetail,
  fetchMyPlaylists,
  fetchMyFavoritePlaylists,
  createMyPlaylist,
  addTracksToPlaylist,
  addTracksToLibrary,
  favoriteTracks,
  togglePlaylistFavorite
} from '@/api/musicApi';

import { toAbsoluteUrl } from '@/api/animeApi.js';

// 引入子组件
import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

// 状态
const loading = ref(true);
const playlistData = ref(null); // { playlist, tracks }
const isFavorite = ref(false);
const isAddedToLibrary = ref(false);
const errorMessage = ref('');
const isStarred = ref(false); // 专辑/歌单的“星标喜爱”状态（前端即时反馈）

// 行内三个点菜单（右键菜单）
const menuState = ref({
  open: false,
  x: 0,
  y: 0,
  track: null
});

// “添加到歌单”弹窗
const playlistPickerOpen = ref(false);
const myPlaylists = ref([]);
const newPlaylistTitle = ref('');
const pendingTrackIds = ref([]);

// “下载音质”弹窗
const qualityPickerOpen = ref(false);
const selectedQuality = ref(1); // 默认高品质
const pendingDownloadTrackIds = ref([]);

const qualityOptions = [
  { value: 0, label: '标准' },
  { value: 1, label: '高品质' },
  { value: 2, label: '无损' },
];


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
  albumId: track.albumId,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  primaryArtistId: track.primaryArtistId ?? track.artistId,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl)
});

const isAlbumPage = computed(() => route.name === 'musicAlbumDetail');
const pageTypeLabel = computed(() => (isAlbumPage.value ? '专辑' : '歌单'));
const emptyStateLabel = computed(() => (isAlbumPage.value ? '暂无专辑内容' : '暂无歌单内容'));
const isLikedSongsPlaylist = computed(
  () => !isAlbumPage.value && playlistData.value?.playlist?.title === '喜爱歌曲'
);
const addButtonText = computed(() => {
  if (isAlbumPage.value) {
    return isAddedToLibrary.value ? '已添加' : '+ 添加';
  }
  return isFavorite.value ? '已添加' : '+ 添加';
});

const resolvePayload = (response) => response?.data?.data ?? response?.data ?? response;
const resolveSuccess = (response, fallbackMessage) => {
  if (response?.code && response.code !== 200) {
    throw new Error(response?.message || fallbackMessage);
  }
  return resolvePayload(response);
};

const normalizeIds = (ids = []) => {
  const set = new Set();
  (ids || []).forEach((id) => {
    const parsed = Number(id);
    if (Number.isFinite(parsed)) {
      set.add(parsed);
    }
  });
  return Array.from(set);
};

const extractTrackIds = (tracks = []) => normalizeIds(
  tracks.map(item => item?.contentId ?? item?.id)
);

const getPlaylistDetail = async (id) => {
  loading.value = true;
  errorMessage.value = '';
  const emptyLabel = isAlbumPage.value ? '未找到专辑内容' : '未找到歌单内容';
  const failLabel = isAlbumPage.value ? '获取专辑失败' : '获取歌单失败';
  try {
    const response = isAlbumPage.value
      ? await fetchAlbumDetail(id)
      : await fetchPlaylistDetail(id);
    const data = resolveSuccess(response, failLabel);
    if (!data) {
      playlistData.value = null;
      errorMessage.value = emptyLabel;
      return;
    }
    playlistData.value = {
      playlist: {
        id: data?.id,
        title: data?.title,
        description: data?.description,
        coverUrl: data?.coverUrl ? toAbsoluteUrl(data.coverUrl) : '',
        tags: data?.tags || [],
        artistName: data?.artistName,
        artistId: data?.primaryArtistId ?? data?.artistId,
        trackCount: data?.trackCount ?? (data?.tracks || []).length,
        totalDurationText: formatDurationText(data?.totalDurationSeconds),
        updatedAt: data?.updatedAt
      },
      tracks: (data?.tracks || []).map(mapTrack)
    };
    isFavorite.value = Boolean(data?.favorite ?? data?.favorited ?? data?.isFavorite);
    isAddedToLibrary.value = false;
    if (!playlistData.value?.playlist?.id) {
      playlistData.value = null;
      errorMessage.value = emptyLabel;
    }
    await refreshFavoriteState();
  } catch (error) {
    playlistData.value = null;
    errorMessage.value = error?.message || failLabel;
  } finally {
    loading.value = false;
  }
};

// 监听路由参数变化
watch(
  [() => route.params.id, () => route.name],
  ([newId]) => {
    if (newId) {
      getPlaylistDetail(newId);
    }
  },
  { immediate: true }
);

// ----------------------------------------------------------------
// 交互逻辑

// +添加：专辑 = 批量加入资料库；歌单 = 收藏歌单（加入资料库）
const handleAddPage = async () => {
  if (!playlistData.value?.tracks?.length) return;

  if (isAlbumPage.value) {
    const ids = extractTrackIds(playlistData.value.tracks);
    if (!ids.length) {
      ElMessage.warning('未找到可添加的歌曲');
      return;
    }
    await resolveSuccess(await addTracksToLibrary(ids), '添加到资料库失败');
    isAddedToLibrary.value = true;
    ElMessage.success('已加入资料库');
    await openPlaylistPicker(ids);
  } else {
    // 歌单加入资料库（你后端是 favorite_item 逻辑）
    const res = await togglePlaylistFavorite(playlistData.value.playlist.id, true);
    const nextValue = resolveSuccess(res, '收藏歌单失败');
    isFavorite.value = Boolean(nextValue ?? true);
    isAddedToLibrary.value = true;
    ElMessage.success('已加入资料库');
  }
};

const handleArtistClick = () => {
  const artistId = playlistData.value?.playlist?.artistId;
  if (isAlbumPage.value && artistId) {
    router.push({ name: 'artist-detail', params: { id: String(artistId) } });
  }
};

// 星标喜爱：在“添加”基础上，把全部歌曲按顺序加入“喜爱歌曲”歌单
const handleStarPage = async () => {
  if (!playlistData.value?.tracks?.length) return;
  const ids = extractTrackIds(playlistData.value.tracks);
  if (!ids.length) {
    ElMessage.warning('未找到可喜爱的歌曲');
    return;
  }

  await resolveSuccess(await favoriteTracks(ids), '加入喜爱歌曲失败');

  isStarred.value = true;
  ElMessage.success('已加入喜爱歌曲');
  await loadData();
};

// 下载整张：弹出音质选择
const handleDownloadPage = () => {
  if (!playlistData.value?.tracks?.length) return;
  pendingDownloadTrackIds.value = playlistData.value.tracks.map(t => t.contentId);
  qualityPickerOpen.value = true;
};

const onMenuAddToLibrary = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const ids = normalizeIds([t.contentId ?? t.id]);
  if (!ids.length) {
    ElMessage.warning('未找到可添加的歌曲');
    return;
  }
  await resolveSuccess(await addTracksToLibrary(ids), '加入资料库失败');
  ElMessage.success('已加入资料库');
  closeMenu();
};

const onMenuFavorite = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const ids = normalizeIds([t.contentId ?? t.id]);
  if (!ids.length) {
    ElMessage.warning('未找到可喜爱的歌曲');
    return;
  }
  await resolveSuccess(await favoriteTracks(ids), '加入喜爱歌曲失败');
  ElMessage.success('已加入喜爱歌曲');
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
  const list = resolveSuccess(res, '获取歌单失败') || [];
  myPlaylists.value = Array.isArray(list) ? list : [];
};

const openPlaylistPicker = async (ids) => {
  pendingTrackIds.value = normalizeIds(ids);
  if (!pendingTrackIds.value.length) {
    ElMessage.warning('未找到可添加的歌曲');
    return;
  }
  await ensureMyPlaylistsLoaded();
  playlistPickerOpen.value = true;
};

const onMenuAddToPlaylist = async () => {
  const t = menuState.value.track;
  if (!t) return;
  await openPlaylistPicker([t.contentId ?? t.id]);
  closeMenu();
};

const handleCreatePlaylist = async () => {
  const title = (newPlaylistTitle.value || '').trim();
  if (!title) {
    ElMessage.warning('歌单名称不能为空');
    return;
  }
  try {
    const res = await createMyPlaylist({ title });
    const playlistId = resolveSuccess(res, '创建歌单失败');
    if (!playlistId) {
      throw new Error('创建歌单失败，请先登录后再试');
    }
    newPlaylistTitle.value = '';
    await ensureMyPlaylistsLoaded();
    await playerStore.loadPlaylists();
    ElMessage.success('歌单创建成功');
  } catch (error) {
    ElMessage.error(error?.message || '创建歌单失败');
  }
};

const handlePickPlaylist = async (playlistId) => {
  if (!playlistId) return;
  const ids = normalizeIds(pendingTrackIds.value);
  if (!ids.length) {
    ElMessage.warning('未选择可添加的歌曲');
    return;
  }
  await resolveSuccess(await addTracksToPlaylist(playlistId, ids), '添加到歌单失败');
  ElMessage.success('已添加到歌单');
  playlistPickerOpen.value = false;
};

const pickSourceByQuality = (sources, q) => {
  if (!Array.isArray(sources) || !sources.length) return null;
  const hit = sources.find(s => Number(s.qualityLevel) === Number(q));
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

// ----------------------------------------------------------------
const playAlbumFirst = () => {
  if (!playlistData.value?.tracks?.length) return;
  playerStore.playQueue(playlistData.value.tracks, 0, {
    sourceType: 'album',
    sourceId: playlistData.value.playlist.id
  });
};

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
  if (isAlbumPage.value) {
    const idx = tracks.findIndex((item) => item.id === track?.id);
    if (idx < 0) return;
    playerStore.playQueue(tracks, idx, {
      sourceType: 'album',
      sourceId: playlistData.value.playlist.id
    });
    return;
  }
  playerStore.play(track, tracks);
};

// 暂停当前播放
const handlePauseTrack = () => {
  playerStore.pause();
};

// 双击歌曲行（播放该歌曲）
const handleDblClickTrack = ({ track }) => {
  const { tracks } = playlistData.value;
  // 播放双击的歌曲，并将当前专辑/歌单设置为队列
  if (isAlbumPage.value) {
    const idx = tracks.findIndex((item) => item.id === track?.id);
    if (idx < 0) return;
    playerStore.playQueue(tracks, idx, {
      sourceType: 'album',
      sourceId: playlistData.value.playlist.id
    });
    return;
  }
  playerStore.play(track, tracks);
};

// 收藏
const toggleFavorite = async () => {
  if (isAlbumPage.value || !playlistData.value?.playlist?.id) return;
  const nextValue = !isFavorite.value;
  const res = await togglePlaylistFavorite(playlistData.value.playlist.id, nextValue);
  const result = resolveSuccess(res, '更新收藏状态失败');
  isFavorite.value = typeof result === 'boolean' ? result : nextValue;
  ElMessage.success(isFavorite.value ? '已收藏歌单' : '已取消收藏');
};

// 更多操作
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

const refreshFavoriteState = async () => {
  if (isAlbumPage.value || !playlistData.value?.playlist?.id) return;
  try {
    const res = await fetchMyFavoritePlaylists(1, 200);
    const payload = resolveSuccess(res, '获取收藏列表失败');
    const list = payload?.items || payload?.records || payload?.list || payload || [];
    const normalized = Array.isArray(list) ? list : [];
    const currentId = Number(playlistData.value.playlist.id);
    isFavorite.value = normalized.some(item => Number(item?.id) === currentId);
  } catch (error) {
    // ignore
  }
};

</script>
