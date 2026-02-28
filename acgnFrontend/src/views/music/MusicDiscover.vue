<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50 sticky top-0 bg-white/95 backdrop-blur z-10">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">新发现</h1>
    </div>

    <div v-if="loading" class="flex justify-center items-center h-80">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else class="space-y-2">

      <!-- 顶部双大卡 -->
      <section
        v-if="featuredPlaylist || featuredAlbum"
        class="px-6 sm:px-8 pt-6 pb-2"
      >
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 md:gap-5">
          <!-- 左卡：歌单 -->
          <button
            v-if="featuredPlaylist"
            type="button"
            class="group relative text-left rounded-xl overflow-hidden bg-gray-100 shadow-sm hover:shadow-lg transition-shadow focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-2"
            @click="goPlaylist(featuredPlaylist.id)"
          >
            <div class="aspect-[4/3] relative">
              <img
                v-if="featuredPlaylist.coverUrl"
                :src="resolvedUrl(featuredPlaylist.coverUrl)"
                alt=""
                class="absolute inset-0 w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div v-else class="absolute inset-0 bg-gradient-to-br from-rose-400 via-pink-500 to-purple-600" />
              <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/10 to-transparent" />
              <div class="absolute top-3 left-3">
                <span class="text-[11px] font-semibold uppercase tracking-wider text-white/90">歌单已更新</span>
              </div>
              <div class="absolute bottom-0 left-0 right-0 p-4 md:p-5">
                <h3 class="text-lg md:text-xl font-bold text-white drop-shadow-md line-clamp-1">{{ featuredPlaylist.title }}</h3>
                <p v-if="featuredPlaylist.description" class="text-sm text-white/80 mt-0.5 line-clamp-1">{{ featuredPlaylist.description }}</p>
              </div>
            </div>
          </button>

          <!-- 右卡：专辑 -->
          <button
            v-if="featuredAlbum"
            type="button"
            class="group relative text-left rounded-xl overflow-hidden bg-gray-100 shadow-sm hover:shadow-lg transition-shadow focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-2"
            @click="goAlbum(featuredAlbum.id)"
          >
            <div class="aspect-[4/3] relative">
              <img
                v-if="featuredAlbum.coverUrl"
                :src="resolvedUrl(featuredAlbum.coverUrl)"
                alt=""
                class="absolute inset-0 w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div v-else class="absolute inset-0 bg-gradient-to-br from-sky-400 via-blue-500 to-indigo-600" />
              <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-black/10 to-transparent" />
              <div class="absolute top-3 left-3">
                <span class="text-[11px] font-semibold uppercase tracking-wider text-white/90">新 EP</span>
              </div>
              <div class="absolute bottom-0 left-0 right-0 p-4 md:p-5">
                <h3 class="text-lg md:text-xl font-bold text-white drop-shadow-md line-clamp-1">{{ featuredAlbum.title }}</h3>
                <p v-if="featuredAlbum.artistName" class="text-sm text-white/80 mt-0.5 line-clamp-1">{{ featuredAlbum.artistName }}</p>
              </div>
            </div>
          </button>
        </div>
      </section>

      <!-- 最新发行 -->
      <section v-if="newAlbums.length" class="flex flex-col py-6 border-b border-gray-100/50">
        <div class="flex items-end justify-between px-6 sm:px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">最新发行</h2>
          <router-link
            :to="{ name: 'music-albums' }"
            class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors"
          >
            查看全部
            <ChevronRight class="w-4 h-4 ml-0.5 transition-transform group-hover:translate-x-0.5" />
          </router-link>
        </div>
        <div class="px-6 sm:px-8 grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-5">
          <MusicCard
            v-for="album in newAlbums"
            :key="album.id"
            v-bind="album"
            @click="goAlbum(album.id)"
            @play="playAlbum(album.id)"
          />
        </div>
      </section>

      <!-- 最新歌曲 -->
      <section v-if="newTracks.length" class="flex flex-col py-6">
        <div class="flex items-end justify-between px-6 sm:px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">最新歌曲</h2>
        </div>
        <div class="px-6 sm:px-8">
          <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-x-6 gap-y-1">
            <button
              v-for="(track, idx) in newTracks"
              :key="track.contentId || track.id"
              type="button"
              class="group flex items-center gap-3 py-2.5 px-2 rounded-lg hover:bg-gray-50 transition-colors text-left w-full"
              @click="playTrack(track, idx)"
            >
              <img
                v-if="track.coverUrl"
                :src="track.coverUrl"
                alt=""
                class="w-11 h-11 rounded-md object-cover flex-shrink-0 bg-gray-200"
              />
              <div v-else class="w-11 h-11 rounded-md bg-gray-200 flex-shrink-0 flex items-center justify-center text-gray-400">
                <Music2 class="w-5 h-5" />
              </div>
              <div class="flex-1 min-w-0">
                <div class="text-sm font-medium text-gray-900 truncate">{{ track.title }}</div>
                <div class="text-xs text-gray-500 truncate">{{ track.artistName }}</div>
              </div>
              <EllipsisHorizontalIcon class="w-5 h-5 text-gray-400 opacity-0 group-hover:opacity-100 transition-opacity flex-shrink-0" />
            </button>
          </div>
        </div>
      </section>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ChevronRightIcon as ChevronRight, EllipsisHorizontalIcon } from '@heroicons/vue/24/outline';
