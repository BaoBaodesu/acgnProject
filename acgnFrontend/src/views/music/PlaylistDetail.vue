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
                    aria-label="鎾斁涓撹緫"
                >
                  <Play class="h-6 w-6 text-white fill-current ml-0.5" />
                </button>

                <div class="text-sm text-gray-400">
                  {{ playlistData.tracks.length }} 棣?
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
                    title="鍠滅埍"
                >
                  <StarIcon class="w-5 h-5" :class="isStarred ? 'text-red-600' : 'text-gray-600'" />
                </button>

                <button
                    @click="handleDownloadPage"
                    class="p-2 rounded-full bg-white border border-gray-200 hover:bg-gray-50"
                    title="涓嬭浇"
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
        <!-- 1. 姝屽崟澶撮儴鍖哄煙 -->
        <div class="relative w-full overflow-hidden bg-gray-50 border-b border-gray-100">

        <!-- 鑳屾櫙楂樻柉妯＄硦灞?-->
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

          <!-- 灏侀潰鍥?-->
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

          <!-- 鏂囨湰淇℃伅 -->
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

            <!-- Meta 淇℃伅 -->
            <div class="flex flex-wrap items-center gap-4 text-sm font-medium text-gray-500">
              <span class="flex items-center">
                <Music2 class="w-4 h-4 mr-1.5" />
                {{ playlistData.playlist.trackCount }} 棣栨瓕
              </span>
              <span class="w-1 h-1 bg-gray-300 rounded-full"></span>
              <span class="flex items-center">
                <Clock class="w-4 h-4 mr-1.5" />
                {{ playlistData.playlist.totalDurationText }}
              </span>
              <span v-if="playlistData.playlist.updatedAt" class="w-1 h-1 bg-gray-300 rounded-full hidden sm:block"></span>
              <span v-if="playlistData.playlist.updatedAt" class="hidden sm:inline">鏇存柊浜?{{ playlistData.playlist.updatedAt }}</span>
            </div>

            <!-- 鏍囩 Chips -->
            <div v-if="playlistData.playlist.tags" class="flex flex-wrap gap-2">
              <span
                  v-for="tag in playlistData.playlist.tags"
                  :key="tag"
                  class="px-2.5 py-0.5 rounded-full bg-black/5 backdrop-blur-sm border border-black/5 text-xs font-semibold text-gray-600"
              >
                {{ tag }}
              </span>
            </div>

            <!-- 鎿嶄綔鎸夐挳 -->
            <div class="flex items-center gap-3 pt-2">
              <!-- 鍠滅埍姝屾洸锛氫笁涓偣鏀炬渶宸?-->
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
                鎾斁鍏ㄩ儴
              </button>

              <button
                  @click="handleShufflePlay"
                  class="flex items-center px-6 py-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 text-gray-900 rounded-full font-bold shadow-sm hover:shadow-md transition-all active:scale-95"
              >
                <Shuffle class="w-5 h-5 mr-2" />
                闅忔満鎾斁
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
                  title="鍠滅埍"
              >
                <StarIcon
                    class="w-6 h-6 transition-colors"
                    :class="isStarred ? 'text-red-600' : 'text-gray-500 group-hover:text-red-600'"
                />
              </button>

              <button
                  @click="handleDownloadPage"
                  class="p-3 bg-white/80 hover:bg-white backdrop-blur-md border border-gray-200 rounded-full shadow-sm hover:shadow-md transition-all active:scale-95 group"
                  title="涓嬭浇"
              >
                <ArrowDownTrayIcon class="w-6 h-6 text-gray-500 group-hover:text-gray-800" />
              </button>

            </div>

          </div>
        </div>
        </div>

        <!-- 2. 姝屾洸鍒楄〃鍖哄煙 -->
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
      <div class="mt-2 text-sm">璇疯繑鍥炰笂涓€椤垫垨绋嶅悗鍐嶈瘯</div>
    </div>

    <teleport to="body">
      <div v-if="menuState.open" class="fixed inset-0 z-50" @click="closeMenu">
        <div
            class="absolute w-56 bg-white rounded-xl shadow-xl border border-gray-200 py-2"
            :style="{ left: menuState.x + 'px', top: menuState.y + 'px' }"
            @click.stop
        >
          <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToLibrary">
            鍔犲叆璧勬枡搴?
          </button>
          <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuFavorite">
            {{ favoriteMenuLabel }}
          </button>
          <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuDownload">
            涓嬭浇
          </button>
          <div class="my-1 h-px bg-gray-200"></div>
          <button class="w-full px-4 py-2 text-left text-sm hover:bg-gray-100" @click="onMenuAddToPlaylist">
            娣诲姞鍒版瓕鍗?
          </button>
        </div>
      </div>
    </teleport>

    <teleport to="body">
      <div v-if="playlistPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="playlistPickerOpen=false">
        <div class="w-[520px] max-w-[92vw] bg-white rounded-2xl p-5" @click.stop>
          <div class="text-lg font-bold">Add to Playlist</div>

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
              浣犺繕娌℃湁姝屽崟锛屽彲浠ュ厛鍒涘缓涓€涓?
            </div>
          </div>

          <div class="mt-4 flex items-center gap-2">
            <input
                v-model="newPlaylistTitle"
                class="flex-1 border border-gray-300 rounded-xl px-3 py-2 text-sm"
                placeholder="鏂板缓姝屽崟鍚嶇О"
            />
            <button class="px-4 py-2 rounded-xl bg-gray-900 text-white text-sm" @click="handleCreatePlaylist">
              鍒涘缓
            </button>
          </div>
        </div>
      </div>
    </teleport>

    <teleport to="body">
      <div v-if="qualityPickerOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center" @click="qualityPickerOpen=false">
        <div class="w-[420px] max-w-[92vw] bg-white rounded-2xl p-5" @click.stop>
          <div class="text-lg font-bold">閫夋嫨闊宠川</div>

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
              鍙栨秷
            </button>

            <button
                class="px-4 py-2 rounded-xl bg-gray-900 text-white cursor-pointer"
                @click="doDownload"
            >
              涓嬭浇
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
  removeTracksFromPlaylist,
  addTracksToLibrary,
  favoriteTracks,
  togglePlaylistFavorite
} from '@/api/musicApi';

