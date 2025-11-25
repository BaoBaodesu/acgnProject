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

          <div v-else-if="searchResult.tracks.length === 0 && (searchResult.playlists.length > 0 || searchResult.artists.length > 0)" class="text-gray-400 text-sm italic py-4">
            没有找到相关歌曲
          </div>

          <!-- 2. 歌单 / 专辑结果 -->
          <section v-if="searchResult.playlists.length > 0">
            <div class="flex items-end justify-between mb-4 border-b border-gray-100 pb-2">
              <h2 class="text-xl font-bold text-gray-900 flex items-center">
                <Disc class="w-5 h-5 mr-2 text-red-500" />
                歌单与专辑
              </h2>
            </div>

            <div class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-6">
              <MusicCard
                  v-for="item in searchResult.playlists"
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
import { ref, watch, onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { ChevronRight, SearchX, Music2, Disc, User } from 'lucide-vue-next';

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
  artists: []
});

// 计算是否有结果
const hasAnyResult = computed(() => {
  if (!searchResult.value) return false;
  const { tracks, playlists, artists } = searchResult.value;
  return tracks.length > 0 || playlists.length > 0 || artists.length > 0;
});

// ----------------------------------------------------------------
// Mock Search API
// ----------------------------------------------------------------

const searchMusic = async (kw) => {
  loading.value = true;
  hasSearched.value = true;

  // 模拟网络延迟
  await new Promise(resolve => setTimeout(resolve, 600));

  // 简单模拟：如果关键词为空，返回空；否则返回一些假数据
  // 在实际项目中，这里会根据 kw 调用后端 API
  if (!kw.trim()) {
    searchResult.value = { tracks: [], playlists: [], artists: [] };
    loading.value = false;
    return;
  }

  // 构造模拟数据
  // 这里为了演示，无论搜什么都返回一些数据，除非搜 "empty"
  if (kw.toLowerCase() === 'empty') {
    searchResult.value = { tracks: [], playlists: [], artists: [] };
  } else {
    searchResult.value = {
      tracks: [
        { id: 's-1', title: `${kw} - Live Version`, artistName: 'Radwimps', albumName: 'Human Bloom', duration: 245, coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=100&h=100&fit=crop' },
        { id: 's-2', title: `The Song of ${kw}`, artistName: 'Aimer', albumName: 'Walpurgis', duration: 210, coverUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=100&h=100&fit=crop' },
        { id: 's-3', title: `Loving ${kw}`, artistName: 'Taylor Swift', albumName: 'Lover', duration: 195, coverUrl: 'https://images.unsplash.com/photo-1496293455970-f8581aae0e3c?w=100&h=100&fit=crop' },
        { id: 's-4', title: `${kw} (Remix)`, artistName: 'Zedd', albumName: 'Stay', duration: 188, coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=100&h=100&fit=crop' },
        { id: 's-5', title: 'Intro', artistName: 'The xx', albumName: 'xx', duration: 128, coverUrl: 'https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=100&h=100&fit=crop' },
      ],
      playlists: [
        { id: 'pl-1', title: `${kw} 精选集`, description: '最懂你的歌单', coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=300&h=300&fit=crop', type: 'playlist' },
        { id: 'pl-2', title: `${kw} 2024 新曲`, description: '每周五更新', coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=300&h=300&fit=crop', type: 'playlist' },
        { id: 'al-1', title: `Album: ${kw}`, description: 'Aimer • 2022', coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=300&h=300&fit=crop', type: 'album' },
      ],
      artists: [
        { id: 'ar-1', name: `DJ ${kw}`, description: '知名制作人', avatarUrl: 'https://images.unsplash.com/photo-1520333789090-1afc82db536a?w=300&h=300&fit=crop' },
        { id: 'ar-2', name: `${kw} Band`, description: '摇滚乐队', avatarUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=300&h=300&fit=crop' },
        { id: 'ar-3', name: 'MC Happy', description: '说唱歌手', avatarUrl: null },
      ]
    };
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
    searchResult.value = { tracks: [], playlists: [], artists: [] };
    hasSearched.value = false;
  }
}, { immediate: true });

// 播放歌曲
const handlePlayTrack = ({ track }) => {
  playerStore.play(track, searchResult.value.tracks);
};

// 跳转歌单/专辑
const handlePlaylistClick = (item) => {
  if (item.type === 'album') {
    router.push({ name: 'album-detail', params: { id: item.id } });
  } else {
    router.push({ name: 'playlist-detail', params: { id: item.id } });
  }
};

// 播放歌单/专辑 (Mock)
const handlePlaylistPlay = (item) => {
  playerStore.play({
    id: `mock-search-${item.id}`,
    title: `Intro: ${item.title}`,
    artistName: 'Various Artists',
    albumName: item.title,
    coverUrl: item.coverUrl,
    duration: 180
  });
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
