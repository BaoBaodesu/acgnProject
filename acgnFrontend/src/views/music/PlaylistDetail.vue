<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="playlistData" class="flex flex-col">

      <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">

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

        <div class="relative z-10 max-w-7xl mx-auto px-6 py-10 md:px-10 md:py-12 flex flex-col md:flex-row gap-8 md:gap-10 items-start md:items-end">

          <div class="flex-shrink-0 w-52 h-52 md:w-64 md:h-64 shadow-2xl rounded-xl overflow-hidden bg-gray-200 group">
            <img
                v-if="playlistData.playlist.coverUrl"
                :src="playlistData.playlist.coverUrl"
                :alt="playlistData.playlist.title"
                class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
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

          <div class="flex flex-col flex-1 min-w-0 space-y-3 md:pb-2">

            <div>
              <div class="text-xs font-bold text-red-600 uppercase tracking-wider mb-1">
                {{ pageTypeLabel }}
              </div>
              <h1 class="text-3xl md:text-5xl font-black text-gray-900 tracking-tight leading-tight mb-1">
                {{ playlistData.playlist.title }}
              </h1>

              <!-- 专辑页：响应式多艺人展示 -->
              <div
                  v-if="isAlbumPage && albumHeaderArtists.length"
                  class="mt-2 text-base sm:text-lg md:text-2xl font-medium text-red-600"
              >
                <div class="flex flex-wrap items-center gap-x-1 gap-y-1">
                  <template v-for="(artist, index) in albumHeaderArtists" :key="artist.id ?? index">
                    <button
                        v-if="artist.id"
                        class="hover:underline focus:outline-none cursor-pointer"
                        @click="router.push({ name: 'artist-detail', params: { id: String(artist.id) } })"
                    >
                      {{ artist.name }}
                    </button>
                    <span v-else>{{ artist.name }}</span>
                    <span
                        v-if="index < albumHeaderArtists.length - 1"
                        class="mx-0.5 text-red-600/80 select-none"
                    >
                      、<!-- 分隔符仿主流音乐 App 样式 -->
                    </span>
                  </template>
                </div>
              </div>

              <p v-else-if="playlistData.playlist.description" class="text-gray-600 text-sm md:text-base line-clamp-2 mt-2 max-w-2xl font-medium">
                {{ playlistData.playlist.description }}
              </p>
            </div>

            <div class="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs md:text-sm font-bold text-gray-500 uppercase tracking-wide">
               <span v-if="isAlbumPage && playlistData.playlist.tags && playlistData.playlist.tags.length" class="text-gray-500">
                {{ playlistData.playlist.tags[0] }}
               </span>
              <span v-if="isAlbumPage && playlistData.playlist.publishYear" class="before:content-['·'] before:mx-1 before:text-gray-400">
                 {{ playlistData.playlist.publishYear }}
               </span>
              <span :class="{'before:content-[\'·\'] before:mx-1 before:text-gray-400': isAlbumPage}">
                {{ playlistData.playlist.trackCount }} 首歌曲
              </span>
              <span class="before:content-['·'] before:mx-1 before:text-gray-400">
                {{ playlistData.playlist.totalDurationText }}
              </span>
              <span v-if="!isAlbumPage && playlistData.playlist.updatedAt" class="hidden sm:inline before:content-['·'] before:mx-1 before:text-gray-400">
                更新于 {{ playlistData.playlist.updatedAt }}
              </span>
            </div>

            <div class="flex items-center gap-3 pt-4">
              <button
                  @click="handlePlayAll"
                  class="flex items-center px-6 py-2.5 bg-red-600 hover:bg-red-700 text-white rounded-lg font-bold shadow-md transition-transform active:scale-95"
              >
                <Play class="w-5 h-5 mr-2 fill-current" />
                播放
              </button>

              <button
                  @click="handleShufflePlay"
                  class="flex items-center px-6 py-2.5 bg-red-600 hover:bg-red-700 text-white rounded-lg font-bold shadow-md transition-transform active:scale-95"
              >
                <Shuffle class="w-5 h-5 mr-2" />
                随机播放
              </button>

              <button
                  v-if="!isLikedSongsPlaylist"
                  @click="handleAddPage"
                  class="p-2.5 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 text-gray-900 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 ml-2"
                  :title="(isAddedToLibrary || isFavorite) ? (isAlbumPage ? '从资料库移除' : '已收藏') : (isAlbumPage ? '加入资料库' : '收藏歌单')"
              >
                <CheckSolidIcon v-if="isAddedToLibrary || isFavorite" class="w-5 h-5 text-red-600" />
                <PlusIcon v-else class="w-5 h-5 text-red-600" />
              </button>

              <button
                  v-if="!isLikedSongsPlaylist && !isAlbumPage"
                  @click="toggleFavorite"
                  class="p-2.5 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  :class="{ 'border-red-200 bg-red-50': isFavorite }"
              >
                <HeartSolidIcon v-if="isFavorite" class="w-5 h-5 text-red-500" />
                <HeartIcon v-else class="w-5 h-5 text-gray-500 group-hover:text-red-500 transition-colors" />
              </button>

              <button
                  v-if="isAlbumPage"
                  @click="handleStarPage"
                  class="p-2.5 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  :class="{ 'border-red-200 bg-red-50': isStarred }"
                  :title="isStarred ? '从喜爱中移除' : '添加所有到喜爱'"
              >
                <HeartSolidIcon v-if="isStarred" class="w-5 h-5 text-red-500" />
                <HeartIcon v-else class="w-5 h-5 text-gray-500 group-hover:text-red-500 transition-colors" />
              </button>

              <button
                  @click="handleDownloadPage"
                  class="p-2.5 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  title="下载"
              >
                <ArrowDownTrayIcon class="w-5 h-5 text-red-600" />
              </button>

              <button
                  class="p-2.5 text-gray-500 hover:bg-black/5 rounded-full transition-colors"
                  type="button"
                  @click="handleMoreClick()"
              >
                <MoreHorizontal class="w-6 h-6" />
              </button>

            </div>

            <!-- 关联内容按钮（仅专辑模式） -->
            <div v-if="isAlbumPage && albumRelationButtons.length" class="flex flex-wrap items-center gap-3 pt-3">
              <button
                v-for="rel in albumRelationButtons"
                :key="rel.type"
                class="inline-flex items-center px-4 py-2 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 text-gray-900 rounded-full text-sm font-medium shadow-sm hover:shadow-md transition-all active:scale-95"
                @click="router.push(rel.route)"
              >
                {{ rel.label }}
              </button>
            </div>

            <!-- 关联艺人（仅专辑模式） -->
            <div v-if="isAlbumPage && albumRelatedArtists.length" class="pt-3">
              <div class="text-xs font-bold text-gray-500 uppercase tracking-wider mb-2">相关艺人</div>
              <div class="flex flex-wrap gap-3">
                <button
                  v-for="artist in albumRelatedArtists"
                  :key="artist.id"
                  class="flex items-center gap-2 px-3 py-1.5 bg-white/60 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95"
                  @click="router.push('/music/artist/' + artist.id)"
                >
                  <img
                    :src="toAbsoluteUrl(artist.avatar)"
                    class="w-6 h-6 rounded-full object-cover"
                    alt=""
                  />
                  <span class="text-sm font-medium text-gray-900">{{ artist.name }}</span>
                </button>
              </div>
            </div>

          </div>
        </div>
      </div>

      <div class="max-w-7xl mx-auto w-full px-4 md:px-10 py-8">
        <TrackList
            :tracks="playlistData.tracks"
            :show-header="true"
            :sortable="false"
            :current-track-id="playerStore.currentTrack?.id"
            :is-playing="playerStore.isPlaying"
            :liked-track-ids="Array.from(likedTrackIdSet)"
            @play-track="handlePlayTrack"
            @pause-track="handlePauseTrack"
            @dblclick-track="handleDblClickTrack"
            @more-click="handleMoreClick"
        />
      </div>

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
import { useUserStore } from '@/js/user';
import { getToken } from '@/js/auth.js';
import {
  Play,
  Shuffle,
  MoreHorizontal,
  Clock,
  Music2
} from 'lucide-vue-next';
import { StarIcon, ArrowDownTrayIcon, PlusIcon, CheckIcon, HeartIcon } from '@heroicons/vue/24/outline';
import { StarIcon as StarSolidIcon, HeartIcon as HeartSolidIcon, CheckIcon as CheckSolidIcon } from '@heroicons/vue/24/solid';
import { ElMessage } from 'element-plus';
import {
  fetchAlbumDetail,
  fetchPlaylistDetail,
  fetchTrackDetail,
  fetchMyPlaylists,
  fetchMyFavoritePlaylists,
  createMyPlaylist,
  addTracksToPlaylist,
  removeTracksFromPlaylist,
  addTracksToLibrary,
  removeTracksFromLibrary,
  favoriteTracks,
  unfavoriteTracks,
  togglePlaylistFavorite
} from '@/api/musicApi';

