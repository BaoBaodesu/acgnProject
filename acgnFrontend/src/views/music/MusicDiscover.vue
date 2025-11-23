<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { ChevronRight, Play } from 'lucide-vue-next';

// 引入组件
import MusicSectionRow from '@/components/music/MusicSectionRow.vue';
import ArtistCard from '@/components/music/ArtistCard.vue';

const router = useRouter();
const playerStore = useMusicPlayerStore();

// 状态
const loading = ref(true);
const discoverData = ref(null);

// ----------------------------------------------------------------
// Mock Data
// ----------------------------------------------------------------

const getDiscoverData = async () => {
  loading.value = true;
  await new Promise(resolve => setTimeout(resolve, 800)); // 模拟延迟

  discoverData.value = {
    // 1. 新歌速递 (Tracks)
    newTracks: [
      { id: 101, title: 'Ditto', artistName: 'NewJeans', albumName: 'OMG', duration: 186, coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=300&h=300&fit=crop' },
      { id: 102, title: 'Flower', artistName: 'Jisoo', albumName: 'ME', duration: 173, coverUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=300&h=300&fit=crop' },
      { id: 103, title: 'Seven', artistName: 'Jung Kook', albumName: 'Seven', duration: 184, coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=300&h=300&fit=crop' },
      { id: 104, title: 'Super Shy', artistName: 'NewJeans', albumName: 'Get Up', duration: 154, coverUrl: 'https://images.unsplash.com/photo-1493225255756-d9584f8606e9?w=300&h=300&fit=crop' },
      { id: 105, title: 'Cupid', artistName: 'Fifty Fifty', albumName: 'The Beginning', duration: 174, coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=300&h=300&fit=crop' },
      { id: 106, title: 'I AM', artistName: 'IVE', albumName: 'I\'ve IVE', duration: 183, coverUrl: 'https://images.unsplash.com/photo-1496293455970-f8581aae0e3c?w=300&h=300&fit=crop' },
    ],
    // 2. 排行榜 (Playlists)
    topCharts: [
      { id: 'c1', title: '全球 Top 100', description: '每日更新', coverUrl: 'https://images.unsplash.com/photo-1459749411177-287ce3276916?w=300&h=300&fit=crop', type: 'playlist', badge: 'Hot' },
      { id: 'c2', title: 'ACG 热门榜', description: '最燃二次元', coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=300&h=300&fit=crop', type: 'playlist', badge: 'ACG' },
      { id: 'c3', title: 'Viral 50', description: '社交网络热歌', coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=300&h=300&fit=crop', type: 'playlist' },
      { id: 'c4', title: 'Billboard Hot 100', description: '权威榜单', coverUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=300&h=300&fit=crop', type: 'playlist' },
    ],
    // 3. 热门歌单 (Playlists)
    hotPlaylists: [
      { id: 'p1', title: '咖啡厅氛围', description: '轻松爵士', coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=300&h=300&fit=crop', type: 'playlist' },
      { id: 'p2', title: '程序员必备', description: '无歌词 Coding', coverUrl: 'https://images.unsplash.com/photo-1516280440614-6697288d5d38?w=300&h=300&fit=crop', type: 'playlist' },
      { id: 'p3', title: '健身动力', description: '高BPM', coverUrl: 'https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=300&h=300&fit=crop', type: 'playlist' },
      { id: 'p4', title: '深夜电台', description: 'Emo 时刻', coverUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=300&h=300&fit=crop', type: 'playlist' },
    ],
    // 4. 推荐艺人 (Artists)
    recommendArtists: [
      { id: 301, name: 'YOASOBI', description: '将小说音乐化的组合', avatarUrl: 'https://images.unsplash.com/photo-1619983081563-430f63602796?w=300&h=300&fit=crop' },
      { id: 302, name: 'Taylor Swift', description: '全球流行天后', avatarUrl: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300&h=300&fit=crop' },
      { id: 303, name: '周杰伦', description: '华语流行天王', avatarUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=300&h=300&fit=crop' }, // 复用一下图片
      { id: 304, name: 'Eminem', description: 'Rap God', avatarUrl: 'https://images.unsplash.com/photo-1520333789090-1afc82db536a?w=300&h=300&fit=crop' },
      { id: 305, name: 'Radwimps', description: '新海诚御用', avatarUrl: null }, // 测试无头像
    ]
  };

  loading.value = false;
};

onMounted(() => {
  getDiscoverData();
});

// ----------------------------------------------------------------
// 交互处理
// ----------------------------------------------------------------

// 通用：查看更多
const handleViewMore = (title) => {
  console.log(`View more: ${title} - TODO: Navigate to category page`);
};

// 1. 新歌点击播放
const handlePlayNewTrack = (track) => {
  // 播放当前点击歌曲，并将“新歌速递”列表设为队列
  playerStore.play(track, discoverData.value.newTracks);
};

// 2/3. 歌单/排行榜点击跳转
const handlePlaylistClick = (item) => {
  router.push({ name: 'playlist-detail', params: { id: item.id } });
};

// 2/3. 歌单快速播放
const handlePlaylistPlay = (item) => {
  console.log('Quick play playlist:', item.title);
  // Mock Play
  playerStore.play({
    id: `mock-pl-${item.id}`,
    title: `Intro: ${item.title}`,
    artistName: 'Various Artists',
    albumName: item.title,
    coverUrl: item.coverUrl,
    duration: 180
  });
};

// 4. 艺人点击跳转
const handleArtistClick = (artist) => {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
};

</script>

<template>
  <div class="w-full min-h-full pb-20 bg-white">

    <!-- Header -->
    <div class="px-8 pt-8 pb-4 border-b border-gray-100/50 sticky top-0 bg-white/95 backdrop-blur z-10">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">发现</h1>
    </div>

    <div v-if="loading" class="flex justify-center items-center h-80">
      <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
    </div>

    <div v-else-if="discoverData" class="space-y-4">

      <!-- 区块 1: 新歌速递 (Track Cards) -->
      <!-- 由于 MusicSectionRow 主要适配 MusicCard，这里手动实现横向滚动以适配歌曲展示 -->
      <section class="flex flex-col py-6 border-b border-gray-100/50">
        <div class="flex items-end justify-between px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">新歌速递</h2>
          <button @click="handleViewMore('新歌速递')" class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors">
            查看全部 <ChevronRight class="w-4 h-4 ml-0.5" />
          </button>
        </div>

        <div class="flex overflow-x-auto overflow-y-hidden px-8 pb-4 space-x-4 scrollbar-hide snap-x snap-mandatory">
          <div
              v-for="track in discoverData.newTracks"
              :key="track.id"
              class="flex-shrink-0 w-64 snap-start group cursor-pointer"
              @click="handlePlayNewTrack(track)"
          >
            <!-- 封面图 + 播放按钮 -->
            <div class="relative aspect-video w-full mb-2 overflow-hidden rounded-lg bg-gray-200">
              <img :src="track.coverUrl" class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105" />
              <div class="absolute inset-0 bg-black/10 group-hover:bg-black/20 transition-colors"></div>
              <div class="absolute bottom-2 right-2 w-8 h-8 bg-red-600 text-white rounded-full flex items-center justify-center opacity-0 translate-y-2 group-hover:opacity-100 group-hover:translate-y-0 transition-all shadow-lg">
                <Play class="w-4 h-4 fill-current ml-0.5" />
              </div>
            </div>
            <!-- 信息 -->
            <div>
              <h3 class="text-sm font-bold text-gray-900 truncate group-hover:text-red-600 transition-colors">{{ track.title }}</h3>
              <p class="text-xs text-gray-500 truncate">{{ track.artistName }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 区块 2: 排行榜 (使用 MusicSectionRow) -->
      <MusicSectionRow
          title="排行榜"
          subtitle="全球热榜实时更新"
          :items="discoverData.topCharts"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <!-- 区块 3: 热门歌单 (使用 MusicSectionRow) -->
      <MusicSectionRow
          title="热门歌单"
          subtitle="编辑精选 mood playlist"
          :items="discoverData.hotPlaylists"
          @card-click="handlePlaylistClick"
          @play-item="handlePlaylistPlay"
      />

      <!-- 区块 4: 推荐艺人 (Artist Cards) -->
      <!-- 手动实现横向滚动以适配 ArtistCard -->
      <section class="flex flex-col py-6">
        <div class="flex items-end justify-between px-8 mb-5">
          <h2 class="text-xl font-bold text-gray-900 tracking-tight">推荐艺人</h2>
          <button @click="handleViewMore('推荐艺人')" class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors">
            查看全部 <ChevronRight class="w-4 h-4 ml-0.5" />
          </button>
        </div>

        <div class="flex overflow-x-auto overflow-y-hidden px-8 pb-8 space-x-6 scrollbar-hide snap-x snap-mandatory">
          <ArtistCard
              v-for="artist in discoverData.recommendArtists"
              :key="artist.id"
              :artist="artist"
              class="flex-shrink-0 snap-start"
              @click="handleArtistClick"
          />
        </div>
      </section>

    </div>
  </div>
</template>

<style scoped>
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>