import { toAbsoluteUrl } from '@/api/animeApi.js';

// 寮曞叆瀛愮粍浠?
import TrackList from '@/components/music/TrackList.vue';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

// 鐘舵€?
const loading = ref(true);
const playlistData = ref(null); // { playlist, tracks }
const isFavorite = ref(false);
const isAddedToLibrary = ref(false);
const errorMessage = ref('');
const isStarred = ref(false); // 涓撹緫/姝屽崟鐨勨€滄槦鏍囧枩鐖扁€濈姸鎬侊紙鍓嶇鍗虫椂鍙嶉锛?

// 琛屽唴涓変釜鐐硅彍鍗曪紙鍙抽敭鑿滃崟锛?
const menuState = ref({
  open: false,
  x: 0,
  y: 0,
  track: null
});

// 鈥滄坊鍔犲埌姝屽崟鈥濆脊绐?
const playlistPickerOpen = ref(false);
const myPlaylists = ref([]);
const newPlaylistTitle = ref('');
const pendingTrackIds = ref([]);
const likedTrackIdSet = ref(new Set());

// 鈥滀笅杞介煶璐ㄢ€濆脊绐?
const qualityPickerOpen = ref(false);
const selectedQuality = ref(1); // 榛樿楂樺搧璐?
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
    return `${hours} 灏忔椂 ${minutes} 鍒嗛挓`;
  }
  return `${minutes} 鍒嗛挓`;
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
const pageTypeLabel = computed(() => (isAlbumPage.value ? '涓撹緫' : '姝屽崟'));
const emptyStateLabel = computed(() => (isAlbumPage.value ? '鏆傛棤涓撹緫鍐呭' : '鏆傛棤姝屽崟鍐呭'));
const isLikedSongsPlaylist = computed(
  () => !isAlbumPage.value && playlistData.value?.playlist?.title === '鍠滅埍姝屾洸'
);
const addButtonText = computed(() => {
  if (isAlbumPage.value) {
    return isAddedToLibrary.value ? 'Added' : '+ Add';
  }
  return isFavorite.value ? 'Added' : '+ Add';
});

