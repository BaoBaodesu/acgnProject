<template>
  <div
      class="min-h-screen bg-gray-50 pb-12 pt-4"
      :class="themeClass"
  >
    <div class="container mx-auto px-4 md:px-6">
      <!-- 1. HERO 区 -->
      <div
          v-if="platformDetail && !loading"
          class="mb-10 overflow-hidden rounded-2xl p-8 shadow-2xl theme-bg-gradient theme-text-primary"
      >
        <div class="flex flex-col items-center justify-between md:flex-row">
          <!-- 左侧 Logo & Info -->
          <div class="mb-6 flex flex-col items-center text-center md:mb-0 md:items-start md:text-left">
            <img
                :src="platformDetail.logoUrl"
                :alt="platformDetail.name"
                class="mb-4 h-16 w-auto drop-shadow-lg"
            />
            <h1 class="text-4xl font-extrabold">
              {{ platformDetail.name }} 专页
            </h1>
            <p class="mt-2 max-w-lg text-lg text-white/90 line-clamp-3">
              {{ platformDetail.description }}
            </p>
          </div>

          <!-- 右侧装饰：平台名称首字母 -->
          <div class="text-8xl opacity-30 drop-shadow-xl md:text-9xl">
            {{ platformDetail.name.charAt(0).toUpperCase() }}
          </div>
        </div>
      </div>

      <!-- 平台信息加载失败兜底 -->
      <div
          v-else-if="!loading && !platformDetail"
          class="mb-10 rounded-2xl bg-white p-8 text-center shadow-sm"
      >
        <h1 class="text-2xl font-bold text-gray-900">
          平台信息加载失败
        </h1>
        <p class="mt-2 text-sm text-gray-500">
          可能是平台代码无效，或暂时无法获取平台详情。
        </p>
      </div>

      <!-- 2. 子导航 Tab -->
      <div class="mb-8 overflow-x-auto">
        <nav
            class="flex space-x-2 border-b-2 border-gray-200"
            aria-label="平台分类筛选"
        >
          <button
              v-for="tab in TABS"
              :key="tab.value"
              type="button"
              @click="handleTabChange(tab.value)"
              class="flex items-center gap-1 border-b-4 px-4 py-3 text-sm font-bold transition-all duration-200"
              :class="[
              activeTab === tab.value
                ? 'theme-tab-active-border theme-text-primary'
                : 'border-transparent text-gray-500 hover:text-gray-800'
            ]"
          >
            <component
                :is="tab.icon"
                class="h-5 w-5"
            />
            {{ tab.label }}
          </button>
        </nav>
      </div>

      <!-- 3. 主区域内容 -->

      <!-- 3a. 热门游戏横向 Section（只在“热门” Tab 下展示） -->
      <GameSection
          v-if="hotGames.length > 0 && activeTab === 'popular'"
          class="mb-8"
          title="本周热门游戏"
          :theme-style="'theme-section-title'"
          :games="hotGames"
          @game-click="goToGameDetail"
      />

      <!-- 3b. 游戏列表（标题 + 简单标签筛选） -->
      <div class="mb-4 flex items-center justify-between gap-3">
        <h2 class="text-2xl font-bold text-gray-900 theme-heading-line">
          {{ currentTabLabel }} 游戏
        </h2>

        <div class="flex items-center gap-2 text-sm">
          <span class="hidden text-gray-500 md:inline-block">标签筛选:</span>
          <select
              v-model="filters.tag"
              @change="filters.page = 1"
              class="rounded-lg border-gray-300 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-[var(--primary-color)] focus:border-[var(--primary-color)]"
          >
            <option value="all">所有标签</option>
            <option value="rpg">角色扮演 (RPG)</option>
            <option value="action">动作 (Action)</option>
          </select>
        </div>
      </div>

      <!-- 列表内容区：loading / 空 / 正常 三态分开 -->

      <!-- 加载中：骨架屏 -->
      <div
          v-if="loading"
          class="grid grid-cols-2 gap-6 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5"
      >
        <div
            v-for="n in 10"
            :key="n"
            class="aspect-[3/4] animate-pulse rounded-xl bg-gray-200"
        ></div>
      </div>

      <!-- 无数据 -->
      <div
          v-else-if="gamesList.length === 0"
          class="flex min-h-[200px] items-center justify-center rounded-xl bg-white text-gray-500 shadow-sm"
      >
        该分类下暂无游戏。
      </div>

      <!-- 有数据 -->
      <div
          v-else
          class="grid grid-cols-2 gap-6 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5"
      >
        <GameCard
            v-for="game in gamesList"
            :key="game.id"
            :game="game"
            layout="grid"
            @click="goToGameDetail"
        />
      </div>

      <!-- 分页 -->
      <div
          v-if="totalPages > 1"
          class="mt-8 flex items-center justify-center gap-2"
      >
        <button
            type="button"
            @click="handlePageChange(filters.page - 1)"
            :disabled="filters.page === 1 || loading"
            class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
        >
          上一页
        </button>

        <span class="px-2 text-sm font-medium text-gray-600">
          页码: {{ filters.page }} / {{ totalPages }}
        </span>

        <button
            type="button"
            @click="handlePageChange(filters.page + 1)"
            :disabled="filters.page === totalPages || loading"
            class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
        >
          下一页
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import GameCard from '@/components/game/GameCard.vue';
import GameSection from '@/components/game/GameSection.vue';
import gameApi from '@/api/gameApi';
import { FireIcon, StarIcon, CubeIcon } from '@heroicons/vue/24/solid';

