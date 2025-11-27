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
          title="你可能喜欢的艺人"
          :items="recommendedArtists"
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

const router = useRouter();
const playerStore = useMusicPlayerStore();

const fallbackRecent = ref([]);

// ----------------------------------------------------------------
// Mock Data (模拟数据)
// ----------------------------------------------------------------

// 最近播放空状态时的模拟数据
const mockRecentPlays = [
  {
    id: 'recent-1',
    title: 'Shinunoga E-Wa',
    description: 'Fujii Kaze • HELP EVER HURT NEVER',
    coverUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=300&h=300&fit=crop',
    type: 'track'
  },
  {
    id: 'recent-2',
    title: '梦灯笼',
    description: 'RADWIMPS • 君の名は。',
    coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=300&h=300&fit=crop',
    type: 'track'
  },
  {
    id: 'recent-3',
    title: 'Brave Shine',
    description: 'Aimer • Brave Shine',
    coverUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=300&h=300&fit=crop',
    type: 'track'
  },
  {
    id: 'recent-4',
    title: '打上花火',
    description: 'DAOKO × 米津玄師 • 单曲',
    coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=300&h=300&fit=crop',
    type: 'track'
  }
];

// 1. 专属推荐
const recommendedPlaylists = [
  {
    id: 101,
    title: '二次元燃曲精选',
    description: '燃烧你的中二之魂！',
    coverUrl: 'https://images.unsplash.com/photo-1532012197267-da84d127e765?w=300&h=300&fit=crop',
    type: 'playlist',
    badge: '精选',
    ratio: '4:5'
  },
  {
    id: 102,
    title: 'City Pop 霓虹夜行',
    description: '80年代的浪漫都市传说',
    coverUrl: 'https://images.unsplash.com/photo-1493225255756-d9584f8606e9?w=300&h=300&fit=crop',
    type: 'playlist',
    ratio: '4:5'
  },
  {
    id: 103,
    title: 'Lo-Fi 学习时光',
    description: '专注、放松、写代码',
    coverUrl: 'https://images.unsplash.com/photo-1516280440614-6697288d5d38?w=300&h=300&fit=crop',
    type: 'playlist',
    ratio: '4:5'
  },
  {
    id: 104,
    title: '周杰伦全集',
    description: '华语乐坛的青春记忆',
    coverUrl: 'https://images.unsplash.com/photo-1621360841012-3f6f252b06a7?w=300&h=300&fit=crop',
    type: 'playlist',
    ratio: '4:5'
  },
  {
    id: 105,
    title: '睡眠辅助',
    description: '伴你入眠的轻柔旋律',
    coverUrl: 'https://images.unsplash.com/photo-1519834785169-98be25ec3f84?w=300&h=300&fit=crop',
    type: 'playlist',
    ratio: '4:5'
  }
];

// 2. 最新发行
const newReleases = [
  {
    id: 201,
    title: 'Unforgiven',
    description: 'LE SSERAFIM • 2023',
    coverUrl: 'https://images.unsplash.com/photo-1614613535308-eb5fbd3d2c17?w=300&h=300&fit=crop',
    type: 'album',
    badge: 'New'
  },
  {
    id: 202,
    title: 'アイドル',
    description: 'YOASOBI • 单曲',
    coverUrl: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=300&h=300&fit=crop',
    type: 'album'
  },
  {
    id: 203,
    title: 'Midnights',
    description: 'Taylor Swift',
    coverUrl: 'https://images.unsplash.com/photo-1496293455970-f8581aae0e3c?w=300&h=300&fit=crop',
    type: 'album'
  },
  {
    id: 204,
    title: 'Suzume',
    description: 'RADWIMPS',
    coverUrl: 'https://images.unsplash.com/photo-1507838153414-b4b713384ebd?w=300&h=300&fit=crop',
    type: 'album'
  }
];

// 3. 推荐艺人
const recommendedArtists = [
  {
    id: 301,
    title: 'Aimer',
    description: '艺人',
    coverUrl: 'https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=300&h=300&fit=crop',
    type: 'artist'
  },
  {
    id: 302,
    title: 'Kenshi Yonezu',
    description: '艺人',
    coverUrl: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=300&h=300&fit=crop',
    type: 'artist'
  },
  {
    id: 303,
    title: 'LiSA',
    description: '艺人',
    coverUrl: 'https://images.unsplash.com/photo-1459749411177-287ce3276916?w=300&h=300&fit=crop',
    type: 'artist'
  }
];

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

// ----------------------------------------------------------------
// 交互逻辑
// ----------------------------------------------------------------

onMounted(() => {
  if (!playerStore.history.length) {
    setTimeout(() => {
      // TODO: 替换为从后端获取最近播放记录的接口调用
      fallbackRecent.value = mockRecentPlays;
    }, 500);
  }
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
      router.push({ name: 'album-detail', params: { id: item.id } });
      break;
    default:
      console.warn('Unknown item type:', item.type);
  }
};

// 处理卡片播放按钮点击 -> 直接播放
const handlePlayItem = (item) => {
  console.log('Quick play:', item.title);

  // 模拟：构造一个临时的 track 放入播放器
  // 实际场景通常是 fetch 这个歌单的所有歌曲然后 play(list)
  const mockTrack = {
    id: 'mock-' + Date.now(),
    title: `Intro from ${item.title}`,
    artistName: 'ACGN Artist',
    albumName: item.title,
    coverUrl: item.coverUrl,
    duration: 240,
    audioUrl: '' // 暂时留空
  };

  playerStore.play(mockTrack);
};

</script>
