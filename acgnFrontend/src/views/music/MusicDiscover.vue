<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50 sticky top-0 bg-white/95 backdrop-blur z-10">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">发现</h1>
    </div>

    <div v-if="loading" class="flex justify-center items-center h-80">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else class="space-y-4">
      <section v-if="discoverData.newAlbums.length" class="flex flex-col py-6 border-b border-gray-100/50">
        <div class="flex items-end justify-between px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">新专辑</h2>
          <button
              @click="handleViewMore('新专辑')"
              class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors"
          >
            查看全部
            <ChevronRight class="w-4 h-4 ml-0.5" />
          </button>
        </div>
        <div class="px-8 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-6 gap-5">
          <MusicCard
              v-for="album in discoverData.newAlbums"
              :key="album.id"
              v-bind="album"
              @click="handleAlbumClick(album)"
              @play="handleAlbumPlay(album)"
          />
        </div>
      </section>

      <MusicSectionRow
          v-if="discoverData.topCharts.length"
          title="排行榜"
          subtitle="全球热榜实时更新"
          :items="discoverData.topCharts"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <MusicSectionRow
          v-if="discoverData.hotPlaylists.length"
          title="热门歌单"
          subtitle="编辑精选 mood playlist"
          :items="discoverData.hotPlaylists"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <MusicSectionRow
          v-if="discoverData.recommendArtists.length"
          title="推荐艺人"
          :items="discoverData.recommendArtists"
          @card-click="handleArtistClick"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ChevronRightIcon as ChevronRight } from '@heroicons/vue/24/outline';
import MusicCard from '@/components/music/MusicCard.vue';
import MusicSectionRow from '@/components/music/MusicSectionRow.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchMusicHome, fetchMusicLibrary, fetchAlbumDetail, fetchPlaylistDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const loading = ref(true);
const discoverData = ref({
  newAlbums: [],
  topCharts: [],
  hotPlaylists: [],
  recommendArtists: []
});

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
    coverUrl: toAbsoluteUrl(track.coverUrl),
    duration: track.durationSeconds ?? track.duration,
    hasSource: track.hasSource !== false,
  };
};

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: album.artistName || '',
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album',
  badge: album.releaseDate || '',
  ratio: '4:5'
});

const mapPlaylistCard = (playlist, badgeOverride) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist',
  badge: badgeOverride || playlist.tagText || '',
  ratio: '4:5'
});

const mapArtistCard = (artist) => ({
  id: artist.id,
  title: artist.name,
  description: artist.description || artist.region || '',
  coverUrl: toAbsoluteUrl(artist.avatarUrl || artist.coverUrl),
  type: 'artist',
  ratio: '1:1'
});

const getDiscoverData = async () => {
  loading.value = true;
  try {
    const [homeResponse, libraryResponse] = await Promise.all([
      fetchMusicHome().catch(() => ({})),
      fetchMusicLibrary().catch(() => ({}))
    ]);
    const homeData = homeResponse?.data ?? homeResponse ?? {};
    const libraryData = libraryResponse?.data ?? libraryResponse ?? {};
    const recommendPlaylists = homeData?.recommendPlaylists || [];

    discoverData.value = {
      newAlbums: (libraryData?.recentAlbums || libraryData?.albums || []).map(mapAlbumCard),
      topCharts: recommendPlaylists.map((item) => mapPlaylistCard(item, 'Top')),
      hotPlaylists: recommendPlaylists.map((item) => mapPlaylistCard(item, 'Hot')),
      recommendArtists: (libraryData?.artists || []).map(mapArtistCard)
    };
  } catch (error) {
    discoverData.value = {
      newAlbums: [],
      topCharts: [],
      hotPlaylists: [],
      recommendArtists: []
    };
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  getDiscoverData();
});

const handleViewMore = (section) => {
  // 暂不实现跳转
};

const handleAlbumClick = (item) => {
  router.push({ name: 'musicAlbumDetail', params: { id: item.id } });
};

const handleAlbumPlay = async (item) => {
  try {
    const response = await fetchAlbumDetail(item.id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

const handlePlaylistClick = (item) => {
  router.push({ name: 'playlist-detail', params: { id: item.id } });
};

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

const handleArtistClick = (item) => {
  router.push({ name: 'artist-detail', params: { id: item.id } });
};
</script>