// --- 类型定义 ---
interface GameBrief {
  id: number;
  title: string;
  coverUrl: string;
  platforms: { code: string; name: string }[];
}

interface PlatformDetail {
  code: string;
  name: string;
  logoUrl: string;
  description: string;
  themeColor: string;
}

interface GameFilter {
  page: number;
  tag: string;
}

interface GameListResponse {
  items: GameBrief[];
  total: number;
}

// --- 静态配置 ---
const TABS = [
  { label: '热门', value: 'popular', icon: FireIcon },
  { label: '新发售', value: 'new', icon: StarIcon },
  { label: '平台独占', value: 'exclusive', icon: CubeIcon },
];

// --- State Management ---
const route = useRoute();
const router = useRouter();

const platformCode = computed(() => (route.params.code as string) || '');

const platformDetail = ref<PlatformDetail | null>(null);
const loading = ref(false);
const activeTab = ref<'popular' | 'new' | 'exclusive'>('popular');

const gamesList = ref<GameBrief[]>([]);
const hotGames = ref<GameBrief[]>([]);

const filters = reactive<GameFilter>({
  page: 1,
  tag: 'all',
});

const pagination = reactive({
  total: 0,
  pageSize: 24,
});

// 当前 Tab Label，避免模板里频繁 find
const currentTabLabel = computed(() => {
  const tab = TABS.find((t) => t.value === activeTab.value);
  return tab ? tab.label : '相关';
});

// --- Data Fetching ---

const fetchPlatformData = async (code: string) => {
  if (!code) {
    platformDetail.value = null;
    return;
  }

  loading.value = true;
  platformDetail.value = null;
  gamesList.value = [];
  hotGames.value = [];
  pagination.total = 0;

  try {
    // 1. 平台详情
    const detail = await gameApi.fetchPlatformDetail(code);
    platformDetail.value = detail;

    // 2. 顶部热门游戏 Section
    hotGames.value = await gameApi.fetchPlatformGames(code, 'popular', {
      limit: 8,
    });

    // 3. 初次加载底部列表
    await fetchGameList();
  } catch (error) {
    console.error(`Failed to fetch platform data for ${code}:`, error);
    platformDetail.value = null;
  } finally {
    loading.value = false;
  }
};

