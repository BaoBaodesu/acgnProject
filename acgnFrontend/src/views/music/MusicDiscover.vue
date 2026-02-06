<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- Header -->
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50 sticky top-0 bg-white/95 backdrop-blur z-10">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">发现</h1>
    </div>

    <div v-if="loading" class="flex justify-center items-center h-80">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="discoverData" class="space-y-4">

      <!-- 区块 1: 新专辑 (Album Cards) -->
      <section v-if="discoverData.newAlbums.length" class="flex flex-col py-6 border-b border-gray-100/50">
        <div class="flex items-end justify-between px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">新专辑</h2>
          <button @click="handleViewMore('新专辑')" class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors">
            查看全部 <ChevronRight class="w-4 h-4 ml-0.5" />
          </button>
        </div>

        <div class="flex overflow-x-auto overflow-y-hidden px-8 pb-4 space-x-5 snap-x snap-mandatory scrollbar-hide">
          <MusicCard
              v-for="album in discoverData.newAlbums"
              :key="album.id"
              v-bind="album"
              class="flex-shrink-0 w-44 snap-start"
              @click="handleAlbumCardClick(album)"
              @play="handleAlbumPlay(album)"
          />
        </div>
      </section>
      <!-- 区块 2: 排行榜 (使用 MusicSectionRow) -->
      <MusicSectionRow
          v-if="discoverData.topCharts.length"
          title="排行榜"
          subtitle="全球热榜实时更新"
          :items="discoverData.topCharts"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <!-- 区块 3: 热门歌单 (使用 MusicSectionRow) -->
      <MusicSectionRow
          v-if="discoverData.hotPlaylists.length"
          title="热门歌单"
          subtitle="编辑精选 mood playlist"
          :items="discoverData.hotPlaylists"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <!-- 区块 4: 推荐艺人 (Artist Cards) -->
      <!-- 手动实现横向滚动以适配 ArtistCard -->
      <section v-if="discoverData.recommendArtists.length" class="flex flex-col py-6">
        <div class="flex items-end justify-between px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">推荐艺人</h2>
          <button @click="handleViewMore('推荐艺人')" class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors">
            查看全部 <ChevronRight class="w-4 h-4 ml-0.5" />
          </button>
        </div>

        <div class="flex overflow-x-auto overflow-y-hidden px-8 pb-8 space-x-6 snap-x snap-mandatory">
          <ArtistCard
              v-for="artist in discoverData.recommendArtists"
              :key="artist.id"
              :artist="artist"
              class="flex-shrink-0 snap-start"
              @click="handleArtistClick"
          />
        </div>
      </section>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { ChevronRight, Play } from 'lucide-vue-next';
import { fetchMusicHome, fetchPlaylistDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

// 引入组件
import MusicSectionRow from '@/components/music/MusicSectionRow.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';
import { fetchMusicHome, fetchMusicLibrary, fetchAlbumDetail, fetchPlaylistDetail } from '@/api/musicApi';

const router = useRouter();
const playerStore = useMusicPlayerStore();

// 状态
const loading = ref(true);
const discoverData = ref(null);

// ----------------------------------------------------------------
const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl)
});

const mapPlaylistCard = (playlist, badge = '') => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist',
  badge,
  ratio: '4:5'
});

const getDiscoverData = async () => {
  loading.value = true;
  try {
    const [homeRes, libRes] = await Promise.all([
      fetchMusicHome().catch(() => ({})),
      fetchMusicLibrary().catch(() => ({})),
    ]);
    const homeData = homeRes?.data ?? homeRes ?? {};
    const libData = libRes?.data ?? libRes ?? {};

    const recommendPlaylists = homeData.recommendPlaylists || [];
    const albums = libData.albums || libData.recentAlbums || [];

    discoverData.value = {
      newAlbums: albums.map(mapAlbumCard),
      topCharts: recommendPlaylists.map((item) => mapPlaylistCard(item, 'Top')),
      hotPlaylists: recommendPlaylists.map((item) => mapPlaylistCard(item, 'Hot')),
      recommendArtists: [],
    };
  } catch (error) {
    discoverData.value = {
      newAlbums: [],
      topCharts: [],
      hotPlaylists: [],
      recommendArtists: [],
    };
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  getDiscoverData();
});

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' · '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album',
});

// ----------------------------------------------------------------
// 交互处理
// ----------------------------------------------------------------

// 通用：查看更多
const handleViewMore = (title) => {
  console.log(`View more: ${title} - TODO: Navigate to category page`);
};

// 点击专辑卡片 -> 进入详情
const handleAlbumCardClick = (album) => {
  router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
};

// 点击专辑播放图标 -> 播放第一首
const handleAlbumPlay = async (album) => {
  try {
    const response = await fetchAlbumDetail(album.id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

// 2/3. 歌单/排行榜点击跳转
const handlePlaylistClick = (item) => {
  router.push({ name: 'playlist-detail', params: { id: item.id } });
};

// 2/3. 歌单快速播放
const handlePlaylistPlay = async (item) => {
  try {
    const response = await fetchPlaylistDetail(item.id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

// 4. 艺人点击跳转
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

</script>

<style scoped>
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
