<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <div class="px-4 sm:px-8 pt-6 sm:pt-8 pb-4 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">音乐主页</h1>
    </div>

    <div class="space-y-2">

      <section class="flex flex-col py-6 border-b border-gray-100/50">
        <MusicPersonalizedCards
            :cards="personalizedCards"
            @card-click="handlePersonalizedCardClick"
        />
      </section>

      <MusicSectionRow
          v-if="showRecentPlayed"
          title="最近播放"
          subtitle="快速回到你热爱的节奏"
          :items="recentPlayedItems"
          :more-to="{ name: 'music-recent-play' }"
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
import { ElMessage } from 'element-plus';
import { fetchAlbumDetail, fetchMusicHome, fetchMusicLibrary, fetchPersonalizedRecommend, fetchPlaylistDetail } from '@/api/musicApi';
import { fetchHistory } from '@/api/historyApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { isTokenValid } from '@/js/auth';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const personalizedCards = ref([]);
const recommendedPlaylists = ref([]);
const hotAlbums = ref([]);
const latestReleases = ref([]);
const recentPlayedFallback = ref([]);
const recentPlayedFromBackend = ref([]);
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

  if (recentPlayedFromBackend.value.length) {
    return recentPlayedFromBackend.value;
  }

  // history 项可能为 { track, playedAt }，兼容为 track
  const raw = (playerStore.history || []).slice(0, 10).map((item) => item.track ?? item);
  if (raw.length) {
    return raw.map((track) => ({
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
    const homeRes = await fetchMusicHome().catch(() => ({}));
    const libRes = isLoggedIn.value ? await fetchMusicLibrary().catch(() => ({})) : {};
    const personalizedRes = await fetchPersonalizedRecommend().catch(() => ({ data: [] }));
    const historyRes = isLoggedIn.value ? await fetchHistory({ type: 'music', page: 1, size: 20 }).catch(() => ({})) : {};

    const raw = personalizedRes?.data ?? personalizedRes;
    personalizedCards.value = Array.isArray(raw) ? raw : [];

    const homeData = homeRes?.data ?? homeRes ?? {};
    const libData = libRes?.data ?? libRes ?? {};
    const historyData = historyRes?.data ?? historyRes ?? {};

    // 推荐歌单（供其他处使用）
    recommendedPlaylists.value = (homeData.recommendPlaylists || []).map(mapPlaylistCard);

    // 热门专辑（优先从 home 拿 hotAlbums，兜底取 library 的 albums/recentAlbums）
    const albums = homeData.hotAlbums || libData.albums || libData.recentAlbums || [];
    hotAlbums.value = albums.map(mapAlbumCard);

    // 最新发行：后端提供 latestAlbums（按 release_date DESC 已排序），兜底使用热门专辑
    const latestAlbums = homeData.latestAlbums || homeData.hotAlbums || [];
    latestReleases.value = latestAlbums.map(mapAlbumCard);

    // 兜底最近播放
    recentPlayedFallback.value = albums.slice(0, 6).map(mapAlbumCard);

    // 最近播放：从历史接口按专辑维度构造卡片
    const historyGroups = Array.isArray(historyData.groups) ? historyData.groups : [];
    const historyItems = historyGroups.flatMap((g) => Array.isArray(g.items) ? g.items : []);
    const byAlbum = new Map();
    for (const item of historyItems) {
      const aid = item.contentId;
      if (!aid) continue;
      const playedAt = item.lastViewedAt ? new Date(item.lastViewedAt).getTime() : 0;
      const existing = byAlbum.get(aid);
      if (!existing || playedAt > existing.playedAt) {
        byAlbum.set(aid, {
          id: aid,
          title: item.title || '未知专辑',
          description: '',
          coverUrl: item.coverUrl,
          type: 'album',
          playedAt,
        });
      }
    }
    recentPlayedFromBackend.value = Array.from(byAlbum.values())
      .sort((a, b) => (b.playedAt || 0) - (a.playedAt || 0))
      .slice(0, 10);
  } catch (error) {
    personalizedCards.value = [];
    recommendedPlaylists.value = [];
    hotAlbums.value = [];
    latestReleases.value = [];
    recentPlayedFallback.value = [];
    recentPlayedFromBackend.value = [];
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
  if (!isTokenValid()) {
    ElMessage.warning('请登录后查看专属精选推荐');
    router.push({ name: 'LoginRegister', query: { redirect: router.currentRoute?.value?.fullPath || '/music' } });
    return;
  }
  const t = card.targetType;
  if (t === 'playlist' && card.targetId != null) {
    router.push({ name: 'playlist-detail', params: { id: card.targetId } });
  } else if (t === 'album' && card.targetId != null) {
    router.push({ name: 'musicAlbumDetail', params: { id: card.targetId } });
  } else if (t === 'artist' && card.targetId != null) {
    router.push({ name: 'artist-detail', params: { id: card.targetId } });
  } else if (t === 'mix') {
    const idList = Array.isArray(card.trackIds) ? card.trackIds : [];
    const idsStr = idList.map((id) => String(id)).join(',');
    router.push({
      name: 'music-mix',
      query: { ids: idsStr, title: card.title || '精选' },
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