import { toAbsoluteUrl } from '@/api/animeApi.js';
import { getContentRelations, getAlbumRelatedArtists, CONTENT_TYPE_LABEL, CONTENT_TYPE_ROUTE } from '@/api/contentRelationApi';

// 引入子组件
import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();
const userStore = useUserStore();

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
const likedTrackIdSet = ref(new Set());
const libraryTrackIdSet = ref(new Set());

// “下载音质”弹窗
const qualityPickerOpen = ref(false);
const selectedQuality = ref(1); // 默认高品质
const pendingDownloadTrackIds = ref([]);

const qualityOptions = [
  { value: 0, label: 'Standard' },
  { value: 1, label: 'High' },
  { value: 2, label: 'Lossless' },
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

const mapTrack = (track) => {
  const hasSource = track.hasSource !== false;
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
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl),
  hasSource,
};
};

const isAlbumPage = computed(() => route.name === 'musicAlbumDetail');
const pageTypeLabel = computed(() => (isAlbumPage.value ? '专辑' : '歌单'));
const emptyStateLabel = computed(() => (isAlbumPage.value ? '暂无专辑内容' : '暂无歌单内容'));

const albumRelations = ref([]);
const albumRelatedArtists = ref([]);
const albumHeaderArtists = computed(() => {
  if (!isAlbumPage.value) return [];

  // 1）优先使用后端返回的关联艺人（有完整 id）
  const related = (albumRelatedArtists.value || [])
    .map((a) => ({
      id: a?.id,
      name: (a?.name || '').trim()
    }))
    .filter((a) => a.name);
  if (related.length) {
    return related;
  }

  // 2）兜底使用专辑上的 artistName 字符串，按常见分隔符拆分
  const rawName = (playlistData.value?.playlist?.artistName || '').trim();
  if (!rawName) return [];
  const primaryId = playlistData.value?.playlist?.artistId;

  // 兼容 “ / ”、“、”、“,” 等分隔形式
  const parts = rawName.includes(' / ')
    ? rawName.split(' / ')
    : rawName.split(/[、,，]/);

  return parts
    .map((part, index) => ({
      id: index === 0 ? (primaryId ?? null) : null,
      name: part.trim()
    }))
    .filter((a) => a.name);
});
const albumRelationButtons = computed(() =>
  albumRelations.value.map(r => ({
    type: r.target_type,
    label: '相关' + (CONTENT_TYPE_LABEL[r.target_type] || ''),
    route: (CONTENT_TYPE_ROUTE[r.target_type] || '/') + String(r.target_id ?? ''),
  }))
);