const activeMenuTrackId = computed(() => Number(menuState.value.track?.contentId ?? menuState.value.track?.id));
const activeMenuTrackLiked = computed(() => likedTrackIdSet.value.has(activeMenuTrackId.value));
const favoriteMenuLabel = computed(() => {
  if (isLikedSongsPlaylist.value) {
    return activeMenuTrackLiked.value ? 'Remove Favorite' : 'Favorite';
  }
  return activeMenuTrackLiked.value ? 'Favorited' : 'Favorite';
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

const getPlaylistDetail = async (id) => {
  loading.value = true;
  errorMessage.value = '';
  const emptyLabel = isAlbumPage.value ? 'Album not found' : 'Playlist not found';
  const failLabel = isAlbumPage.value ? 'Failed to load album' : 'Failed to load playlist';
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
    likedTrackIdSet.value = new Set(
      (playlistData.value.tracks || [])
        .map(item => Number(item?.contentId ?? item?.id))
        .filter(Number.isFinite)
    );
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

// 鐩戝惉璺敱鍙傛暟鍙樺寲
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
// 浜や簰閫昏緫

// +娣诲姞锛氫笓杈?= 鎵归噺鍔犲叆璧勬枡搴擄紱姝屽崟 = 鏀惰棌姝屽崟锛堝姞鍏ヨ祫鏂欏簱锛?
const handleAddPage = async () => {
  if (!playlistData.value?.tracks?.length) return;

  if (isAlbumPage.value) {
    const ids = extractTrackIds(playlistData.value.tracks);
    if (!ids.length) {
      ElMessage.warning('No tracks to add');
      return;
    }
    await resolveSuccess(await addTracksToLibrary(ids), '娣诲姞鍒拌祫鏂欏簱澶辫触');
    isAddedToLibrary.value = true;
    ElMessage.success('Added to library');
    await openPlaylistPicker(ids);
  } else {
    // 姝屽崟鍔犲叆璧勬枡搴擄紙浣犲悗绔槸 favorite_item 閫昏緫锛?
    const res = await togglePlaylistFavorite(playlistData.value.playlist.id, true);
    const nextValue = resolveSuccess(res, '鏀惰棌姝屽崟澶辫触');
    isFavorite.value = Boolean(nextValue ?? true);
    isAddedToLibrary.value = true;
    ElMessage.success('Added to library');
  }
};

const handleArtistClick = () => {
  const artistId = playlistData.value?.playlist?.artistId;
  if (isAlbumPage.value && artistId) {
    router.push({ name: 'artist-detail', params: { id: String(artistId) } });
  }
};

// 鏄熸爣鍠滅埍锛氬湪鈥滄坊鍔犫€濆熀纭€涓婏紝鎶婂叏閮ㄦ瓕鏇叉寜椤哄簭鍔犲叆鈥滃枩鐖辨瓕鏇测€濇瓕鍗?
const handleStarPage = async () => {
  if (!playlistData.value?.tracks?.length) return;
  const ids = extractTrackIds(playlistData.value.tracks);
  if (!ids.length) {
    ElMessage.warning('No tracks to favorite');
    return;
  }

  await resolveSuccess(await favoriteTracks(ids), '鍔犲叆鍠滅埍姝屾洸澶辫触');
  ids.forEach((id) => likedTrackIdSet.value.add(Number(id)));

  isStarred.value = true;
  ElMessage.success('Added to favorites');
  await playerStore.loadPlaylists();
};

// 涓嬭浇鏁村紶锛氬脊鍑洪煶璐ㄩ€夋嫨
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
    ElMessage.warning('No tracks to add');
    return;
  }
  await resolveSuccess(await addTracksToLibrary(ids), 'Add to library failed');
  ElMessage.success('Added to library');
  closeMenu();
};

const onMenuFavorite = async () => {
  const t = menuState.value.track;
  if (!t) return;
  const ids = normalizeIds([t.contentId ?? t.id]);
  if (!ids.length) {
    ElMessage.warning('No tracks to favorite');
    return;
  }
  if (isLikedSongsPlaylist.value && playlistData.value?.playlist?.id && activeMenuTrackLiked.value) {
    await resolveSuccess(
      await removeTracksFromPlaylist(playlistData.value.playlist.id, ids),
      '移除喜爱歌曲失败'
    );
    const removingId = Number(ids[0]);
    likedTrackIdSet.value.delete(removingId);
    playlistData.value.tracks = (playlistData.value.tracks || []).filter(
      item => Number(item?.contentId ?? item?.id) !== removingId
    );
    if (playlistData.value?.playlist) {
      playlistData.value.playlist.trackCount = Math.max(0, Number(playlistData.value.playlist.trackCount || 0) - 1);
    }
    ElMessage.success('Removed from favorites');
    closeMenu();
    return;
  }
  await resolveSuccess(await favoriteTracks(ids), '鍔犲叆鍠滅埍姝屾洸澶辫触');
  ids.forEach((id) => likedTrackIdSet.value.add(Number(id)));
  ElMessage.success('Added to favorites');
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
  const list = resolveSuccess(res, '鑾峰彇姝屽崟澶辫触') || [];
  myPlaylists.value = normalizePlaylistList(list);
};

const openPlaylistPicker = async (ids) => {
  pendingTrackIds.value = normalizeIds(ids);
  if (!pendingTrackIds.value.length) {
    ElMessage.warning('No tracks to add');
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
    ElMessage.warning('Playlist name is required');
    return;
  }
  try {
    const res = await createMyPlaylist({ title });
    const playlistId = resolveSuccess(res, '鍒涘缓姝屽崟澶辫触');
    if (!playlistId) {
      throw new Error('鍒涘缓姝屽崟澶辫触锛岃鍏堢櫥褰曞悗鍐嶈瘯');
    }
    newPlaylistTitle.value = '';
    await ensureMyPlaylistsLoaded();
    await playerStore.loadPlaylists();
    ElMessage.success('Playlist created');
  } catch (error) {
    ElMessage.error(error?.message || 'Create playlist failed');
  }
};

const handlePickPlaylist = async (playlistId) => {
  if (!playlistId) return;
  const ids = normalizeIds(pendingTrackIds.value);
  if (!ids.length) {
    ElMessage.warning('No track selected');
    return;
  }
  try {
    await resolveSuccess(await addTracksToPlaylist(playlistId, ids), 'Add to playlist failed');
    ElMessage.success('Added to playlist');
    playlistPickerOpen.value = false;
  } catch (error) {
    ElMessage.error(error?.message || 'Add to playlist failed');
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
const playAlbumFirst = () => {
  if (!playlistData.value?.tracks?.length) return;
  playerStore.playQueue(playlistData.value.tracks, 0, {
    sourceType: 'album',
    sourceId: playlistData.value.playlist.id
  });
};

// 鎾斁鍏ㄩ儴
const handlePlayAll = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;

  // 璁剧疆椤哄簭鎾斁妯″紡
  playerStore.setPlayMode('sequence');
  // 鎾斁绗竴棣栵紝骞惰缃暣涓垪琛ㄤ负闃熷垪
  playerStore.play(tracks[0], tracks);
};


// 闅忔満鎾斁
const handleShufflePlay = () => {
  const { tracks } = playlistData.value;
  if (!tracks || tracks.length === 0) return;

  // 璁剧疆闅忔満妯″紡
  playerStore.setPlayMode('shuffle');

  // 鎵撲贡鏁扮粍锛團isher-Yates shuffle锛?
  const shuffledTracks = [...tracks];
  for (let i = shuffledTracks.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffledTracks[i], shuffledTracks[j]] = [shuffledTracks[j], shuffledTracks[i]];
  }

  // 鎾斁鎵撲贡鍚庡垪琛ㄧ殑绗竴棣?
  playerStore.play(shuffledTracks[0], shuffledTracks);
};

// 鍗曞嚮姝屾洸琛岋紙涓嶆挱鏀撅紝浠呯敤浜庢樉绀猴級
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

// 鏆傚仠褰撳墠鎾斁
const handlePauseTrack = () => {
  playerStore.pause();
};

// 鍙屽嚮姝屾洸琛岋紙鎾斁璇ユ瓕鏇诧級
const handleDblClickTrack = ({ track }) => {
  const { tracks } = playlistData.value;
  // 鎾斁鍙屽嚮鐨勬瓕鏇诧紝骞跺皢褰撳墠涓撹緫/姝屽崟璁剧疆涓洪槦鍒?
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

// 鏀惰棌
const toggleFavorite = async () => {
  if (isAlbumPage.value || !playlistData.value?.playlist?.id) return;
  const nextValue = !isFavorite.value;
  const res = await togglePlaylistFavorite(playlistData.value.playlist.id, nextValue);
  const result = resolveSuccess(res, 'Update favorite status failed');
  isFavorite.value = typeof result === 'boolean' ? result : nextValue;
  ElMessage.success(isFavorite.value ? 'Playlist favorited' : 'Playlist unfavorited');
};

// 鏇村鎿嶄綔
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
    const payload = resolveSuccess(res, '鑾峰彇鏀惰棌鍒楄〃澶辫触');
    const list = payload?.items || payload?.records || payload?.list || payload || [];
    const normalized = Array.isArray(list) ? list : [];
    const currentId = Number(playlistData.value.playlist.id);
    isFavorite.value = normalized.some(item => Number(item?.id) === currentId);
  } catch (error) {
    // ignore
  }
};

</script>
