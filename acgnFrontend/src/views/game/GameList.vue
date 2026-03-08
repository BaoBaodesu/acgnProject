<template>
  <div class="min-h-screen bg-gray-50 pb-12 pt-4">
    <div class="container mx-auto px-4 md:px-6">

      <div class="mb-6 flex items-center justify-between">
        <h1 class="text-3xl font-extrabold text-gray-900">
          全部游戏库
          <span class="ml-2 text-sm font-medium text-gray-500">{{ totalGames }} 款游戏</span>
        </h1>
      </div>

      <div class="flex flex-col gap-8 lg:flex-row-reverse">

        <aside class="w-full shrink-0 lg:w-64">
          <div class="sticky top-20 space-y-8 rounded-xl bg-white p-5 shadow-sm ring-1 ring-gray-100">

            <div class="flex items-center justify-between border-b pb-4">
              <h3 class="font-bold text-gray-900">筛选条件</h3>
              <button
                  @click="resetFilters"
                  class="text-xs font-semibold text-red-600 hover:underline"
              >
                清空筛选
              </button>
            </div>

            <div>
              <h4 class="mb-3 text-sm font-bold text-gray-900">游戏平台</h4>
              <div class="space-y-2">
                <label
                    v-for="p in platforms"
                    :key="p.code"
                    class="flex items-center gap-2 text-sm text-gray-600 hover:text-gray-900"
                >
                  <input
                      type="checkbox"
                      :value="p.code"
                      v-model="filters.platform"
                      @change="handleFilterChange"
                      class="h-4 w-4 rounded border-gray-300 text-red-600 focus:ring-red-500"
                  >
                  <span>{{ p.name }}</span>
                </label>
              </div>
            </div>

            <div>
              <h4 class="mb-3 text-sm font-bold text-gray-900">发售状态</h4>
              <select
                  v-model="filters.status"
                  @change="handleFilterChange"
                  class="w-full rounded-md border-gray-300 py-1.5 text-sm focus:border-red-500 focus:ring-red-500"
              >
                <option value="">全部</option>
                <option value="released">已发售</option>
              </select>
            </div>

            <div>
              <h4 class="mb-3 text-sm font-bold text-gray-900">发售时间</h4>
              <div class="space-y-2">
                <input
                    type="date"
                    v-model="filters.dateStart"
                    @change="handleFilterChange"
                    class="block w-full rounded-md border-gray-300 text-sm shadow-sm focus:border-red-500 focus:ring-red-500"
                    placeholder="开始日期"
                >
              </div>
            </div>

            <div>
              <h4 class="mb-3 text-sm font-bold text-gray-900">热门标签</h4>
              <div class="max-h-60 space-y-2 overflow-y-auto pr-2 scrollbar-thin">
                <label
                    v-for="t in tags"
                    :key="t.id"
                    class="flex items-center gap-2 text-sm text-gray-600 hover:text-gray-900"
                >
                  <input
                      type="checkbox"
                      :value="t.name"
                      v-model="filters.tag"
                      @change="handleFilterChange"
                      class="h-4 w-4 rounded border-gray-300 text-red-600 focus:ring-red-500"
                  >
                  <span>{{ t.name }}</span>
                </label>
              </div>
            </div>

          </div>
        </aside>

        <main class="flex-1">

          <div class="mb-6 flex flex-col gap-4 rounded-xl bg-white p-4 shadow-sm ring-1 ring-gray-100 sm:flex-row sm:items-center sm:justify-between">

            <div class="relative w-full sm:w-80">
              <input
                  type="text"
                  v-model="filters.keyword"
                  @input="handleSearchInput"
                  placeholder="搜索游戏名称..."
                  class="w-full rounded-full border-gray-300 py-2 pl-10 pr-4 text-sm focus:border-red-500 focus:ring-red-500"
              >
              <svg xmlns="http://www.w3.org/2000/svg" class="absolute left-3 top-2.5 h-4 w-4 text-gray-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
              </svg>
            </div>

            <div class="flex items-center gap-4">
              <div class="flex items-center gap-2">
                <span class="text-xs font-medium text-gray-500">排序:</span>
                <select
                    v-model="filters.sort"
                    @change="handleFilterChange"
                    class="rounded-md border-none bg-gray-50 py-1.5 pl-3 pr-8 text-sm font-semibold text-gray-700 focus:ring-2 focus:ring-red-500"
                >
                  <option value="popular">热度最高</option>
                  <option value="latest">最新发布</option>
                  <option value="rating">评分最高</option>
                  <option value="releaseDate">发售日期</option>
                </select>
              </div>

              <div class="flex rounded-lg bg-gray-100 p-1">
                <button
                    @click="viewMode = 'grid'"
                    class="rounded p-1.5 transition-colors"
                    :class="viewMode === 'grid' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-400 hover:text-gray-600'"
                >
                  <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
                  </svg>
                </button>
                <button
                    @click="viewMode = 'list'"
                    class="rounded p-1.5 transition-colors"
                    :class="viewMode === 'list' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-400 hover:text-gray-600'"
                >
                  <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16" />
                  </svg>
                </button>
              </div>
            </div>
          </div>

          <div v-if="loading" class="grid gap-6" :class="viewMode === 'grid' ? 'grid-cols-2 md:grid-cols-3 xl:grid-cols-4' : 'grid-cols-1'">
            <div v-for="n in 8" :key="n" class="animate-pulse">
              <div class="h-48 w-full rounded-xl bg-gray-200" :class="viewMode === 'list' ? 'h-24' : ''"></div>
              <div class="mt-4 h-4 w-3/4 rounded bg-gray-200"></div>
              <div class="mt-2 h-3 w-1/2 rounded bg-gray-200"></div>
            </div>
          </div>

          <div v-else-if="games.length === 0" class="flex h-64 flex-col items-center justify-center rounded-xl border-2 border-dashed border-gray-200 bg-white">
            <p class="text-lg font-medium text-gray-500">未找到相关游戏</p>
            <button @click="resetFilters" class="mt-2 text-sm text-red-600 hover:underline">
              清除筛选条件试试
            </button>
          </div>

          <div v-else>
            <div
                class="grid gap-6"
                :class="viewMode === 'grid' ? 'grid-cols-2 md:grid-cols-3 xl:grid-cols-4' : 'grid-cols-1'"
            >
              <GameCard
                  v-for="game in games"
                  :key="game.id"
                  :game="game"
                  :layout="viewMode"
                  :show-favorite="true"
                  @click="goToDetail"
              />
            </div>

            <div class="mt-10 flex items-center justify-center gap-2">
              <button
                  @click="handlePageChange(filters.page - 1)"
                  :disabled="filters.page === 1"
                  class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
              >
                上一页
              </button>

              <span class="px-4 text-sm font-medium text-gray-900">
                第 {{ filters.page }} 页 / 共 {{ totalPages }} 页
              </span>

              <button
                  @click="handlePageChange(filters.page + 1)"
                  :disabled="filters.page === totalPages"
                  class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
              >
                下一页
              </button>
            </div>
          </div>

        </main>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import GameCard from '@/components/game/GameCard.vue';
