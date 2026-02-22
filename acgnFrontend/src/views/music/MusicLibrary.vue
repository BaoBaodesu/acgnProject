<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- 1. Header & Tabs -->
    <div class="px-8 pt-8 pb-4 sticky top-0 bg-white/95 backdrop-blur z-20 border-b border-gray-100/50">
      <div class="flex flex-col space-y-4">
        <div class="flex items-center justify-between">
          <h1 class="text-3xl font-bold text-gray-900 tracking-tight">资料库</h1>

          <!-- 可选：添加按钮 (仅作展示) -->
          <button class="p-2 text-red-500 hover:bg-red-50 rounded-full transition-colors">
            <Plus class="w-6 h-6" />
          </button>
        </div>

        <!-- 资料库子导航 Tabs -->
        <LibraryTabs v-model="activeSection" :tabs="displayTabs" />
      </div>
    </div>

    <!-- 2. 内容区域 -->
    <div class="px-8 py-6">

      <!-- Loading State -->
      <div v-if="loading" class="flex items-center justify-center h-64">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
      </div>

      <!-- Content Views -->
      <div v-else-if="libraryData">

        <!-- Section: 最近添加 -->
        <div v-if="activeSection === 'recent'" class="animate-fade-in">
          <div
              v-if="libraryData.recent.length"
              class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6"
          >
            <MusicCard
                v-for="item in libraryData.recent"
                :key="`${item.type}-${item.id}`"
                v-bind="item"
                @click="handleItemClick(item)"
                @play="handlePlayItem(item)"
            />
          </div>
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

        <!-- Section: 艺人 -->
        <div v-else-if="activeSection === 'artists'" class="animate-fade-in">
          <div
              v-if="libraryData.artists.length"
              class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-y-8 gap-x-6 justify-items-center sm:justify-items-start"
          >
            <ArtistCard
                v-for="artist in libraryData.artists"
                :key="artist.id"
                :artist="artist"
                @click="handleArtistClick"
            />
          </div>
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

        <!-- Section: 专辑 -->
        <div v-else-if="activeSection === 'albums'" class="animate-fade-in">
          <div
              v-if="libraryData.albums.length"
              class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6"
          >
            <MusicCard
                v-for="album in libraryData.albums"
                :key="album.id"
                v-bind="album"
                @click="handleAlbumClick(album)"
                @play="handlePlayAlbum(album)"
            />
          </div>
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

        <!-- Section: 歌曲 -->
        <div v-else-if="activeSection === 'songs'" class="animate-fade-in">
          <div v-if="libraryData.tracks && libraryData.tracks.length" class="space-y-1">
            <div
                v-for="track in libraryData.tracks"
                :key="track.contentId || track.id"
                class="flex items-center gap-3 p-2 rounded-lg hover:bg-gray-50 cursor-pointer"
                @dblclick="handlePlayTrack(track)"
            >
              <img v-if="track.coverUrl" :src="toAbsoluteUrl(track.coverUrl)" class="w-10 h-10 rounded object-cover" />
              <div v-else class="w-10 h-10 rounded bg-gray-100 flex items-center justify-center">
                <Music class="w-5 h-5 text-gray-300" />
              </div>
              <div class="flex-1 min-w-0">
                <p class="text-sm font-medium text-gray-900 truncate">{{ track.title }}</p>
                <p class="text-xs text-gray-500 truncate">{{ track.primaryArtistName || track.artistName }}</p>
              </div>
              <span class="text-xs text-gray-400">{{ formatDuration(track.durationSeconds || track.duration) }}</span>
            </div>
          </div>
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

        <!-- Section: 播放列表 -->
        <div v-else-if="activeSection === 'playlists' && isLoggedIn" class="animate-fade-in">
          <div
              v-if="myPlaylists.length"
              class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6"
          >
            <MusicCard
                v-for="playlist in myPlaylists"
                :key="playlist.id"
                v-bind="playlist"
                @click="handleAlbumClick(playlist)"
                @play="handlePlayAlbum(playlist)"
            />
          </div>
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

      </div>

    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Music, Plus } from 'lucide-vue-next';
import { fetchAlbumDetail, fetchMusicLibrary, fetchMyPlaylists, fetchPlaylistDetail } from '@/api/musicApi';
import { isTokenValid } from '@/js/auth';

// 引入子组件
import LibraryTabs from '@/components/music/LibraryTabs.vue';
import MusicCard from '@/components/music/MusicCard.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const router = useRouter();
const route = useRoute();
const playerStore = useMusicPlayerStore();
const isLoggedIn = ref(isTokenValid());

// 状态管理
const baseSections = ['recent', 'artists', 'albums', 'songs', 'playlists'];
const activeSection = ref(isLoggedIn.value ? 'recent' : 'artists'); // 'recent' | 'artists' | 'albums' | 'tracks'
const loading = ref(true);
const libraryData = ref({
  recent: [],
  artists: [],
  albums: [],
  tracks: []
});
const myPlaylists = ref([]);
const displayTabs = computed(() => (
    isLoggedIn.value
      ? [
        { key: 'recent', label: '最近添加' },
        { key: 'artists', label: '艺人' },
        { key: 'albums', label: '专辑' },
        { key: 'songs', label: '歌曲' },
        { key: 'playlists', label: '播放列表' },
      ]
      : [
        { key: 'artists', label: '艺人' },
        { key: 'albums', label: '专辑' },
      ]
));