const loadAlbumRelations = async (id) => {
  if (!isAlbumPage.value || !id) return;
  try {
    const res = await getContentRelations(id);
    albumRelations.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : []);
  } catch (e) {
    albumRelations.value = [];
  }
};

const loadAlbumRelatedArtists = async (id) => {
  if (!isAlbumPage.value || !id) return;
  try {
    const res = await getAlbumRelatedArtists(id);
    albumRelatedArtists.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : []);
  } catch (e) {
    albumRelatedArtists.value = [];
  }
};
const isLikedSongsPlaylist = computed(
    () => !isAlbumPage.value && playlistData.value?.playlist?.title === '喜爱歌曲'
);
const addButtonText = computed(() => {
  if (isAlbumPage.value) {
    return isAddedToLibrary.value ? '已添加' : '添加';
  }
  return isFavorite.value ? '已收藏' : '收藏';
});

const activeMenuTrackId = computed(() => menuState.value.track?.contentId ?? menuState.value.track?.id);
const activeMenuTrackLiked = computed(() => activeMenuTrackId.value != null && likedTrackIdSet.value.has(String(activeMenuTrackId.value)));
const favoriteMenuLabel = computed(() => {
  if (isLikedSongsPlaylist.value) {
    return activeMenuTrackLiked.value ? '移除喜爱' : '添加喜爱';
  }
  return activeMenuTrackLiked.value ? '已喜爱' : '添加喜爱';
});