// 假设这是你的 API 模块路径
import gameApi from '@/api/gameApi';
// 引入类型定义 (假设)
import type { GameBrief, Platform, Tag, GameSearchParams } from '@/types';

// --- State Management ---
const route = useRoute();
const router = useRouter();

// 1. 基础数据状态
const games = ref<GameBrief[]>([]);
const loading = ref(false);
const platforms = ref<Platform[]>([]);
const tags = ref<Tag[]>([]);

// 2. 筛选表单状态
interface FilterState {
  keyword: string;
  platform: string[];
  tag: string[];
  status: 'released' | '';
  dateStart: string;
  dateEnd: string;
  sort: string;
  page: number;
}

const filters = reactive<FilterState>({
  keyword: '',
  platform: [],
  tag: [],
  status: '',
  dateStart: '',
  dateEnd: '',
  sort: 'popular', // default sort
  page: 1,
});

// 3. 页面配置状态
const viewMode = ref<'grid' | 'list'>('grid');
const totalGames = ref(0);
const pageSize = 20;

// --- Data Fetching & Initialization ---

// 初始化元数据 (平台、标签)
const fetchMetaData = async () => {
  try {
    const [platformData, tagData] = await Promise.all([
      gameApi.fetchPlatforms(),
      gameApi.fetchGameTags()
    ]);
    platforms.value = platformData;
    tags.value = tagData;
  } catch (error) {
    console.error('Failed to fetch meta data:', error);
  }
};

