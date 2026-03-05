<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center h-96">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="artistData" class="flex flex-col">

      <!-- 1. 顶部 Hero / 介绍区域 -->
      <!-- 使用相对定位容器，背景图做模糊处理 -->
      <div class="relative w-full h-[340px] md:h-[380px] overflow-hidden group">

        <!-- 背景图层 -->
        <div class="absolute inset-0 z-0">
          <img
              :src="artistData.artist.bannerUrl"
              class="w-full h-full object-cover blur-2xl opacity-60 scale-110"
              alt="bg"
          />
          <div class="absolute inset-0 bg-gradient-to-t from-white via-white/40 to-transparent"></div>
        </div>

        <!-- 内容容器 -->
        <div class="relative z-10 h-full flex flex-col justify-end px-8 pb-8 max-w-7xl mx-auto w-full">
          <div class="flex flex-col md:flex-row md:items-end gap-6 md:gap-8">

            <!-- 头像 -->
            <div class="flex-shrink-0 shadow-xl rounded-full overflow-hidden border-4 border-white w-32 h-32 md:w-48 md:h-48">
              <img
                  :src="artistData.artist.avatarUrl"
                  :alt="artistData.artist.name"
                  class="w-full h-full object-cover"
              />
            </div>

            <!-- 文本信息 -->
            <div class="flex flex-col mb-1 flex-1 min-w-0">
              <h1 class="text-3xl md:text-5xl font-black text-gray-900 tracking-tight mb-2 truncate">
                {{ artistData.artist.name }}
              </h1>

              <!-- 简介 -->
              <p class="text-sm md:text-base text-gray-600 line-clamp-2 max-w-2xl mb-4 font-medium opacity-90">
                {{ artistData.artist.description }}
              </p>

              <div class="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs md:text-sm text-gray-500 mb-4">
                <span v-if="artistData.artist.type" class="flex items-center">
                  类型：{{ artistData.artist.type }}
                </span>
                <span v-if="artistData.artist.nationality" class="flex items-center">
                  国籍：{{ artistData.artist.nationality }}
                </span>
                <span v-if="artistData.artist.birthDate" class="flex items-center">
                  生日：{{ artistData.artist.birthDate }}
                </span>
              </div>

              <!-- 统计数据 -->
              <div class="flex items-center space-x-4 text-xs font-semibold text-gray-500 uppercase tracking-wider mb-5">
                <span class="flex items-center"><Mic2 class="w-3.5 h-3.5 mr-1" /> {{ artistData.artist.stats.songs }} 歌曲</span>
                <span class="flex items-center"><Disc class="w-3.5 h-3.5 mr-1" /> {{ artistData.artist.stats.albums }} 专辑</span>
                <span class="flex items-center"><Users class="w-3.5 h-3.5 mr-1" /> {{ artistData.artist.stats.fans }} 粉丝</span>
              </div>

              <!-- 操作按钮组 -->
              <div class="flex items-center space-x-3">
                <button
                    @click="handlePlayHotTracks"
                    class="flex items-center px-6 py-2.5 bg-red-600 hover:bg-red-700 text-white rounded-full font-semibold shadow-md hover:shadow-lg transition-all active:scale-95"
                >
                  <Play class="w-5 h-5 mr-2 fill-current" />
                  播放热门歌曲
                </button>

                <button
                    @click="toggleFollow"
                    :class="[
                    'flex items-center px-4 py-2.5 rounded-full font-medium border transition-all active:scale-95',
                    isFollowing
                      ? 'bg-transparent border-red-200 text-red-600 hover:bg-red-50'
                      : 'bg-white border-gray-300 text-gray-700 hover:bg-gray-50'
                  ]"
                >
                  <Heart class="w-5 h-5 mr-1.5" :class="{ 'fill-red-600 text-red-600': isFollowing }" />
                  {{ isFollowing ? '已收藏' : '收藏' }}
                </button>

                <button class="p-2.5 text-gray-500 hover:bg-gray-100 rounded-full transition-colors" title="分享">
                  <Share2 class="w-5 h-5" />
                </button>
              </div>
            </div>

          </div>
        </div>
      </div>

      <!-- 2. 下半部分：Tabs 和 内容区 -->
      <div class="px-8 mt-6 max-w-7xl mx-auto w-full">

        <!-- Tabs -->
        <div class="flex items-center space-x-8 border-b border-gray-200 mb-6">
          <button
              v-for="tab in [{ key: 'hotTracks', label: '热门歌曲' }, { key: 'albums', label: '专辑' }]"
              :key="tab.key"
              @click="activeTab = tab.key"
              class="pb-3 text-sm font-semibold tracking-wide transition-colors relative"
              :class="activeTab === tab.key ? 'text-red-600' : 'text-gray-500 hover:text-gray-800'"
          >
            {{ tab.label }}
            <!-- 底部选中高亮条 -->
            <span
                v-if="activeTab === tab.key"
                class="absolute bottom-0 left-0 w-full h-0.5 bg-red-600 rounded-t-full"
            ></span>
          </button>
        </div>

        <!-- 内容展示 -->
        <div class="min-h-[400px]">

          <!-- Tab 1: 热门歌曲列表 -->
          <div v-if="activeTab === 'hotTracks'" class="animate-fade-in">
            <TrackList
                :tracks="artistData.hotTracks"
                :show-header="true"
                :current-track-id="playerStore.currentTrack?.id"
                @play-track="handlePlayTrack"
            />
          </div>

          <!-- Tab 2: 专辑网格 -->
          <div v-else-if="activeTab === 'albums'" class="animate-fade-in">
            <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6">
              <MusicCard
                  v-for="album in artistData.albums"
                  :key="album.id"
                  v-bind="album"
                  @click="handleAlbumClick"
                  @play="handlePlayAlbum"
              />
            </div>
          </div>

        </div>

      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Play, Heart, Share2, Disc, Mic2, Users } from 'lucide-vue-next';
