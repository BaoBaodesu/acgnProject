<template>
  <div class="w-full min-h-full pb-20">
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">最近播放</h1>
      <p class="text-sm text-gray-500 mt-1">按播放时间排序的专辑与歌曲</p>
    </div>

    <template v-if="!isLoggedIn || (recentAlbums.length === 0 && songGroups.length === 0)">
      <div class="px-8 py-12 text-center text-gray-500">
        <p v-if="!isLoggedIn">请先登录后查看最近播放</p>
        <p v-else>暂无最近播放记录，去听听歌吧</p>
      </div>
    </template>

    <template v-else>
      <section v-if="recentAlbums.length" class="flex flex-col py-6 border-b border-gray-100/50">
        <h2 class="text-xl font-bold text-gray-900 tracking-tight px-6 sm:px-8 mb-4">最近播放的专辑</h2>
        <div class="relative group/list px-6 sm:px-8 pb-7">
          <div class="flex overflow-x-auto overflow-y-hidden gap-5 scroll-smooth snap-x snap-mandatory scrollbar-hide">
            <MusicCard
                v-for="item in recentAlbums"
                :key="item.id"
                v-bind="item"
                class="flex-shrink-0 snap-start w-44"
                @click="(id) => handleAlbumCardClick(id)"
                @play="(id) => handleAlbumPlay(id)"
            />
          </div>
        </div>
      </section>

      <section v-if="songGroups.length" class="py-6">
        <h2 class="text-xl font-bold text-gray-900 tracking-tight px-6 sm:px-8 mb-4">最近播放的歌曲</h2>
        <div class="px-6 sm:px-8 space-y-6">
          <div v-for="group in songGroups" :key="group.dateKey" class="space-y-2">
            <h3 class="text-sm font-semibold text-gray-500 sticky top-0 bg-white/95 py-1">
              {{ group.displayLabel }}
            </h3>
            <ul class="space-y-0">
              <li
                  v-for="(entry, idx) in group.items"
                  :key="entry.track.id ?? entry.track.contentId ?? idx"
                  class="flex items-center gap-3 py-2.5 px-3 rounded-lg hover:bg-gray-100/80 transition-colors cursor-pointer group"
                  @click="handlePlayTrack(entry.track)"
              >
                <div class="w-10 h-10 rounded overflow-hidden bg-gray-200 flex-shrink-0">
                  <img
                      v-if="entry.track.coverUrl"
                      :src="toAbsoluteUrl(entry.track.coverUrl)"
                      :alt="entry.track.title"
                      class="w-full h-full object-cover"
                  />
                  <div v-else class="w-full h-full flex items-center justify-center text-gray-400">
                    <Music class="w-5 h-5" />
                  </div>
                </div>
                <div class="flex-1 min-w-0">
                  <p class="text-sm font-medium text-gray-900 truncate">{{ entry.track.title || '未知歌曲' }}</p>
                  <p class="text-xs text-gray-500 truncate">{{ entry.track.artistName || '未知艺人' }}</p>
                </div>
                <div class="text-xs text-gray-400 font-mono flex-shrink-0">
                  {{ formatDuration(entry.track.duration ?? entry.track.durationSeconds) }}
                </div>
                <div class="w-8 h-8 rounded-full bg-gray-200/80 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity flex-shrink-0">
                  <Play class="w-4 h-4 text-gray-700" />
                </div>
              </li>
            </ul>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { Music, Play } from 'lucide-vue-next';
import MusicCard from '@/components/music/MusicCard.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchAlbumDetail } from '@/api/musicApi';
import { fetchHistory } from '@/api/historyApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { isTokenValid } from '@/js/auth';

const router = useRouter();
const playerStore = useMusicPlayerStore();
const isLoggedIn = ref(isTokenValid());
const backendAlbums = ref([]);

const syncLoginState = () => {
  isLoggedIn.value = isTokenValid();
};