// 获取游戏列表
const fetchGames = async () => {
  loading.value = true;
  try {
    // 构造 API 参数
    const params: GameSearchParams = {
      ...filters,
      pageSize,
    };
    // 平台、标签多选以逗号分隔传给后端，避免 GET 数组序列化与 Spring 绑定不一致
    if (Array.isArray(params.platform) && params.platform.length) {
      (params as Record<string, unknown>).platform = params.platform.join(',');
    }
    if (Array.isArray(params.tag) && params.tag.length) {
      (params as Record<string, unknown>).tag = params.tag.join(',');
    }

    const res = await gameApi.searchGames(params);
    games.value = res.items; // 假设返回结构 { items: [], total: 100 }
    totalGames.value = res.total;
  } catch (error) {
    console.error('Failed to fetch games:', error);
    games.value = []; // Error handling
  } finally {
    loading.value = false;
    // 滚动回顶部
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
};

// --- URL Sync Logic ---

// 将 URL query 解析到本地 state
const syncQueryToState = () => {
  const query = route.query;

  filters.keyword = (query.keyword as string) || '';
  filters.sort = (query.sort as string) || 'popular';
  const rawStatus = (query.status as string) || '';
  filters.status = rawStatus === 'released' ? 'released' : '';
  filters.dateStart = (query.dateStart as string) || '';
  filters.dateEnd = (query.dateEnd as string) || '';
  filters.page = Number(query.page) || 1;

  // 处理数组类型 (query 参数可能是一个字符串或字符串数组)
  const parseArray = (val: string | null | string[]) => {
    if (!val) return [];
    return Array.isArray(val) ? (val as string[]) : [val as string];
  };

  filters.platform = parseArray(query.platform);
  filters.tag = parseArray(query.tag);
};

// 将本地 state 更新到 URL
const applyFilters = () => {
  router.push({
    path: '/game/list',
    query: {
      ...filters,
      // 过滤掉空值，保持 URL 干净
      keyword: filters.keyword || undefined,
      platform: filters.platform.length ? filters.platform : undefined,
      tag: filters.tag.length ? filters.tag : undefined,
      status: filters.status || undefined,
      dateStart: filters.dateStart || undefined,
      dateEnd: filters.dateEnd || undefined,
      page: filters.page > 1 ? filters.page : undefined,
    }
  });
};

// --- Event Handlers ---

// 搜索框防抖处理
let searchTimeout: number;
const handleSearchInput = () => {
  clearTimeout(searchTimeout);
  searchTimeout = setTimeout(() => {
    filters.page = 1; // 重置页码
    applyFilters();
  }, 500);
};

// 普通筛选变更
const handleFilterChange = () => {
  filters.page = 1; // 筛选变动重置页码
  applyFilters();
};

// 分页变更
const handlePageChange = (newPage: number) => {
  if (newPage < 1 || newPage > totalPages.value) return;
  filters.page = newPage;
  applyFilters();
};

// 重置所有筛选
const resetFilters = () => {
  filters.keyword = '';
  filters.platform = [];
  filters.tag = [];
  filters.status = '';
  filters.dateStart = '';
  filters.dateEnd = '';
  filters.sort = 'popular';
  filters.page = 1;
  applyFilters();
};

// 跳转详情
const goToDetail = (id: number) => {
  router.push(`/game/${id}`);
};

// --- Computed ---
const totalPages = computed(() => Math.ceil(totalGames.value / pageSize));

// --- Lifecycle ---
onMounted(async () => {
  await fetchMetaData();
  syncQueryToState();
  fetchGames();
});

// 监听路由变化，重新获取数据 (解决浏览器前进后退问题)
watch(
    () => route.query,
    (newQuery, oldQuery) => {
      // 简单的深度比较或直接重新同步
      syncQueryToState();
      fetchGames();
    }
);
</script>

<style scoped>
/* 简单的自定义滚动条样式 */
.scrollbar-thin::-webkit-scrollbar {
  width: 6px;
}
.scrollbar-thin::-webkit-scrollbar-track {
  background: transparent;
}
.scrollbar-thin::-webkit-scrollbar-thumb {
  background-color: #cbd5e1;
  border-radius: 20px;
}
</style>