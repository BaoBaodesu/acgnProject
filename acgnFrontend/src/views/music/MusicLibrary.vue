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
          <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6">
            <MusicCard
                v-for="item in libraryData.recent"
                :key="item.id"
                v-bind="item"
                @click="handleAlbumClick(item)"
                @play="handlePlayAlbum(item)"
            />
          </div>
          <div v-if="libraryData.recent.length === 0" class="text-gray-400 py-10 text-center">
            暂无最近添加的内容
          </div>
        </div>

        <!-- Section: 艺人 -->
        <div v-else-if="activeSection === 'artists'" class="animate-fade-in">
          <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-y-8 gap-x-6 justify-items-center sm:justify-items-start">
            <ArtistCard
                v-for="artist in libraryData.artists"
                :key="artist.id"
                :artist="artist"
                @click="handleArtistClick"
            />
          </div>
        </div>

        <!-- Section: 专辑 -->
        <div v-else-if="activeSection === 'albums'" class="animate-fade-in">
          <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6">
            <MusicCard
                v-for="album in libraryData.albums"
                :key="album.id"
                v-bind="album"
                @click="handleAlbumClick(album)"
                @play="handlePlayAlbum(album)"
            />
          </div>
        </div>

        <!-- Section: 歌曲 -->
        <div v-else-if="activeSection === 'tracks'" class="animate-fade-in">
          <TrackList
              :tracks="libraryData.tracks"
              :show-header="true"
              :sortable="true"
              :current-track-id="playerStore.currentTrack?.id"
              @play-track="handlePlayTrack"
          />
        </div>

      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Plus } from 'lucide-vue-next';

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
const libraryData = ref(null);

// ----------------------------------------------------------------
// Mock Data
// ----------------------------------------------------------------

const getLibraryData = async () => {
  loading.value = true;
  // 模拟延迟
  await new Promise(resolve => setTimeout(resolve, 500));

  libraryData.value = {
    // 最近添加 (混合专辑和歌单)
    recent: [
      { id: 101, title: 'Unforgiven', description: 'LE SSERAFIM • 专辑', coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=300&h=300&fit=crop', type: 'album' },
      { id: 102, title: '我的二次元收藏', description: '歌单 • 32首', coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=300&h=300&fit=crop', type: 'playlist' },
      { id: 103, title: 'Suzume', description: 'RADWIMPS • 专辑', coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=300&h=300&fit=crop', type: 'album' },
      { id: 104, title: 'Midnights', description: 'Taylor Swift • 专辑', coverUrl: 'https://images.unsplash.com/photo-1496293455970-f8581aae0e3c?w=300&h=300&fit=crop', type: 'album' },
    ],
    // 艺人
    artists: [
      { id: 201, name: 'Aimer', description: '28张专辑', avatarUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=300&h=300&fit=crop' },
      { id: 202, name: 'YOASOBI', description: '12张专辑', avatarUrl: 'https://images.unsplash.com/photo-1619983081563-430f63602796?w=300&h=300&fit=crop' },
      { id: 203, name: 'Kenshi Yonezu', description: '15张专辑', avatarUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=300&h=300&fit=crop' },
      { id: 204, name: 'LiSA', description: '20张专辑', avatarUrl: 'https://images.unsplash.com/photo-1459749411177-287ce3276916?w=300&h=300&fit=crop' },
      { id: 205, name: 'EGOIST', description: '8张专辑', avatarUrl: null },
    ],
    // 专辑
    albums: [
      { id: 301, title: 'Walpurgis', description: 'Aimer • 2021', coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=300&h=300&fit=crop', type: 'album' },
      { id: 302, title: 'THE BOOK 3', description: 'YOASOBI • 2023', coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=300&h=300&fit=crop', type: 'album' },
      { id: 303, title: 'STRAY SHEEP', description: 'Kenshi Yonezu • 2020', coverUrl: 'https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=300&h=300&fit=crop', type: 'album' },
      { id: 304, title: 'Lander', description: 'LiSA • 2022', coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=300&h=300&fit=crop', type: 'album' },
      { id: 305, title: 'Random Access Memories', description: 'Daft Punk • 2013', coverUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=300&h=300&fit=crop', type: 'album' },
    ],
    // 歌曲 (全部歌曲)
    tracks: [
      { id: 401, title: 'Idol', artistName: 'YOASOBI', albumName: 'Idol', duration: 213, coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=100&h=100&fit=crop' },
      { id: 402, title: 'Kick Back', artistName: 'Kenshi Yonezu', albumName: 'Kick Back', duration: 193, coverUrl: 'https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=100&h=100&fit=crop' },
      { id: 403, title: 'Gurenge', artistName: 'LiSA', albumName: 'LEO-NiNE', duration: 238, coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=100&h=100&fit=crop' },
      { id: 404, title: 'Sparkle', artistName: 'RADWIMPS', albumName: 'Your Name.', duration: 408, coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=100&h=100&fit=crop' },
      { id: 405, title: 'Nandemonaiya', artistName: 'RADWIMPS', albumName: 'Your Name.', duration: 342, coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=100&h=100&fit=crop' },
      { id: 406, title: 'Deep down', artistName: 'Aimer', albumName: 'Deep down', duration: 245, coverUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=100&h=100&fit=crop' },
    ]
  };

  loading.value = false;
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
  // 在"所有歌曲"视图播放时，将整个 tracks 列表设为播放队列
  playerStore.play(track, libraryData.value.tracks);
};

// 2. 跳转艺人详情
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

// 3. 跳转/播放专辑 (来自 MusicCard)
const handleAlbumClick = (album) => {
  if (album.type === 'album') {
    router.push({ name: 'album-detail', params: { id: album.id } });
  } else if (album.type === 'playlist') {
    router.push({ name: 'playlist-detail', params: { id: album.id } });
  }
};

const handlePlayAlbum = (album) => {
  console.log('Play album directly:', album.title);
  // Mock Play: 实际应 fetch 专辑所有歌曲再 play
  // 这里暂时播放一首假歌来模拟
  playerStore.play({
    id: `mock-album-${album.id}`,
    title: `${album.title} - Track 1`,
    artistName: 'Various Artists',
    albumName: album.title,
    coverUrl: album.coverUrl,
    duration: 200
  });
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