import { Music2 } from 'lucide-vue-next';
import MusicCard from '@/components/music/MusicCard.vue';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchMusicDiscover, fetchAlbumDetail } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

const router = useRouter();
const playerStore = useMusicPlayerStore();

const loading = ref(true);
const featuredPlaylist = ref(null);
const featuredAlbum = ref(null);
const newAlbums = ref([]);
const newTracks = ref([]);

const resolvedUrl = (url) => toAbsoluteUrl(url);

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' · '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album',
});

const mapTrack = (track) => {
  const artistName = track.primaryArtistName ?? track.artistName;
  return {
    id: track.contentId ?? track.id,
    contentId: track.contentId ?? track.id,
    albumId: track.albumId,
    albumContentId: track.albumContentId,
    title: track.title,
    artistName,
    primaryArtistId: track.primaryArtistId ?? track.artistId,
    albumName: track.albumTitle ?? track.albumName,
    coverUrl: toAbsoluteUrl(track.coverUrl),
    duration: track.durationSeconds ?? track.duration,
    hasSource: track.hasSource !== false,
  };
};

const loadDiscover = async () => {
  loading.value = true;
  try {
    const res = await fetchMusicDiscover();
    const data = res?.data ?? res ?? {};

    if (data.featuredPlaylist) {
      featuredPlaylist.value = {
        ...data.featuredPlaylist,
        coverUrl: toAbsoluteUrl(data.featuredPlaylist.coverUrl),
      };
    }
    if (data.featuredAlbum) {
      featuredAlbum.value = {
        ...data.featuredAlbum,
        coverUrl: toAbsoluteUrl(data.featuredAlbum.coverUrl),
      };
    }
    newAlbums.value = (data.newAlbums || []).map(mapAlbumCard);
    newTracks.value = (data.newTracks || []).map(mapTrack);
  } catch {
    featuredPlaylist.value = null;
    featuredAlbum.value = null;
    newAlbums.value = [];
    newTracks.value = [];
  } finally {
    loading.value = false;
  }
};

onMounted(loadDiscover);

const goPlaylist = (id) => {
  if (id != null) router.push({ name: 'playlist-detail', params: { id } });
};
const goAlbum = (id) => {
  if (id != null) router.push({ name: 'musicAlbumDetail', params: { id } });
};

const playAlbum = async (id) => {
  try {
    const response = await fetchAlbumDetail(id);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.setPlayMode('sequence');
      playerStore.play(tracks[0], tracks);
    }
  } catch {
    // ignore
  }
};

const playTrack = (track, idx) => {
  playerStore.setPlayMode('sequence');
  playerStore.play(track, newTracks.value);
};
</script>