const validSections = computed(() => (
    isLoggedIn.value ? baseSections : baseSections.filter((section) => !['recent', 'playlists'].includes(section))
));

const syncLoginState = () => {
  isLoggedIn.value = isTokenValid();
};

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
    duration: track.durationSeconds ?? track.duration,
    coverUrl: track.coverUrl,
    hasSource: track.hasSource !== false,
  };
};

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' • '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album'
});

const mapPlaylistCard = (playlist) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist'
});

const mapTrackToCard = (track) => ({
  id: track.contentId ?? track.id,
  title: track.title,
  description: track.primaryArtistName ?? track.artistName ?? '',
  coverUrl: track.coverUrl ? toAbsoluteUrl(track.coverUrl) : '',
  type: 'track',
  track
});


const resolvePayload = (resp) => resp?.data?.data ?? resp?.data ?? resp;

const getLibraryData = async () => {
  loading.value = true;
  try {
    const response = await fetchMusicLibrary();
    const data = resolvePayload(response);
    const recentPlaylists = (data?.recentPlaylists || []).map(mapPlaylistCard);
    const recentAlbums = (data?.recentAlbums || []).map(mapAlbumCard);
    libraryData.value = {
      recent: [...recentPlaylists, ...recentAlbums],
      artists: (data?.artists || []).map((artist) => ({
        id: artist.id,
        name: artist.name,
        description: artist.description,
        avatarUrl: toAbsoluteUrl(artist.avatarUrl),
      })),
      albums: (data?.albums || []).map(mapAlbumCard),
      tracks: data?.tracks || data?.recentTracks || []
    };
  } catch (error) {
    libraryData.value = {
      recent: [],
      artists: [],
      albums: [],
      tracks: []
    };
  } finally {
    loading.value = false;
  }
};

const loadMyPlaylists = async () => {
  try {
    const response = await fetchMyPlaylists();
    const data = resolvePayload(response);
    myPlaylists.value = Array.isArray(data) ? data.map(mapPlaylistCard) : [];
  } catch (error) {
    myPlaylists.value = [];
  }
};

onMounted(() => {
  syncLoginState();
  window.addEventListener('storage', syncLoginState);
  getLibraryData();
  if (isLoggedIn.value) {
    loadMyPlaylists();
  }
});

onBeforeUnmount(() => {
  window.removeEventListener('storage', syncLoginState);
});

watch(
    () => route.query.section,
    (section) => {
      const available = validSections.value;
      if (section && available.includes(section)) {
        activeSection.value = section;
      } else if (!section) {
        activeSection.value = isLoggedIn.value ? 'recent' : 'artists';
      } else if (!available.includes(section)) {
        activeSection.value = available[0] || 'artists';
      }
    },
    { immediate: true }
);

watch(
    () => activeSection.value,
    (section) => {
      const nextQuery = { ...route.query };
      if (section && validSections.value.includes(section)) {
        nextQuery.section = section;
      } else {
        delete nextQuery.section;
      }
      router.replace({ name: 'music-library', query: nextQuery });
      if (section === 'playlists' && isLoggedIn.value) {
        loadMyPlaylists();
      }
    }
);

watch(
    () => isLoggedIn.value,
    (loggedIn) => {
      if (!loggedIn && ['recent', 'playlists'].includes(activeSection.value)) {
        activeSection.value = 'artists';
      }
      if (loggedIn && !validSections.value.includes(activeSection.value)) {
        activeSection.value = 'recent';
      }
    }
);

watch(
    () => route.name,
    (name) => {
      if (name === 'music-library') {
        getLibraryData();
      }
    }
);


// ----------------------------------------------------------------
// 交互处理
// ----------------------------------------------------------------

// 2. 跳转艺人详情
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

// 歌曲列表点击：同曲切换播放/暂停，异曲则播放该曲
const handlePlayTrack = (track) => {
  const mapped = mapTrack(track);
  const list = libraryData.value.tracks || [];
  const tid = mapped?.id ?? mapped?.contentId;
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
  playerStore.play(mapped, list.length ? list.map(mapTrack) : [mapped]);
};

const formatDuration = (seconds) => {
  if (!seconds) return '--:--';
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${m}:${String(s).padStart(2, '0')}`;
};

// 3. 跳转/播放专辑 (来自 MusicCard)
const handleAlbumClick = (album) => {
  if (album.type === 'album') {
    router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
  } else if (album.type === 'playlist') {
    router.push({ name: 'playlist-detail', params: { id: album.id } });
  }
};

// 最近添加区块：支持 track / album / playlist
const handleItemClick = (item) => {
  if (item.type === 'track' && item.track) {
    const list = libraryData.value.tracks?.length ? libraryData.value.tracks.map(mapTrack) : [mapTrack(item.track)];
    playerStore.play(mapTrack(item.track), list);
    return;
  }
  handleAlbumClick(item);
};

const handlePlayItem = async (item) => {
  if (item.type === 'track' && item.track) {
    const list = libraryData.value.tracks?.length ? libraryData.value.tracks.map(mapTrack) : [mapTrack(item.track)];
    playerStore.play(mapTrack(item.track), list);
    return;
  }
  await handlePlayAlbum(item);
};

const handlePlayAlbum = async (album) => {
  if (!album) return;
  try {
    const response = album.type === 'album'
        ? await fetchAlbumDetail(album.id)
        : await fetchPlaylistDetail(album.id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.setPlayMode('sequence');
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

</script>

<style scoped>
.animate-fade-in {
  animation: fadeIn 0.3s ease-out forwards;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