const activeMenuTrackInLibrary = computed(() => activeMenuTrackId.value != null && libraryTrackIdSet.value.has(String(activeMenuTrackId.value)));
const libraryMenuLabel = computed(() => activeMenuTrackInLibrary.value ? '从资料库中移除' : '加入资料库');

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

const normalizePlaylistList = (list = []) => (
    (Array.isArray(list) ? list : []).map((item) => ({
      ...item,
      id: item?.id ?? item?.playlistId,
      title: item?.title ?? item?.name ?? ''
    })).filter((item) => item.id != null)
);

const extractTrackIds = (tracks = []) => normalizeIds(
    tracks.map(item => item?.contentId ?? item?.id)
);
/** 提取曲目 id 为字符串数组，用于 API 请求，避免大 contentId 在 JS 中精度丢失 */
const extractTrackIdStrings = (tracks = []) => [
  ...new Set(
    (tracks || [])
      .map((item) => {
        const id = item?.contentId ?? item?.id;
        return id != null ? String(id) : null;
      })
      .filter(Boolean)
  )
];

const getPlaylistDetail = async (id) => {
  loading.value = true;
  errorMessage.value = '';
  const emptyLabel = isAlbumPage.value ? '未找到专辑' : '未找到歌单';
  const failLabel = isAlbumPage.value ? '加载专辑失败' : '加载歌单失败';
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
        updatedAt: data?.updatedAt,
        publishYear: data?.publishYear
      },
      tracks: (data?.tracks || []).map(mapTrack)
    };
    likedTrackIdSet.value = new Set((data?.likedTrackIds || []).map((id) => String(id)));
    libraryTrackIdSet.value = new Set((data?.libraryTrackIds || []).map((id) => String(id)));
    isFavorite.value = Boolean(data?.favorite ?? data?.favorited ?? data?.isFavorite);
    const trackIdsStr = extractTrackIdStrings(playlistData.value.tracks);
    if (isAlbumPage.value && trackIdsStr.length > 0) {
      isAddedToLibrary.value = trackIdsStr.every((id) => libraryTrackIdSet.value.has(id));
    } else if (!isAlbumPage.value) {
      isAddedToLibrary.value = isFavorite.value;
    } else {
      isAddedToLibrary.value = false;
    }
    isStarred.value = isAlbumPage.value && trackIdsStr.length > 0 && trackIdsStr.every((id) => likedTrackIdSet.value.has(id));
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
        loadAlbumRelations(newId);
        loadAlbumRelatedArtists(newId);
      }
    },
    { immediate: true }
);

// ----------------------------------------------------------------
// 交互逻辑

// +添加/√移除：专辑 = 资料库切换；歌单 = 收藏歌单切换
const handleAddPage = async () => {
  if (!playlistData.value?.tracks?.length) return;

  if (isAlbumPage.value) {
    const idsStr = extractTrackIdStrings(playlistData.value.tracks);
    if (!idsStr.length) {
      ElMessage.warning('没有可操作的歌曲');
      return;
    }
    if (isAddedToLibrary.value) {
      const ok = await resolveSuccess(await removeTracksFromLibrary(idsStr), '移除失败');
      if (ok === false) {
        ElMessage.warning('请先登录');
        return;
      }
      idsStr.forEach((id) => libraryTrackIdSet.value.delete(id));
      isAddedToLibrary.value = false;
      ElMessage.success('已从资料库移除');
    } else {
      const ok = await resolveSuccess(await addTracksToLibrary(idsStr), '添加失败');
      if (ok === false) {
        ElMessage.warning('请先登录');
        return;
      }
      idsStr.forEach((id) => libraryTrackIdSet.value.add(id));
      isAddedToLibrary.value = true;
      ElMessage.success('已加入资料库');
    }
  } else {
    if (isFavorite.value) {
      const res = await togglePlaylistFavorite(playlistData.value.playlist.id, false);
      resolveSuccess(res, '取消收藏失败');
      isFavorite.value = false;
      isAddedToLibrary.value = false;
      ElMessage.success('已取消收藏');
    } else {
      const res = await togglePlaylistFavorite(playlistData.value.playlist.id, true);
      const nextValue = resolveSuccess(res, '收藏失败');
      if (nextValue === false) {
        ElMessage.warning('请先登录');
        return;
      }
      isFavorite.value = Boolean(nextValue ?? true);
      isAddedToLibrary.value = true;
      ElMessage.success('已加入资料库');
    }
  }
};

