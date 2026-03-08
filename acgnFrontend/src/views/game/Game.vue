<template>
  <div
      class="flex h-screen w-full bg-gradient-to-br from-slate-50 via-white to-slate-100 overflow-hidden text-slate-900 font-sans"
  >
    <!-- 左侧：游戏侧边栏 -->
    <div class="flex-shrink-0 h-full z-20">
      <GameSidebar
          @search="handleSearch"
          @navigate="handleNavigate"
      />
    </div>

    <!-- 右侧：内容区域 -->
    <div class="flex flex-col flex-1 min-w-0 bg-white/50 backdrop-blur">
      <!-- 顶部条：可后面做成根据路由变化的标题 -->
      <div
          class="flex-shrink-0 z-30 border-b border-white/60 bg-white/85 backdrop-blur-xl shadow-sm"
      >
        <div class="h-12 flex items-center px-6">
          <h1 class="text-sm font-semibold text-slate-700">
            游戏中心
          </h1>
        </div>
      </div>

      <!-- 中间主内容：子路由渲染 -->
      <div class="flex flex-1 overflow-hidden relative">
        <main
            id="game-main-scroll"
            class="flex-1 h-full overflow-y-auto scroll-smooth bg-white/60 backdrop-blur"
        >
          <div class="max-w-7xl mx-auto px-6 lg:px-8 2xl:px-10 py-6">
            <router-view v-slot="{ Component }">
              <transition name="fade" mode="out-in">
                <component :is="Component" />
              </transition>
            </router-view>
          </div>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter, useRoute } from 'vue-router';
import GameSidebar from '@/components/game/GameSidebar.vue';

const router = useRouter();
const route = useRoute();

/**
 * 处理侧边栏搜索
 */
const handleSearch = (keyword: string) => {
  const k = keyword.trim();
  if (!k) return;
  router.push({
    path: '/game/list',
    query: { keyword: k },
  });
};

/**
 * 处理侧边栏导航
 * target 可以是 path 字符串，或者 route 对象
 */
const handleNavigate = (target: string | { name?: string; path?: string }) => {
  if (typeof target === 'string') {
    if (target === route.path) return; // 避免重复导航
    router.push(target);
  } else {
    if (target.name && target.name === route.name) return;
    router.push(target);
  }
};
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