const loadBackendHistory = async () => {
  if (!isLoggedIn.value) {
    backendAlbums.value = [];
    return;
  }
  try {
    const resp = await fetchHistory({ type: 'music', page: 1, size: 50 });
    const payload = resp?.data ?? resp ?? {};
    const groups = Array.isArray(payload.groups) ? payload.groups : [];
    const items = groups.flatMap((g) => Array.isArray(g.items) ? g.items : []);

    const byAlbum = new Map();
    for (const item of items) {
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
    backendAlbums.value = Array.from(byAlbum.values()).sort((a, b) => b.playedAt - a.playedAt);
  } catch (e) {
    backendAlbums.value = [];
  }
};

onMounted(() => {
  window.addEventListener('storage', syncLoginState);
  loadBackendHistory();
});

onBeforeUnmount(() => {
  window.removeEventListener('storage', syncLoginState);
});

watch(isLoggedIn, (loggedIn) => {
  if (loggedIn) {
    loadBackendHistory();
  } else {
    backendAlbums.value = [];
  }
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
    coverUrl: track.coverUrl,
    duration: track.durationSeconds ?? track.duration,
    hasSource: track.hasSource !== false,
  };
};

const historyWithTime = computed(() => {
  const raw = Array.isArray(playerStore.history) ? playerStore.history : [];
  const list = raw.map((item, index) => {
    const track = item && typeof item === 'object' && 'track' in item ? item.track : item;
    const playedAt =
      item && typeof item === 'object' && 'playedAt' in item && item.playedAt != null
        ? item.playedAt
        : Date.now() - index * 1000;
    return { track, playedAt };
  }).filter(entry => entry.track);

  const current = playerStore.currentTrack;
  if (current) {
    const currentId = current.id ?? current.contentId;
    const first = list[0];
    const firstId = first?.track?.id ?? first?.track?.contentId;
    if (!first || String(currentId) !== String(firstId)) {
      list.unshift({ track: current, playedAt: Date.now() + 1 });
    }
  }

  return list;
});

const recentAlbums = computed(() => {
  const byAlbum = new Map();

  // 1) 后端历史（持久化），优先
  for (const item of backendAlbums.value) {
    if (!item?.id) continue;
    byAlbum.set(String(item.id), item);
  }

  // 2) 当前会话内存历史（可能尚未落库），补充
  for (const { track, playedAt } of historyWithTime.value) {
    const aid = track.albumContentId ?? track.albumId;
    if (aid == null) continue;
    const key = String(aid);
    if (!byAlbum.has(key) || playedAt > (byAlbum.get(key)?.playedAt ?? 0)) {
      byAlbum.set(key, {
        id: aid,
        title: track.albumName || track.title || '未知专辑',
        description: track.artistName || '',
        coverUrl: track.coverUrl,
        type: 'album',
        playedAt,
      });
    }
  }

  return Array.from(byAlbum.values())
    .sort((a, b) => (b.playedAt || 0) - (a.playedAt || 0));
});

const songGroups = computed(() => {
  const sorted = [...historyWithTime.value].sort((a, b) => b.playedAt - a.playedAt);
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const yesterday = new Date(today);
  yesterday.setDate(yesterday.getDate() - 1);
  const groups = [];
  let currentDateKey = null;
  let currentItems = [];

  const flush = (dateKey, displayLabel) => {
    if (currentItems.length) {
      groups.push({ dateKey, displayLabel, items: currentItems });
      currentItems = [];
    }
  };

  const dateKey = (ts) => {
    if (!ts) return '';
    const d = new Date(ts);
    d.setHours(0, 0, 0, 0);
    return d.getTime().toString();
  };

  const displayLabelFor = (ts) => {
    if (!ts) return '更早';
    const d = new Date(ts);
    d.setHours(0, 0, 0, 0);
    const t = d.getTime();
    if (t === today.getTime()) return '今天';
    if (t === yesterday.getTime()) return '昨天';
    return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`;
  };

  for (const entry of sorted) {
    const key = dateKey(entry.playedAt);
    if (key !== currentDateKey) {
      flush(currentDateKey, currentDateKey ? displayLabelFor(Number(currentDateKey)) : '');
      currentDateKey = key;
    }
    currentItems.push(entry);
  }
  flush(currentDateKey, currentDateKey ? displayLabelFor(Number(currentDateKey)) : '更早');
  return groups;
});

const formatDuration = (seconds) => {
  if (seconds == null) return '-:--';
  const m = Math.floor(Number(seconds) / 60);
  const s = Math.floor(Number(seconds) % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
};

const handleAlbumCardClick = (id) => {
  if (id != null) router.push({ name: 'musicAlbumDetail', params: { id: String(id) } });
};

const handleAlbumPlay = async (id) => {
  if (id == null) return;
  try {
    const response = await fetchAlbumDetail(id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.setPlayMode('sequence');
      playerStore.play(tracks[0], tracks);
    }
  } catch (e) {}
};

const handlePlayTrack = async (track) => {
  if (!track) return;
  const normalized = mapTrack(track);
  try {
    playerStore.play(normalized);
  } catch (e) {}
};
</script>