const handleArtistClick = () => {
  const artistId = playlistData.value?.playlist?.artistId;
  if (isAlbumPage.value && artistId) {
    router.push({ name: 'artist-detail', params: { id: String(artistId) } });
  }
};

// 心形喜爱：全部歌曲加入/移出“喜爱歌曲”歌单
const handleStarPage = async () => {
  if (!playlistData.value?.tracks?.length) return;
  const idsStr = extractTrackIdStrings(playlistData.value.tracks);
  if (!idsStr.length) {
    ElMessage.warning('没有可操作的歌曲');
    return;
  }
  if (isStarred.value) {
    const ok = await resolveSuccess(await unfavoriteTracks(idsStr), '移除失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      return;
    }
    idsStr.forEach((id) => likedTrackIdSet.value.delete(id));
    isStarred.value = false;
    ElMessage.success('已从喜爱中移除');
  } else {
    const ok = await resolveSuccess(await favoriteTracks(idsStr), '添加失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      return;
    }
    idsStr.forEach((id) => likedTrackIdSet.value.add(id));
    isStarred.value = true;
    ElMessage.success('已添加到喜爱');
  }
  await playerStore.loadPlaylists();
};

// 下载整张：弹出音质选择
const handleDownloadPage = () => {
  if (!playlistData.value?.tracks?.length) return;
  pendingDownloadTrackIds.value = playlistData.value.tracks.map(t => t.contentId);
  qualityPickerOpen.value = true;
};

const onMenuAddToNext = () => {
  const t = menuState.value.track;
  if (!t) return;
  const track = {
    id: t.contentId ?? t.id,
    contentId: t.contentId ?? t.id,
    title: t.title,
    artistName: t.artistName,
    albumName: t.albumName,
    duration: t.duration,
    coverUrl: t.coverUrl,
    hasSource: t.hasSource,
    sources: t.sources
  };
  if (t.hasSource === false) {
    ElMessage.warning('该曲目暂无音源，无法加入待播');
    closeMenu();
    return;
  }
  playerStore.addToNext(track);
  ElMessage.success('已添加到下一曲播放');
  closeMenu();
};

const onMenuAddToLibrary = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const idsStr = extractTrackIdStrings([t]);
  if (!idsStr.length) {
    ElMessage.warning('没有可操作的歌曲');
    return;
  }
  const tidStr = idsStr[0];
  const inLib = libraryTrackIdSet.value.has(tidStr);
  if (inLib) {
    const ok = await resolveSuccess(await removeTracksFromLibrary(idsStr), '移除失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      closeMenu();
      return;
    }
    libraryTrackIdSet.value.delete(tidStr);
    if (isAlbumPage.value && playlistData.value?.tracks?.length) {
      const trackIdsStr = extractTrackIdStrings(playlistData.value.tracks);
      isAddedToLibrary.value = trackIdsStr.every((id) => libraryTrackIdSet.value.has(id));
    }
    ElMessage.success('已从资料库移除');
  } else {
    const ok = await resolveSuccess(await addTracksToLibrary(idsStr), '添加失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      closeMenu();
      return;
    }
    libraryTrackIdSet.value.add(tidStr);
    if (isAlbumPage.value && playlistData.value?.tracks?.length) {
      const trackIdsStr = extractTrackIdStrings(playlistData.value.tracks);
      isAddedToLibrary.value = trackIdsStr.every((id) => libraryTrackIdSet.value.has(id));
    }
    ElMessage.success('已加入资料库');
  }
  closeMenu();
};

