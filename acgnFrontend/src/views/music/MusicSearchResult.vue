<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- 1. 顶部搜索栏 (Sticky) -->
    <div class="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-gray-100/50 px-8 py-6">
      <div class="max-w-3xl">
        <h1 class="text-3xl font-bold text-gray-900 tracking-tight mb-4">搜索</h1>
        <MusicSearchBar
            v-model="keyword"
            @search="doSearch"
            placeholder="搜索歌曲、歌单、艺人..."
        />
      </div>
    </div>

    <!-- 2. 内容区域 -->
    <div class="px-8 py-6 max-w-7xl mx-auto">

      <!-- Loading -->
      <div v-if="loading" class="flex flex-col items-center justify-center h-64 text-gray-400">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600 mb-4"></div>
        <p>正在搜索 "{{ keyword }}" ...</p>
      </div>

      <!-- Result Container -->
      <div v-else-if="hasSearched">

        <!-- 全局空状态 -->
        <div v-if="!hasAnyResult" class="flex flex-col items-center justify-center h-64 text-gray-400">
          <SearchX class="w-16 h-16 mb-4 opacity-20" />
          <h3 class="text-lg font-medium text-gray-600">未找到与 "{{ keyword }}" 相关的内容</h3>
          <p class="text-sm mt-1">请尝试检查拼写或使用不同的关键词。</p>
        </div>

        <!-- 有结果显示 -->
        <div v-else class="space-y-10">

          <!-- 1. 歌曲结果 -->
          <section v-if="searchResult.tracks.length > 0">
            <div class="flex items-end justify-between mb-4 border-b border-gray-100 pb-2">
              <h2 class="text-xl font-bold text-gray-900 flex items-center">
                <Music2 class="w-5 h-5 mr-2 text-red-500" />
                歌曲
              </h2>
              <button
                  @click="handleViewAll('tracks')"
                  class="text-sm font-medium text-gray-500 hover:text-red-600 transition-colors"
              >
                查看全部
              </button>
            </div>

            <TrackList
                :tracks="searchResult.tracks"
                :show-header="true"
                :current-track-id="playerStore.currentTrack?.id"
                @play-track="handlePlayTrack"
            />
          </section>

          <div v-else-if="searchResult.tracks.length === 0 && (collectionItems.length > 0 || searchResult.artists.length > 0)" class="text-gray-400 text-sm italic py-4">
            没有找到相关歌曲
          </div>

          <!-- 2. 歌单 / 专辑结果 -->
          <section v-if="collectionItems.length > 0">
            <div class="flex items-end justify-between mb-4 border-b border-gray-100 pb-2">
              <h2 class="text-xl font-bold text-gray-900 flex items-center">
                <Disc class="w-5 h-5 mr-2 text-red-500" />
                歌单与专辑
              </h2>
            </div>

            <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6">
              <MusicCard
                  v-for="item in collectionItems"
                  :key="item.id"
                  v-bind="item"
                  @click="handlePlaylistClick(item)"
                  @play="handlePlaylistPlay(item)"
              />
            </div>
          </section>

          <!-- 3. 艺人结果 -->
          <section v-if="searchResult.artists.length > 0">
            <div class="flex items-end justify-between mb-4 border-b border-gray-100 pb-2">
              <h2 class="text-xl font-bold text-gray-900 flex items-center">
                <User class="w-5 h-5 mr-2 text-red-500" />
                艺人
              </h2>
            </div>

            <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6 justify-items-center sm:justify-items-start">
              <ArtistCard
                  v-for="artist in searchResult.artists"
                  :key="artist.id"
                  :artist="artist"
                  @click="handleArtistClick"
              />
            </div>
          </section>

        </div>
      </div>

      <!-- 初始未搜索状态 -->
      <div v-else class="h-64 flex items-center justify-center text-gray-400">
        <p>输入关键词开始搜索音乐</p>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, watch, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { SearchX, Music2, Disc, User } from 'lucide-vue-next';
