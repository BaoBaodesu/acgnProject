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
        <LibraryTabs v-model="activeSection" />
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
                @click="handleAlbumClick(item)"
                @play="handlePlayAlbum(item)"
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
        <div v-else-if="activeSection === 'tracks'" class="animate-fade-in">
          <TrackList
              v-if="libraryData.tracks.length"
              :tracks="libraryData.tracks"
              :show-header="true"
              :sortable="true"
              :current-track-id="playerStore.currentTrack?.id"
              @play-track="handlePlayTrack"
          />
          <div v-else class="text-gray-400 py-10 text-center">
            内容为空
          </div>
        </div>

      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Plus } from 'lucide-vue-next';
import { fetchAlbumDetail, fetchMusicLibrary, fetchPlaylistDetail } from '@/api/musicApi';

// 引入子组件
import LibraryTabs from '@/components/music/LibraryTabs.vue';
import MusicCard from '@/components/music/MusicCard.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';
import TrackList from '@/components/music/TrackList.vue';

const router = useRouter();
const route = useRoute();
const playerStore = useMusicPlayerStore();

// 状态管理
const validSections = ['recent', 'artists', 'albums', 'tracks'];
const activeSection = ref('recent'); // 'recent' | 'artists' | 'albums' | 'tracks'
const loading = ref(true);
const libraryData = ref({
  recent: [],
  artists: [],
  albums: [],
  tracks: []
});

const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: track.coverUrl
});

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' • '),
  coverUrl: album.coverUrl,
  type: 'album'
});

const mapPlaylistCard = (playlist) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: playlist.coverUrl,
  type: 'playlist'
});

const getLibraryData = async () => {
  loading.value = true;
  try {
    const response = await fetchMusicLibrary();
    const data = response?.data ?? response;
    const recentPlaylists = (data?.recentPlaylists || []).map(mapPlaylistCard);
    const recentAlbums = (data?.recentAlbums || []).map(mapAlbumCard);
    libraryData.value = {
      recent: [...recentPlaylists, ...recentAlbums],
      artists: (data?.artists || []).map((artist) => ({
        id: artist.id,
        name: artist.name,
        description: artist.description,
        avatarUrl: artist.avatarUrl
      })),
      albums: (data?.albums || []).map(mapAlbumCard),
      tracks: (data?.tracks || []).map(mapTrack)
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

onMounted(() => {
  getLibraryData();
});

watch(
    () => route.query.section,
    (section) => {
      if (section && validSections.includes(section)) {
        activeSection.value = section;
      }
    },
    { immediate: true }
);

watch(
    () => activeSection.value,
    (section) => {
      const nextQuery = { ...route.query };
      if (section && validSections.includes(section)) {
        nextQuery.section = section;
      } else {
        delete nextQuery.section;
      }
      router.replace({ name: 'music-library', query: nextQuery });
    }
);

// ----------------------------------------------------------------
// 交互处理
// ----------------------------------------------------------------

// 1. 播放歌曲 (来自 TrackList)
const handlePlayTrack = ({ track }) => {
  playerStore.play(track, libraryData.value.tracks);
};

// 2. 跳转艺人详情
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

// 3. 跳转/播放专辑 (来自 MusicCard)
const handleAlbumClick = (album) => {
  // 点击卡片主体，进入详情页
  if (album.type === 'album') {
    router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
  } else if (album.type === 'playlist') {
    router.push({ name: 'playlist-detail', params: { id: album.id } });
  }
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
      // 设置顺序播放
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