const onMenuFavorite = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const idsStr = extractTrackIdStrings([t]);
  if (!idsStr.length) {
    ElMessage.warning('没有可操作的歌曲');
    return;
  }
  if (isLikedSongsPlaylist.value && playlistData.value?.playlist?.id && activeMenuTrackLiked.value) {
    await resolveSuccess(
        await removeTracksFromPlaylist(playlistData.value.playlist.id, idsStr),
        '移除失败'
    );
    const removingId = idsStr[0];
    likedTrackIdSet.value.delete(removingId);
    playlistData.value.tracks = (playlistData.value.tracks || []).filter(
        (item) => String(item?.contentId ?? item?.id) !== removingId
    );
    if (playlistData.value?.playlist) {
      playlistData.value.playlist.trackCount = Math.max(0, Number(playlistData.value.playlist.trackCount || 0) - 1);
    }
    ElMessage.success('已从喜爱中移除');
    closeMenu();
    return;
  }
  if (activeMenuTrackLiked.value) {
    const ok = await resolveSuccess(await unfavoriteTracks(idsStr), '移除失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      closeMenu();
      return;
    }
    idsStr.forEach((id) => likedTrackIdSet.value.delete(id));
    if (isAlbumPage.value && playlistData.value?.tracks?.length) {
      const trackIdsStr = extractTrackIdStrings(playlistData.value.tracks);
      isStarred.value = trackIdsStr.every((id) => likedTrackIdSet.value.has(id));
    }
    ElMessage.success('已从喜爱中移除');
  } else {
    const ok = await resolveSuccess(await favoriteTracks(idsStr), '添加失败');
    if (ok === false) {
      ElMessage.warning('请先登录');
      closeMenu();
      return;
    }
    idsStr.forEach((id) => likedTrackIdSet.value.add(id));
    ElMessage.success('已添加到喜爱');
  }
  if (isAlbumPage.value && playlistData.value?.tracks?.length) {
    const trackIdsStr = extractTrackIdStrings(playlistData.value.tracks);
    isStarred.value = trackIdsStr.every((id) => likedTrackIdSet.value.has(id));
  }
  await playerStore.loadPlaylists();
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
  myPlaylists.value = normalizePlaylistList(list);
};

const openPlaylistPicker = async (ids) => {
  pendingTrackIds.value = [...new Set((ids || []).map((id) => String(id)).filter(Boolean))];
  if (!pendingTrackIds.value.length) {
    ElMessage.warning('未选择歌曲');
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
    ElMessage.warning('请输入歌单名称');
    return;
  }
  try {
    const res = await createMyPlaylist({ title });
    const playlistId = resolveSuccess(res, '创建失败');
    if (!playlistId) {
      throw new Error('创建失败，请重试');
    }
    newPlaylistTitle.value = '';
    await ensureMyPlaylistsLoaded();
    await playerStore.loadPlaylists();
    ElMessage.success('歌单已创建');
  } catch (error) {
    ElMessage.error(error?.message || '创建失败');
  }
};

const handlePickPlaylist = async (playlistId) => {
  if (!playlistId) return;
  const ids = pendingTrackIds.value || [];
  if (!ids.length) {
    ElMessage.warning('未选择歌曲');
    return;
  }
  try {
    await resolveSuccess(await addTracksToPlaylist(playlistId, ids), '添加失败');
    ElMessage.success('已添加到歌单');
    playlistPickerOpen.value = false;
  } catch (error) {
    ElMessage.error(error?.message || '添加失败');
  }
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
// 登录检查：未登录则跳转到登录页面
const checkLoginAndPlay = () => {
  if (!userStore.isLoggedIn && !getToken()) {
    router.push('/login');
    return false;
  }
  return true;
};

// ----------------------------------------------------------------
const playAlbumFirst = () => {
  if (!playlistData.value?.tracks?.length) return;
  if (!checkLoginAndPlay()) return;
  playerStore.playQueue(playlistData.value.tracks, 0, {
    sourceType: 'album',
    sourceId: playlistData.value.playlist.id
  });
};

// 播放全部
const handlePlayAll = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;
  if (!checkLoginAndPlay()) return;

  // 设置顺序播放模式
  playerStore.setPlayMode('sequence');
  // 播放第一首，并设置整个列表为队列
  playerStore.play(tracks[0], tracks);
};


// 随机播放
const handleShufflePlay = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;
  if (!checkLoginAndPlay()) return;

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

// 单击歌曲行：同曲则切换播放/暂停，异曲则切到该曲并播放
const handlePlayTrack = ({ track }) => {
  const { tracks } = playlistData.value;
  if (!tracks || !tracks.length) return;
  if (!checkLoginAndPlay()) return;
  const tid = track?.id ?? track?.contentId;
  const current = playerStore.currentTrack;
  const currentId = current?.id ?? current?.contentId;
  const isSameTrack = tid != null && currentId != null && String(tid) === String(currentId);
  if (isSameTrack) {
    if (playerStore.isPlaying) {
      playerStore.pause();
    } else {
      playerStore.togglePlay();
    }
    return;
  }
  if (isAlbumPage.value) {
    const idx = tracks.findIndex((item) => String(item?.id ?? item?.contentId) === String(tid));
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
  if (!checkLoginAndPlay()) return;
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