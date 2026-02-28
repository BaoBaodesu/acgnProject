<template>
  <div class="w-full min-h-full pb-20">

    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">主页</h1>
    </div>

    <div class="space-y-2">

      <MusicPersonalizedCards
          :cards="personalizedCards"
          @card-click="handlePersonalizedCardClick"
      />

      <MusicSectionRow
          v-if="showRecentPlayed"
          title="最近播放"
          subtitle="快速回到你热爱的节奏"
          :items="recentPlayedItems"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          title="热门专辑"
          subtitle="大家都在听的专辑"
          :items="hotAlbums"
          :more-to="{ name: 'music-albums' }"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          title="最新发行"
          subtitle="按发行时间排序的最新专辑"
          :items="latestReleases"
          :more-to="{ name: 'music-discover' }"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MusicSectionRow from '@/components/music/MusicSectionRow.vue';
import MusicPersonalizedCards from '@/components/music/MusicPersonalizedCards.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchAlbumDetail, fetchMusicHome, fetchMusicLibrary, fetchPersonalizedRecommend, fetchPlaylistDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { isTokenValid } from '@/js/auth';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const personalizedCards = ref([]);
const recommendedPlaylists = ref([]);
const hotAlbums = ref([]);
const latestReleases = ref([]);
const recentPlayedFallback = ref([]);
const isLoggedIn = ref(isTokenValid());
const showRecentPlayed = computed(() => isLoggedIn.value);

const syncLoginState = () => {
  isLoggedIn.value = isTokenValid();
};

// ---------- 映射工具 ----------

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

const mapPlaylistCard = (playlist) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist',
  badge: playlist.tagText || '',
  ratio: '4:5',
});

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' · '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album',
});

// ---------- 最近播放（仍按历史记录走，但只取专辑/歌单维度，兜底用专辑列表） ----------

const recentPlayedItems = computed(() => {
  if (!isLoggedIn.value) {
    return [];
  }
  // 历史记录暂时保留，后续可按需转为专辑维度
  if (playerStore.history.length) {
    return playerStore.history.slice(0, 10).map((track) => ({
      id: track.albumId ?? track.id ?? track.contentId,
      title: track.albumName || track.title,
      description: track.artistName || '',
      coverUrl: track.coverUrl,
      type: track.albumId ? 'album' : 'track',
    }));
  }
  return recentPlayedFallback.value;
});

// ---------- 数据加载 ----------

const loadHome = async () => {
  try {
    const [personalizedRes, homeRes, libRes] = await Promise.all([
      fetchPersonalizedRecommend().catch(() => ({ data: [] })),
      fetchMusicHome().catch(() => ({})),
      fetchMusicLibrary().catch(() => ({})),
    ]);

    personalizedCards.value = (personalizedRes?.data ?? personalizedRes ?? []) || [];

    const homeData = homeRes?.data ?? homeRes ?? {};
    const libData = libRes?.data ?? libRes ?? {};

    // 推荐歌单（供其他处使用）
    recommendedPlaylists.value = (homeData.recommendPlaylists || []).map(mapPlaylistCard);

    // 热门专辑（优先从 home 拿 hotAlbums，兜底取 library 的 albums/recentAlbums）
    const albums = homeData.hotAlbums || libData.albums || libData.recentAlbums || [];
    hotAlbums.value = albums.map(mapAlbumCard);

    // 最新发行：与后端一致按 release_date DESC 已排序，直接使用（最新从左到右）
    latestReleases.value = (homeData.hotAlbums || []).map(mapAlbumCard);

    // 兜底最近播放
    recentPlayedFallback.value = albums.slice(0, 6).map(mapAlbumCard);
  } catch (error) {
    personalizedCards.value = [];
    recommendedPlaylists.value = [];
    hotAlbums.value = [];
    latestReleases.value = [];
    recentPlayedFallback.value = [];
  }
};

onMounted(() => {
  syncLoginState();
  window.addEventListener('storage', syncLoginState);
  loadHome();
});

onBeforeUnmount(() => {
  window.removeEventListener('storage', syncLoginState);
});

// ---------- 交互 ----------

const handlePersonalizedCardClick = (card) => {
  const t = card.targetType;
  if (t === 'playlist' && card.targetId != null) {
    router.push({ name: 'playlist-detail', params: { id: card.targetId } });
  } else if (t === 'album' && card.targetId != null) {
    router.push({ name: 'musicAlbumDetail', params: { id: card.targetId } });
  } else if (t === 'artist' && card.targetId != null) {
    router.push({ name: 'artist-detail', params: { id: card.targetId } });
  } else if (t === 'mix' && Array.isArray(card.trackIds) && card.trackIds.length) {
    router.push({
      name: 'music-mix',
      query: { ids: card.trackIds.join(','), title: card.title || '精选' },
    });
  }
};

const handleCardClick = (item) => {
  if (item.type === 'playlist') {
    router.push({ name: 'playlist-detail', params: { id: item.id } });
  } else if (item.type === 'album') {
    router.push({ name: 'musicAlbumDetail', params: { id: item.id } });
  } else if (item.type === 'artist') {
    router.push({ name: 'artist-detail', params: { id: item.id } });
  } else if (item.type === 'track') {
    handlePlayItem(item);
  }
};

const handlePlayItem = async (item) => {
  if (!item) return;
  try {
    let tracks = [];
    if (item.type === 'album') {
      const response = await fetchAlbumDetail(item.id);
      const data = response?.data ?? response;
      tracks = (data?.tracks || []).map(mapTrack);
    } else if (item.type === 'playlist') {
      const response = await fetchPlaylistDetail(item.id);
      const data = response?.data ?? response;
      tracks = (data?.tracks || []).map(mapTrack);
    } else if (item.type === 'track') {
      tracks = [item];
    }
    if (tracks.length) {
      playerStore.setPlayMode('sequence');
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};
</script>
