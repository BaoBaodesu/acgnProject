<template>
  <div class="w-full min-h-full pb-20">

    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">主页</h1>
    </div>

    <div class="space-y-2">

      <MusicSectionRow
          title="专属精选推荐"
          subtitle="根据你的口味量身定制"
          :items="recommendedPlaylists"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          title="最近播放"
          subtitle="快速回到你热爱的节奏"
          :items="recentPlayedItems"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          title="最新发行"
          subtitle="本周新碟上架"
          :items="newReleases"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          title="热门歌曲"
          subtitle="正在流行的旋律"
          :items="hotTracks"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MusicSectionRow from '@/components/music/MusicSectionRow.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchAlbumDetail, fetchMusicHome, fetchPlaylistDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const recommendedPlaylists = ref([]);
const newReleases = ref([]);
const hotTracks = ref([]);
const recentPlayedFallback = ref([]);

const mapTrack = (track) => ({
  id: track.contentId ?? track.id,
  contentId: track.contentId ?? track.id,
  title: track.title,
  artistName: track.primaryArtistName ?? track.artistName,
  albumName: track.albumTitle ?? track.albumName,
  coverUrl: toAbsoluteUrl(track.coverUrl),
  duration: track.durationSeconds ?? track.duration
});

const mapTrackCard = (track, extra = {}) => ({
  id: track.contentId ?? track.id,
  title: track.title,
  description: [track.primaryArtistName, track.albumTitle].filter(Boolean).join(' • '),
  coverUrl: toAbsoluteUrl(track.coverUrl),
  type: 'track',
  track: mapTrack(track),
  ...extra
});

const mapPlaylistCard = (playlist) => ({
  id: playlist.id,
  title: playlist.title,
  description: playlist.description || playlist.tagText || (playlist.trackCount ? `${playlist.trackCount} 首歌` : ''),
  coverUrl: toAbsoluteUrl(playlist.coverUrl),
  type: 'playlist',
  badge: playlist.tagText || '',
  ratio: '4:5'
});

const recentPlayedItems = computed(() => {
  if (playerStore.history.length) {
    return playerStore.history.map((track) => ({
      id: track.id ?? track.contentId,
      title: track.title,
      description: [track.artistName, track.albumName].filter(Boolean).join(' • '),
      coverUrl: toAbsoluteUrl(track.coverUrl),
      type: 'track',
      track
    }));
  }
  return recentPlayedFallback.value;
});

// ----------------------------------------------------------------
// 交互逻辑
// ----------------------------------------------------------------

const loadHome = async () => {
  try {
    const response = await fetchMusicHome();
    const data = response?.data ?? response;
    recommendedPlaylists.value = (data?.recommendPlaylists || []).map(mapPlaylistCard);
    newReleases.value = (data?.newTracks || []).map((track) =>
        mapTrackCard(track, { badge: 'New' })
    );
    hotTracks.value = (data?.hotTracks || []).map(mapTrackCard);
    recentPlayedFallback.value = (data?.recentPlayed || []).map(mapTrackCard);
  } catch (error) {
    recommendedPlaylists.value = [];
    newReleases.value = [];
    hotTracks.value = [];
    recentPlayedFallback.value = [];
  }
};

onMounted(() => {
  loadHome();
});

// 处理卡片点击 -> 导航
const handleCardClick = (item) => {
  console.log('Navigate to:', item.type, item.id);

  switch (item.type) {
    case 'playlist':
      router.push({ name: 'playlist-detail', params: { id: item.id } });
      break;
    case 'artist':
      router.push({ name: 'artist-detail', params: { id: item.id } });
      break;
    case 'album':
      router.push({ name: 'musicAlbumDetail', params: { id: item.id } });
      break;
    case 'track':
      // 如果是单曲，点击直接播放
      playerStore.play(item.track ?? mapTrack(item));
      break;
    default:
      console.warn('Unknown item type:', item.type);
  }
};

// 处理播放按钮点击 -> 直接播放
const handlePlayItem = async (item) => {
  if (!item) return;

  if (item.type === 'track') {
    playerStore.play(item.track ?? mapTrack(item));
    return;
  }

  if (item.type === 'playlist') {
    try {
      const response = await fetchPlaylistDetail(item.id);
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
    return;
  }

  if (item.type === 'album') {
    try {
      const response = await fetchAlbumDetail(item.id);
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
  }
};
</script>
