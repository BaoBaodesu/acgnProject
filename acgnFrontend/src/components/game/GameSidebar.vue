<template>
  <aside
      class="flex h-full flex-col border-r border-gray-200 bg-white shadow-sm transition-all duration-300"
      :class="isSidebarCollapsed ? 'w-16' : 'w-56'"
  >
    <!-- 顶部：LOGO + 折叠按钮 + 搜索框 -->
    <div class="border-b border-gray-100 px-2 pt-3 pb-2">
      <div
          class="flex h-10 items-center"
          :class="isSidebarCollapsed ? 'justify-center' : 'justify-between'"
      >
        <router-link
            to="/"
            class="flex items-center gap-2 rounded-xl px-2 py-1 hover:bg-gray-50"
        >
          <div
              class="flex h-8 w-8 items-center justify-center rounded-full bg-red-600 text-xs font-black text-white"
          >
            A
          </div>
          <span
              v-if="!isSidebarCollapsed"
              class="text-sm font-bold text-gray-800"
          >
            ACGN Station
          </span>
        </router-link>

        <!-- 展开状态下显示折叠按钮 -->
        <button
            v-if="!isSidebarCollapsed"
            type="button"
            class="flex h-8 w-8 items-center justify-center rounded-full text-gray-500 hover:bg-gray-100"
            @click="toggleSidebar"
        >
          <Bars3Icon v-if="isSidebarCollapsed" class="h-5 w-5" />
          <ChevronLeftIcon v-else class="h-5 w-5" />
        </button>
      </div>

      <!-- 折叠状态下，单独居中显示展开按钮，避免超出侧边栏宽度 -->
      <button
          v-if="isSidebarCollapsed"
          type="button"
          class="mt-2 flex h-8 w-8 items-center justify-center rounded-full text-gray-500 hover:bg-gray-100 mx-auto"
          @click="toggleSidebar"
      >
        <Bars3Icon class="h-5 w-5" />
      </button>

      <!-- 搜索框：靠上 -->
      <div class="mt-3">
        <!-- 展开状态：完整输入框 -->
        <div v-if="!isSidebarCollapsed" class="relative w-full">
          <input
              v-model="keyword"
              type="text"
              placeholder="搜索游戏..."
              class="w-full rounded-full border border-slate-100 bg-slate-50 py-1.5 pl-4 pr-9 text-sm text-slate-700 placeholder-slate-400 focus:border-red-500/70 focus:outline-none focus:ring-2 focus:ring-red-500/70"
              @keyup.enter="handleSearch"
          />
          <button
              type="button"
              class="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-red-500"
              @click="handleSearch"
          >
            <SearchIcon class="h-4 w-4" />
          </button>
        </div>

        <!-- 折叠状态：只显示图标按钮 -->
        <button
            v-else
            type="button"
            class="mx-auto flex h-9 w-9 items-center justify-center rounded-full bg-slate-50 text-gray-500 hover:bg-slate-100 hover:text-red-500"
            @click.stop="handleSearch"
        >
          <SearchIcon class="h-5 w-5" />
        </button>
      </div>
    </div>

    <!-- 中间：导航菜单 -->
    <nav class="mt-3 flex-1 space-y-1 px-2">
      <button
          v-for="item in sideNavItems"
          :key="item.key"
          type="button"
          @click="handleSideNavClick(item)"
          class="group flex w-full items-center rounded-xl px-3 py-2 text-sm font-medium transition-colors"
          :class="[
          isActive(item)
            ? 'bg-gray-900 text-white hover:bg-gray-900'
            : 'text-gray-600 hover:bg-gray-100 hover:text-gray-900',
          isSidebarCollapsed ? 'justify-center' : 'justify-start gap-3'
        ]"
      >
        <component :is="item.icon" class="h-5 w-5" />
        <span v-if="!isSidebarCollapsed">
          {{ item.label }}
        </span>
      </button>
    </nav>
  </aside>
</template>

<script setup lang="ts">
import { ref, type Component } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  MagnifyingGlassIcon as SearchIcon,
  ChevronLeftIcon,
} from '@heroicons/vue/24/solid';
import {
  HomeIcon,
  Squares2X2Icon,
  NewspaperIcon,
  RectangleGroupIcon,
  BookmarkSquareIcon,
  Bars3Icon,
} from '@heroicons/vue/24/outline';

interface SideNavItem {
  key: string;
  label: string;
  route: string;
  icon: Component;
}

const route = useRoute();
const router = useRouter();

// 折叠状态
const isSidebarCollapsed = ref(false);
const toggleSidebar = () => {
  isSidebarCollapsed.value = !isSidebarCollapsed.value;
};

// 搜索关键字
const keyword = ref('');

// 侧边栏导航项
const sideNavItems: SideNavItem[] = [
  { key: 'home', label: '游戏中心', route: '/game', icon: HomeIcon },
  { key: 'all', label: '全部游戏', route: '/game/list', icon: Squares2X2Icon },
  { key: 'news', label: '新闻', route: '/game/news', icon: NewspaperIcon },
  {
    key: 'library',
    label: '我的游戏库',
    route: '/game/my-library',
    icon: BookmarkSquareIcon,
  },
];

// 搜索：直接跳到游戏列表页
const handleSearch = () => {
  const kw = keyword.value.trim();
  if (!kw) return;
  router.push({
    path: '/game/list',
    query: { keyword: kw },
  });
};

// 导航点击：直接路由跳转
const handleSideNavClick = (item: SideNavItem) => {
  if (isActive(item)) return; // 已在当前路由就不重复跳
  router.push(item.route);
};

// 当前路由高亮逻辑
const isActive = (item: SideNavItem) => {
  const path = route.path;

  if (item.route === '/game') {
    return path === '/game';
  }
  if (item.route === '/game/list') {
    return path.startsWith('/game/list');
  }
  if (item.route === '/game/news') {
    return path.startsWith('/game/news');
  }
  if (item.route === '/game/my-library') {  // 这里也要对应修改
    return path.startsWith('/game/my-library');
  }
  return false;
};

</script>