const fetchGameList = async () => {
  if (!platformCode.value) return;

  try {
    loading.value = true;

    const params = {
      page: filters.page,
      pageSize: pagination.pageSize,
      tag: filters.tag !== 'all' ? filters.tag : undefined,
    };

    const listRes = (await gameApi.fetchPlatformGames(
        platformCode.value,
        activeTab.value,
        params,
    )) as GameListResponse;

    gamesList.value = listRes.items;
    pagination.total = listRes.total;

    window.scrollTo({ top: 0, behavior: 'smooth' });
  } catch (error) {
    console.error('Failed to fetch game list:', error);
    gamesList.value = [];
    pagination.total = 0;
  } finally {
    loading.value = false;
  }
};

// --- Watchers & Lifecycle ---

// 平台变化：重新拉取平台信息 + 重置 Tab / 分页
watch(
    platformCode,
    (newCode) => {
      activeTab.value = 'popular';
      filters.page = 1;
      fetchPlatformData(newCode);
    },
    { immediate: true },
);

// Tab 或筛选条件变化：刷新列表
watch(
    () => [activeTab.value, filters.page, filters.tag],
    () => {
      // 平台详情获取失败时不再重复请求
      if (!platformDetail.value) return;
      fetchGameList();
    },
);

// --- Computed ---

const totalPages = computed(() => {
  if (!pagination.pageSize) return 1;
  return Math.max(1, Math.ceil(pagination.total / pagination.pageSize));
});

// 动态主题 class
const themeClass = computed(() => {
  return platformCode.value ? `theme-${platformCode.value}` : '';
});

// --- Handlers ---

const handleTabChange = (tabValue: string) => {
  if (tabValue === activeTab.value) return;
  activeTab.value = tabValue as typeof activeTab.value;
  filters.page = 1;
};

const handlePageChange = (newPage: number) => {
  if (newPage < 1 || newPage > totalPages.value) return;
  filters.page = newPage;
};

const goToGameDetail = (id: number) => {
  router.push(`/game/${id}`);
};
</script>

<style scoped>
/* 默认主题（fallback） */
:root {
  --primary-color: #64748b; /* Slate */
  --secondary-color: #334155;
  --bg-gradient-start: #e2e8f0;
  --bg-gradient-end: #cbd5e1;
}

/* Steam */
.theme-steam {
  --primary-color: #1b2838;
  --secondary-color: #66c0f4;
  --bg-gradient-start: #324354;
  --bg-gradient-end: #1b2838;
}

/* Nintendo */
.theme-nintendo {
  --primary-color: #e60012;
  --secondary-color: #ffffff;
  --bg-gradient-start: #f87171;
  --bg-gradient-end: #e60012;
}

/* PlayStation */
.theme-ps {
  --primary-color: #003087;
  --secondary-color: #1f78ff;
  --bg-gradient-start: #1e3a8a;
  --bg-gradient-end: #003087;
}

/* Xbox */
.theme-xbox {
  --primary-color: #107c10;
  --secondary-color: #90ee90;
  --bg-gradient-start: #34d399;
  --bg-gradient-end: #107c10;
}

/* Hero 区背景渐变 */
.theme-bg-gradient {
  background: linear-gradient(
      135deg,
      var(--bg-gradient-start),
      var(--bg-gradient-end)
  );
}

/* 主要文本颜色 */
.theme-text-primary {
  color: var(--secondary-color);
}
.theme-text-primary h1 {
  color: var(--secondary-color);
}

/* Tab 激活态边框 */
.theme-tab-active-border {
  border-color: var(--primary-color) !important;
}

/* 标题左侧竖线装饰 */
.theme-heading-line {
  position: relative;
  padding-left: 1.5rem;
}
.theme-heading-line::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  height: 80%;
  width: 5px;
  border-radius: 9999px;
  background-color: var(--primary-color);
}
</style>
