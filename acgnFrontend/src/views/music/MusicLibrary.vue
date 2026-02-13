<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 sticky top-0 bg-white/95 backdrop-blur z-20 border-b border-gray-100/50">
      <div class="flex flex-col space-y-4">
        <div class="flex items-center justify-between">
          <h1 class="text-3xl font-bold text-gray-900 tracking-tight">资料库</h1>
          <button class="p-2 text-red-500 hover:bg-red-50 rounded-full transition-colors">
            <Plus class="w-6 h-6" />
          </button>
        </div>
        <LibraryTabs v-model="activeSection" :tabs="displayTabs" />
      </div>
    </div>

    <div class="px-8 py-6">
      <div v-if="loading" class="flex items-center justify-center h-64">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
      </div>

      <template v-else>
        <div v-if="activeSection === 'artists'">
          <div v-if="libraryData.artists.length" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-y-8 gap-x-6">
            <ArtistCard v-for="artist in libraryData.artists" :key="artist.id" :artist="artist" @click="handleArtistClick" />
          </div>
          <div v-else class="text-gray-400 py-10 text-center">暂无内容，去专辑页添加到资料库</div>
        </div>

        <div v-else class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6">
          <MusicCard
            v-for="item in currentList"
            :key="`${item.type}-${item.id}`"
            v-bind="item"
            @click="handleAlbumClick(item)"
            @play="handlePlayAlbum(item)"
          />
          <div v-if="!currentList.length" class="col-span-full text-gray-400 py-10 text-center">暂无内容，去专辑页添加到资料库</div>
        </div>

        <div class="mt-6 flex items-center justify-center gap-2 text-sm text-gray-600">
          <button class="px-3 py-1 rounded-lg border" :disabled="page <= 1" @click="prevPage">上一页</button>
          <span>{{ page }}</span>
          <button class="px-3 py-1 rounded-lg border" :disabled="currentList.length < size" @click="nextPage">下一页</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Plus } from 'lucide-vue-next';
import { fetchAlbumDetail, fetchPlaylistDetail, fetchMyPlaylists, getMyLibrary, getMyLibrarySummary } from '@/api/musicApi';
import { isTokenValid } from '@/js/auth';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import LibraryTabs from '@/components/music/LibraryTabs.vue';
import MusicCard from '@/components/music/MusicCard.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';

const router = useRouter();
const route = useRoute();
const playerStore = useMusicPlayerStore();
const isLoggedIn = ref(isTokenValid());
const activeSection = ref('recent');
const loading = ref(false);
const page = ref(1);
const size = ref(24);
const summary = ref({ recentCount: 0, artistCount: 0, albumCount: 0, trackCount: 0 });
const libraryData = ref({ recent: [], artists: [], albums: [], tracks: [] });
const myPlaylists = ref([]);

const displayTabs = computed(() => {
  const tabs = [];
  if (summary.value.recentCount > 0) tabs.push({ key: 'recent', label: '最近添加' });
  if (summary.value.artistCount > 0) tabs.push({ key: 'artists', label: '艺人' });
  if (summary.value.albumCount > 0) tabs.push({ key: 'albums', label: '专辑' });
  if (summary.value.trackCount > 0) tabs.push({ key: 'tracks', label: '歌曲' });
  if (isLoggedIn.value) tabs.push({ key: 'playlists', label: '播放列表' });
  return tabs;
});

const currentList = computed(() => {
  if (activeSection.value === 'playlists') return myPlaylists.value;
  return libraryData.value[activeSection.value] || [];
});

const resolvePayload = (resp) => resp?.data?.data ?? resp?.data ?? resp;

const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  albumId: track.albumId,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  primaryArtistId: track.primaryArtistId ?? track.artistId,
  albumName: track.albumTitle ?? track.albumName,
  duration: track.durationSeconds ?? track.duration,
  coverUrl: toAbsoluteUrl(track.coverUrl),
  type: 'track'
});
const mapAlbumCard = (album) => ({ id: album.id, title: album.title, description: [album.artistName, album.releaseDate].filter(Boolean).join(' • '), coverUrl: toAbsoluteUrl(album.coverUrl), type: 'album' });
const mapPlaylistCard = (playlist) => ({ id: playlist.id, title: playlist.title, description: playlist.description || '', coverUrl: toAbsoluteUrl(playlist.coverUrl), type: 'playlist' });

const fetchSummary = async () => {
  if (!isLoggedIn.value) return;
  const data = resolvePayload(await getMyLibrarySummary());
  summary.value = { ...summary.value, ...data };
  if (!displayTabs.value.find((tab) => tab.key === activeSection.value)) {
    activeSection.value = displayTabs.value[0]?.key || 'playlists';
  }
};

const fetchLibraryData = async () => {
  loading.value = true;
  try {
    if (activeSection.value === 'playlists') {
      const data = resolvePayload(await fetchMyPlaylists());
      myPlaylists.value = Array.isArray(data) ? data.map(mapPlaylistCard) : [];
      return;
    }
    const data = resolvePayload(await getMyLibrary({ tab: activeSection.value, page: page.value, size: size.value }));
    const records = data?.records || [];
    libraryData.value[activeSection.value] = (activeSection.value === 'artists')
      ? records.map((artist) => ({ ...artist, avatarUrl: toAbsoluteUrl(artist.avatarUrl) }))
      : records.map((item) => {
        if (activeSection.value === 'tracks') return mapTrack(item);
        if (activeSection.value === 'recent') return item.type === 'playlist' ? mapPlaylistCard(item) : mapAlbumCard(item);
        return mapAlbumCard(item);
      });
  } finally {
    loading.value = false;
  }
};

const prevPage = () => { if (page.value > 1) { page.value -= 1; fetchLibraryData(); } };
const nextPage = () => { page.value += 1; fetchLibraryData(); };

onMounted(async () => {
  await fetchSummary();
  await fetchLibraryData();
});

watch(() => activeSection.value, () => {
  page.value = 1;
  router.replace({ name: 'music-library', query: { section: activeSection.value } });
  fetchLibraryData();
});

watch(() => route.query.section, (section) => {
  if (section && displayTabs.value.find((tab) => tab.key === section)) {
    activeSection.value = section;
  }
}, { immediate: true });

const handleArtistClick = (artist) => router.push({ name: 'artist-detail', params: { id: artist.id } });
const handleAlbumClick = (album) => {
  if (album.type === 'album') router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
  if (album.type === 'playlist') router.push({ name: 'playlist-detail', params: { id: album.id } });
};
const handlePlayAlbum = async (album) => {
  const response = album.type === 'album' ? await fetchAlbumDetail(album.id) : await fetchPlaylistDetail(album.id);
  const data = response?.data ?? response;
  const tracks = (data?.tracks || []).map(mapTrack);
  if (tracks.length) {
    playerStore.setPlayMode('sequence');
    playerStore.play(tracks[0], tracks);
  }
};
</script>