import { fetchAlbumDetail, fetchPlaylistDetail, searchMusic as searchMusicApi } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { normalizeKeywordForSearch } from '@/utils/searchKeyword';

// 引入子组件
import MusicSearchBar from '@/components/music/MusicSearchBar.vue';
import TrackList from '@/components/music/TrackList.vue';
import MusicCard from '@/components/music/MusicCard.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';

const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

// 状态
const keyword = ref('');
const loading = ref(false);
const hasSearched = ref(false); // 是否执行过搜索
const searchResult = ref({
  tracks: [],
  playlists: [],
  albums: [],
  artists: []
});

// 计算是否有结果
const hasAnyResult = computed(() => {
  if (!searchResult.value) return false;
  const { tracks, playlists, albums, artists } = searchResult.value;
  return tracks.length > 0 || playlists.length > 0 || albums.length > 0 || artists.length > 0;
});

const collectionItems = computed(() => {
  const playlists = searchResult.value.playlists || [];
  const albums = searchResult.value.albums || [];
  return [...playlists, ...albums];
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
    duration: track.durationSeconds ?? track.duration,
    coverUrl: toAbsoluteUrl(track.coverUrl),
    hasSource: track.hasSource !== false,
  };
};

const mapPlaylist = (playlist) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist'
});

const mapAlbum = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' • '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album'
});

const searchMusic = async (kw) => {
  loading.value = true;
  hasSearched.value = true;

  if (!kw.trim()) {
    searchResult.value = { tracks: [], playlists: [], albums: [], artists: [] };
    loading.value = false;
    return;
  }

  try {
    const response = await searchMusicApi({ keyword: normalizeKeywordForSearch(kw) });
    const data = response?.data ?? response;
    searchResult.value = {
      tracks: (data?.tracks || []).map(mapTrack),
      playlists: (data?.playlists || []).map(mapPlaylist),
      albums: (data?.albums || []).map(mapAlbum),
      artists: (data?.artists || []).map((artist) => ({
        id: artist.id,
        name: artist.name,
        description: artist.description,
        avatarUrl: artist.avatarUrl ? toAbsoluteUrl(artist.avatarUrl) : null
      }))
    };
  } catch (error) {
    searchResult.value = { tracks: [], playlists: [], albums: [], artists: [] };
  }

  loading.value = false;
};

// ----------------------------------------------------------------
// 交互逻辑
// ----------------------------------------------------------------

// 执行搜索
const doSearch = (kw) => {
  if (!kw) return;
  // 更新 URL query，这会触发下方的 watch 从而调用 searchMusic
  router.push({ name: 'music-search', query: { q: kw } });
};

// 监听路由参数变化 (包括首次加载和后续搜索)
watch(() => route.query.q, (newQ) => {
  if (newQ) {
    keyword.value = newQ;
    searchMusic(newQ);
  } else {
    // 如果没有 q 参数，重置
    keyword.value = '';
    searchResult.value = { tracks: [], playlists: [], albums: [], artists: [] };
    hasSearched.value = false;
  }
}, { immediate: true });

// 播放歌曲：同曲切换播放/暂停，异曲则播放该曲
const handlePlayTrack = ({ track }) => {
  const list = searchResult.value?.tracks || [];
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
  playerStore.play(track, list);
};

// 跳转歌单/专辑
const handlePlaylistClick = (item) => {
  if (item.type === 'album') {
    router.push({ name: 'musicAlbumDetail', params: { id: item.id } });
  } else {
    router.push({ name: 'playlist-detail', params: { id: item.id } });
  }
};

// 播放歌单/专辑 (Mock)
const handlePlaylistPlay = async (item) => {
  try {
    const response = item.type === 'album'
        ? await fetchAlbumDetail(item.id)
        : await fetchPlaylistDetail(item.id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

// 跳转艺人
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

// 查看全部 (占位)
const handleViewAll = (type) => {
  console.log('View all', type);
};

</script>
