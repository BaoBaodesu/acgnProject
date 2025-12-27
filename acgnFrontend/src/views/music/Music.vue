<template>
  <div class="w-full min-h-full pb-20">

    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">主页</h1>
    </div>

    <div class="space-y-2">

      <MusicSectionRow
          v-if="recommendedPlaylists.length"
          title="专属精选推荐"
          subtitle="根据你的口味量身定制"
          :items="recommendedPlaylists"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          v-if="recentPlayedItems.length"
          title="最近播放"
          subtitle="快速回到你热爱的节奏"
          :items="recentPlayedItems"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          v-if="newReleases.length"
          title="最新发行"
          subtitle="本周新碟上架"
          :items="newReleases"
          @card-click="handleCardClick"
          @play-item="handlePlayItem"
      />

      <MusicSectionRow
          v-if="hotTracks.length"
          title="正在热播"
          subtitle="大家都在听"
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
import { fetchMusicHome } from '@/api/music';
import { useMusicPlayback } from '@/js/useMusicPlayback';
import { mapTrackSummary } from '@/js/musicMapper';

const router = useRouter();
const playerStore = useMusicPlayerStore();
const { playTrackById, playPlaylistFirst, mapPlaylistItems, mapTrackItems } = useMusicPlayback();

const recommendedPlaylists = ref([]);
const newReleases = ref([]);
const hotTracks = ref([]);
const fallbackRecent = ref([]);

const loadHome = async () => {
  const res = await fetchMusicHome();
  if (res?.code === 200 && res.data) {
    recommendedPlaylists.value = mapPlaylistItems(res.data.recommendPlaylists || []);
    newReleases.value = mapTrackItems(res.data.newTracks || []).map(toTrackCard);
    hotTracks.value = mapTrackItems(res.data.hotTracks || []).map(toTrackCard);
    fallbackRecent.value = mapTrackItems(res.data.recentPlayed || []).map(toTrackCard);
  }
};

const toTrackCard = (track) => ({
  ...track,
  title: track.title,
  description: [track.artistName, track.albumName].filter(Boolean).join(' • '),
  coverUrl: track.coverUrl,
  type: 'track'
});

const recentPlayedItems = computed(() => {
  if (playerStore.history.length) {
    return playerStore.history.map((track) => ({
      id: track.id,
      title: track.title,
      description: [track.artistName, track.albumName].filter(Boolean).join(' • '),
      coverUrl: track.coverUrl,
      type: track.type || 'track'
    }));
  }
  return fallbackRecent.value;
});

onMounted(() => {
  loadHome();
});

// 处理卡片点击 -> 导航
const handleCardClick = (item) => {
  switch (item.type) {
    case 'playlist':
      router.push({ name: 'playlist-detail', params: { id: item.id } });
      break;
    case 'artist':
      router.push({ name: 'artist-detail', params: { id: item.id } });
      break;
    case 'album':
      router.push({ name: 'album-detail', params: { id: item.id } });
      break;
    default:
      console.warn('Unknown item type:', item.type);
  }
};

// 处理卡片播放按钮点击 -> 直接播放
const handlePlayItem = async (item) => {
  if (item.type === 'playlist') {
    await playPlaylistFirst(item.id);
    return;
  }
  if (item.type === 'track') {
    await playTrackById(item.id, hotTracks.value.map(mapTrackSummary));
  }
};

</script>
