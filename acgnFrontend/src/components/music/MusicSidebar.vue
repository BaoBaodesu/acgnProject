<template>
  <aside class="flex flex-col w-64 h-full bg-zinc-50/95 border-r border-gray-200/80 text-gray-700 select-none backdrop-blur-xl">

    <div class="flex items-center h-14 px-5 mt-2 mb-2">
      <div class="w-8 h-8 bg-gradient-to-br from-red-500 to-pink-600 rounded-lg flex items-center justify-center shadow-sm mr-3 text-white">
        <Music class="w-5 h-5" />
      </div>
      <h1 class="text-lg font-semibold tracking-tight text-gray-900">ACGN Music</h1>
    </div>

    <div class="flex-1 overflow-y-auto px-3 custom-scrollbar space-y-6">

      <nav>
        <ul class="space-y-0.5">
          <li
              v-for="item in mainNavItems"
              :key="item.route"
              @click="handleNavigate(item)"
              :class="[
              'flex items-center px-3 py-2 rounded-md cursor-pointer transition-colors duration-200 text-[0.95rem]',
              activeRouteName === item.route
                ? 'bg-gray-200/70 text-red-600 font-medium'
                : 'hover:bg-gray-200/40 text-gray-600'
            ]"
          >
            <component :is="item.icon" class="w-5 h-5 mr-3 stroke-[2]" />
            {{ item.name }}
          </li>
        </ul>
      </nav>

      <nav>
        <h3 class="px-3 mb-2 text-xs font-semibold text-gray-400 uppercase tracking-wider">
          资料库
        </h3>
        <ul class="space-y-0.5">
          <li
              v-for="item in libraryNavItems"
              :key="item.route"
              @click="handleNavigate(item)"
              :class="[
              'flex items-center px-3 py-2 rounded-md cursor-pointer transition-colors duration-200 text-[0.95rem]',
              activeRouteName === item.route && (!item.section || item.section === activeLibrarySection)
                ? 'bg-gray-200/70 text-red-600 font-medium'
                : 'hover:bg-gray-200/40 text-gray-600'
            ]"
          >
            <component :is="item.icon" class="w-5 h-5 mr-3 stroke-[2]" />
            {{ item.name }}
          </li>
        </ul>
      </nav>

      <div v-if="playlists && playlists.length > 0">
        <h3 class="px-3 mb-2 text-xs font-semibold text-gray-400 uppercase tracking-wider">
          播放列表
        </h3>
        <ul class="space-y-0.5 pb-4">
          <li
              v-for="list in playlists"
              :key="list.id"
              @click="handlePlaylistClick(list)"
              class="flex items-center px-3 py-2 rounded-md cursor-pointer hover:bg-gray-200/40 text-gray-600 transition-colors duration-200 text-[0.95rem] group"
          >
            <ListMusic class="w-5 h-5 mr-3 stroke-[2] text-gray-400 group-hover:text-gray-500" />
            <span class="truncate">{{ list.name }}</span>
          </li>
        </ul>
      </div>

    </div>
  </aside>
</template>

<script setup>
import {
  Home,
  Compass,
  Search,
  Clock,
  User,
  Music,
  ListMusic,
  Disc
} from 'lucide-vue-next';

// 定义 Props
const props = defineProps({
  activeRouteName: {
    type: String,
    default: ''
  },
  activeLibrarySection: {
    type: String,
    default: 'recent'
  },
  playlists: {
    type: Array,
    default: () => []
  }
});

// 定义 Emits
const emit = defineEmits(['navigate', 'select-playlist']);

// 导航菜单数据配置
const mainNavItems = [
  { name: '主页', route: 'music-home', icon: Home },
  { name: '新发现', route: 'music-discover', icon: Compass },
  { name: '搜索', route: 'music-search', icon: Search },
];

const libraryNavItems = [
  { name: '最近添加', route: 'music-library', section: 'recent', icon: Clock },
  { name: '艺人', route: 'music-library', section: 'artists', icon: User },
  { name: '专辑', route: 'music-library', section: 'albums', icon: Disc },
  { name: '歌曲', route: 'music-library', section: 'tracks', icon: Music },
];

// 处理导航点击
const handleNavigate = (item) => {
  const target = { name: item.route };
  if (item.section) {
    target.query = { section: item.section };
  }
  emit('navigate', target);
};

// 处理播放列表点击
const handlePlaylistClick = (playlist) => {
  emit('select-playlist', playlist);
};
</script>