import { fetchAlbumDetail, fetchArtistDetail as fetchArtistDetailApi } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';

// 引入子组件
import TrackList from '@/components/music/TrackList.vue';
import MusicCard from '@/components/music/MusicCard.vue';

// 路由与状态
const route = useRoute();
const router = useRouter();
const playerStore = useMusicPlayerStore();

// 响应式数据
const loading = ref(true);
const artistData = ref(null);
const activeTab = ref('hotTracks'); // 'hotTracks' | 'albums'
const isFollowing = ref(false); // 模拟关注状态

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

const mapAlbumCard = (album) => ({
  id: album.id,
  title: album.title,
  description: [album.artistName, album.releaseDate].filter(Boolean).join(' • '),
  coverUrl: toAbsoluteUrl(album.coverUrl),
  type: 'album'
});

const DEFAULT_ARTIST_COVER = '/cover/demo.jpg'

const fetchArtistDetail = async (id) => {
  loading.value = true;
  try {
    const response = await fetchArtistDetailApi(id);
    const data = response?.data ?? response;
    const hotTracks = (data?.hotTracks || []).map(mapTrack);

    // 对专辑列表做前端去重，避免后端多种关联查询导致的重复专辑展示
    const rawAlbums = Array.isArray(data?.albums) ? data.albums : [];
    const albumMap = new Map();
    rawAlbums.forEach((album) => {
      const mapped = mapAlbumCard(album);
      const key = mapped.id != null
        ? String(mapped.id)
        : `${mapped.title || ''}|${mapped.coverUrl || ''}|${mapped.description || ''}`;
      if (!albumMap.has(key)) {
        albumMap.set(key, mapped);
      }
    });
    const albums = Array.from(albumMap.values());
    artistData.value = {
      artist: {
        id: data?.artist?.id,
        name: data?.artist?.name,
        avatarUrl: toAbsoluteUrl(data?.artist?.avatarUrl) || toAbsoluteUrl(DEFAULT_ARTIST_COVER),
        bannerUrl: toAbsoluteUrl(data?.artist?.bannerUrl || data?.artist?.avatarUrl || DEFAULT_ARTIST_COVER),
        description: data?.artist?.description,
        birthDate: data?.artist?.birthDate,
        nationality: data?.artist?.nationality,
        type: data?.artist?.type,
        stats: {
          songs: hotTracks.length,
          albums: albums.length,
          fans: data?.artist?.fans || '—'
        }
      },
      hotTracks,
      albums
    };
  } catch (error) {
    artistData.value = null;
  } finally {
    loading.value = false;
  }
};

// 监听路由变化重新获取数据 (防止同路由参数变化不刷新)
watch(() => route.params.id, (newId) => {
  if (newId) fetchArtistDetail(newId);
}, { immediate: true });


// ----------------------------------------------------------------
// 交互逻辑
// ----------------------------------------------------------------

// 播放所有热门歌曲 (替换队列)
const handlePlayHotTracks = () => {
  if (artistData.value?.hotTracks.length > 0) {
    const list = artistData.value.hotTracks;
    // 播放列表第一首，并将整个列表设为队列
    playerStore.play(list[0], list);
  }
};

// 播放单首歌曲 (点击列表)：同曲切换播放/暂停，异曲则播放该曲
const handlePlayTrack = ({ track }) => {
  const list = artistData.value?.hotTracks || [];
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

// 关注/取消关注
const toggleFollow = () => {
  isFollowing.value = !isFollowing.value;
  // TODO: 调用 API
};

// 跳转专辑详情
const handleAlbumClick = (album) => {
  router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
};

// 播放专辑 (Mock)
const handlePlayAlbum = async (albumId) => {
  try {
    const response = await fetchAlbumDetail(albumId);
    const data = response?.data ?? response;
    const tracks = (data?.tracks || []).map(mapTrack);
    if (tracks.length) {
      playerStore.play(tracks[0], tracks);
    }
  } catch (error) {
    // ignore
  }
};

</script>

<style scoped>
.animate-fade-in {
  animation: fadeIn 0.3s ease-out forwards;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
