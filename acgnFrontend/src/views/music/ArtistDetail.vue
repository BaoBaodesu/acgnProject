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
import { ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { Play, Heart, Share2, Disc, Mic2, Users } from 'lucide-vue-next';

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

// ----------------------------------------------------------------
// Mock Data Fetching
// ----------------------------------------------------------------

const fetchArtistDetail = async (id) => {
  loading.value = true;
  // 模拟网络延迟
  await new Promise(resolve => setTimeout(resolve, 600));

  // 模拟返回数据
  artistData.value = {
    artist: {
      id: id,
      name: 'Aimer',
      avatarUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=600&h=600&fit=crop',
      bannerUrl: 'https://images.unsplash.com/photo-1493225255756-d9584f8606e9?w=1200&h=600&fit=crop',
      description: '日本女歌手，艺名取自法语词汇"J\'aime"（我爱），意为"爱"之意。以其独特深沉的嗓音著称，为多部热门动画作品演唱主题曲。',
      stats: {
        songs: 124,
        albums: 18,
        fans: '234.5w'
      }
    },
    hotTracks: [
      { id: 101, title: 'Zankyosanka (残響散歌)', artistName: 'Aimer', albumName: 'Hoshi no Kieu Yoru ni', duration: 184, coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=100&h=100&fit=crop' },
      { id: 102, title: 'Brave Shine', artistName: 'Aimer', albumName: 'Dawn', duration: 232, coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=100&h=100&fit=crop' },
      { id: 103, title: 'Kataomoi (カタオモイ)', artistName: 'Aimer', albumName: 'daydream', duration: 207, coverUrl: 'https://images.unsplash.com/photo-1496293455970-f8581aae0e3c?w=100&h=100&fit=crop' },
      { id: 104, title: 'Ref:rain', artistName: 'Aimer', albumName: 'Penny Rain', duration: 288, coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=100&h=100&fit=crop' },
      { id: 105, title: 'Deep down', artistName: 'Aimer', albumName: 'Deep down', duration: 245, coverUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=100&h=100&fit=crop' }
    ],
    albums: [
      { id: 201, title: 'Walpurgis', description: '2021 • 专辑', coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=300&h=300&fit=crop', type: 'album' },
      { id: 202, title: 'Sun Dance', description: '2019 • 专辑', coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=300&h=300&fit=crop', type: 'album' },
      { id: 203, title: 'Penny Rain', description: '2019 • 专辑', coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=300&h=300&fit=crop', type: 'album' },
      { id: 204, title: 'daydream', description: '2016 • 专辑', coverUrl: 'https://images.unsplash.com/photo-1619983081563-430f63602796?w=300&h=300&fit=crop', type: 'album' }
    ]
  };

  loading.value = false;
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

// 播放单首歌曲 (点击列表)
const handlePlayTrack = ({ track }) => {
  // 播放选中的歌曲，并将当前热门歌曲列表设为队列上下文
  // 这样播放完这首可以自动播放下一首
  playerStore.play(track, artistData.value.hotTracks);
};

// 关注/取消关注
const toggleFollow = () => {
  isFollowing.value = !isFollowing.value;
  // TODO: 调用 API
};

// 跳转专辑详情
const handleAlbumClick = (album) => {
  router.push({ name: 'album-detail', params: { id: album.id } });
};

// 播放专辑 (Mock)
const handlePlayAlbum = (albumId) => {
  console.log('Play all songs in album:', albumId);
  // TODO: fetch album tracks -> playerStore.play(tracks[0], tracks)
};

// 格式化数字 (例如 12000 -> 1.2w)
const formatNumber = (num) => {
  return num; // 简单返回，实际可做 K/M 转换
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
