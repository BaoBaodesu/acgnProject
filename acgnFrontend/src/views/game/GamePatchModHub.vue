<template>
  <div class="min-h-screen bg-gray-50 pb-12 pt-4">
    <div class="container mx-auto px-4 md:px-6">

      <!-- 标题 -->
      <header class="mb-6">
        <h1 class="text-3xl font-extrabold text-gray-900">
          补丁 &amp; Mod 聚合中心
        </h1>
        <p class="mt-2 text-sm text-gray-500">
          集中浏览各类官方补丁、Mod 和汉化资源，按游戏 / 平台快速筛选。
        </p>
      </header>

      <!-- 筛选区域 -->
      <section class="mb-8 rounded-xl bg-gray-100 p-5 shadow-sm">
        <div class="mb-3 flex items-center justify-between gap-4">
          <h2 class="text-xl font-bold text-gray-800">筛选补丁 / 模组</h2>
          <button
              type="button"
              class="text-xs font-semibold text-red-600 hover:text-red-700 hover:underline"
              @click="resetAllFilters"
          >
            清空筛选
          </button>
        </div>

        <div class="flex flex-col gap-4 md:flex-row md:items-end">

          <!-- 关联游戏搜索 -->
          <div class="relative flex-1">
            <label class="mb-1 block text-sm font-medium text-gray-700">
              关联游戏
            </label>
            <input
                type="text"
                v-model="gameSearchKeyword"
                @focus="gameSearchResults = []"
                :placeholder="filters.selectedGameName === '所有游戏'
                ? '搜索游戏名称...'
                : filters.selectedGameName"
                class="w-full rounded-md border-gray-300 py-2.5 text-sm focus:border-red-500 focus:ring-red-500"
                :class="{ 'pr-10': !!filters.selectedGameId }"
            />

            <!-- 清空已选游戏 -->
            <button
                v-if="filters.selectedGameId"
                type="button"
                @click="resetGameFilter"
                class="absolute right-2 top-9 rounded-full p-1 text-gray-500 hover:text-red-600"
                aria-label="Clear Game Selection"
            >
              <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12" />
              </svg>
            </button>

            <!-- 自动完成结果 -->
            <div
                v-if="gameSearchResults.length > 0 && gameSearchKeyword.length >= 2"
                class="absolute left-0 right-0 top-full z-10 mt-1 max-h-60 overflow-y-auto rounded-md border border-gray-200 bg-white shadow-lg"
            >
              <button
                  v-for="game in gameSearchResults"
                  :key="game.id"
                  type="button"
                  @click="handleGameSelect(game)"
                  class="block w-full px-4 py-2 text-left text-sm text-gray-700 hover:bg-red-50 hover:text-red-600"
              >
                {{ game.name }}
              </button>
            </div>
          </div>

          <!-- 类型选择 -->
          <div class="w-full md:w-40">
            <label class="mb-1 block text-sm font-medium text-gray-700">
              类型
            </label>
            <select
                v-model="filters.type"
                @change="handleFilterChange"
                class="w-full rounded-md border-gray-300 py-2.5 text-sm focus:border-red-500 focus:ring-red-500"
            >
              <option
                  v-for="opt in TYPE_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
              >
                {{ opt.label }}
              </option>
            </select>
          </div>

          <!-- 平台选择 -->
          <div class="w-full md:w-40">
            <label class="mb-1 block text-sm font-medium text-gray-700">
              平台
            </label>
            <select
                v-model="filters.platformCode"
                @change="handleFilterChange"
                class="w-full rounded-md border-gray-300 py-2.5 text-sm focus:border-red-500 focus:ring-red-500"
            >
              <option value="all">所有平台</option>
              <option
                  v-for="p in platforms"
                  :key="p.code"
                  :value="p.code"
              >
                {{ p.name }}
              </option>
            </select>
          </div>
        </div>
      </section>

      <!-- 列表区 -->
      <section>
        <!-- 加载中骨架屏 -->
        <div
            v-if="loading"
            class="space-y-4"
        >
          <div
              v-for="n in 5"
              :key="n"
              class="h-28 w-full animate-pulse rounded-lg bg-gray-200"
          />
        </div>

        <!-- 空结果 -->
        <div
            v-else-if="patchModList.length === 0"
            class="rounded-xl border border-dashed border-gray-300 bg-white p-12 text-center text-gray-500"
        >
          <p>抱歉，未找到符合筛选条件的补丁或 Mod。</p>
          <p class="mt-1 text-xs text-gray-400">
            可以尝试更换游戏、平台或类型后再搜索。
          </p>
        </div>

        <!-- 列表 -->
        <div
            v-else
            class="space-y-4"
        >
          <article
              v-for="item in patchModList"
              :key="item.id"
              class="flex flex-col gap-4 rounded-lg bg-white p-5 shadow transition-shadow hover:shadow-md md:flex-row md:items-center md:justify-between"
          >
            <div class="flex-1">
              <h3 class="text-lg font-bold text-gray-900 line-clamp-1">
                {{ item.title }}
              </h3>
              <p class="mt-1 text-sm text-gray-700 line-clamp-2">
                {{ item.description }}
              </p>

              <div class="mt-3 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-gray-500">
                <!-- 关联游戏：可点击跳转 -->
                <button
                    type="button"
                    class="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2 py-0.5 text-xs font-semibold text-red-600 hover:bg-red-50 hover:text-red-700"
                    @click="goToGameDetail(item.associatedGame.id)"
                >
                  <span class="inline-block h-1.5 w-1.5 rounded-full bg-red-500" />
                  {{ item.associatedGame.name }}
                </button>

                <span>
                  版本：
                  <span class="font-semibold text-gray-800">
                    {{ item.version }}
                  </span>
                </span>

                <span>
                  适用平台：
                  <span class="font-semibold text-gray-800">
                    {{ item.platform }}
                  </span>
                </span>

                <span>
                  更新时间：
                  {{ new Date(item.updatedAt).toLocaleDateString() }}
                </span>
              </div>

              <!-- 类型标签 -->
              <span
                  class="mt-3 inline-flex items-center rounded-full px-3 py-1 text-xs font-semibold"
                  :class="getTypeBadge(item.type).class"
              >
                {{ getTypeBadge(item.type).label }}
              </span>
            </div>

            <div class="shrink-0">
              <a
                  :href="item.downloadUrl"
                  target="_blank"
                  rel="noopener"
                  class="inline-flex items-center rounded-full bg-red-600 px-5 py-2 text-sm font-bold text-white transition-opacity hover:opacity-90"
              >
                前往下载页
                <svg
                    xmlns="http://www.w3.org/2000/svg"
                    class="ml-2 h-4 w-4"
                    fill="none"
                    viewBox="0 0 24 24"
                    stroke="currentColor"
                    stroke-width="2"
                >
                  <path
                      stroke-linecap="round"
                      stroke-linejoin="round"
                      d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"
                  />
                </svg>
              </a>
            </div>
          </article>
        </div>

        <!-- 分页 -->
        <div
            v-if="totalPages > 1 && !loading"
            class="mt-8 flex items-center justify-center gap-2"
        >
          <button
              type="button"
              @click="handlePageChange(filters.page - 1)"
              :disabled="filters.page === 1"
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
              :disabled="filters.page === totalPages"
              class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
          >
            下一页
          </button>
        </div>
      </section>

      <!-- 免责声明 -->
      <section class="mt-12 rounded-lg bg-yellow-50 p-6 shadow-inner ring-1 ring-yellow-200">
        <h3 class="mb-2 text-base font-bold text-red-700">
          重要免责声明（Disclaimer）
        </h3>
        <p class="text-sm text-gray-700">
          本站仅作为游戏补丁与 Mod 信息的
          <span class="font-semibold">聚合展示平台</span>，不提供任何文件下载或托管服务。
          所有「前往下载页」按钮均跳转至
          <span class="font-semibold">外部第三方网站</span>。
          下载和使用任何文件（包括但不限于补丁、Mod、汉化包）的潜在风险（如病毒、兼容性问题、游戏损坏等），
          均由用户
          <span class="font-semibold">自行承担</span>。
          请务必确保从可信赖的来源下载。
        </p>
      </section>

    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue';
import { useRouter } from 'vue-router';
import gameApi from '@/api/gameApi';

// --- 类型定义 ---
interface GameSelectOption {
  id: number;
  name: string;
}

interface Platform {
  code: string;
  name: string;
}

interface PatchModItem {
  id: number;
  title: string;
  associatedGame: GameSelectOption;
  type: 'official_patch' | 'mod' | 'translation' | 'other' | string;
  version: string;
  platform: string;
  updatedAt: string;
  description: string;
  downloadUrl: string;
}

// --- 静态配置 ---
const TYPE_OPTIONS = [
  { label: '全部类型', value: 'all' },
  { label: '官方补丁', value: 'official_patch' },
  { label: 'Mod (模组)', value: 'mod' },
  { label: '汉化补丁', value: 'translation' },
  { label: '其它', value: 'other' },
];

// 类型徽标样式
const getTypeBadge = (type: string) => {
  switch (type) {
    case 'official_patch':
      return { label: '官方补丁', class: 'bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200' };
    case 'mod':
      return { label: 'Mod 模组', class: 'bg-indigo-50 text-indigo-700 ring-1 ring-indigo-200' };
    case 'translation':
      return { label: '汉化补丁', class: 'bg-sky-50 text-sky-700 ring-1 ring-sky-200' };
    case 'other':
      return { label: '其他', class: 'bg-gray-50 text-gray-700 ring-1 ring-gray-200' };
    default:
      return { label: '未知类型', class: 'bg-gray-50 text-gray-500 ring-1 ring-gray-200' };
  }
};

// --- State Management ---
const router = useRouter();

const loading = ref(false);
const platforms = ref<Platform[]>([]);
const patchModList = ref<PatchModItem[]>([]);
const gameSearchResults = ref<GameSelectOption[]>([]);

const filters = reactive({
  selectedGameId: undefined as number | undefined,
  selectedGameName: '所有游戏',
  type: 'all',
  platformCode: 'all',
  page: 1,
});

const pagination = reactive({
  total: 0,
  pageSize: 15,
});

const gameSearchKeyword = ref('');
let searchTimeout: number;

// --- 计算属性 ---
const totalPages = computed(() =>
    Math.ceil(pagination.total / pagination.pageSize || 1),
);

// --- Data Fetching ---

const fetchPlatforms = async () => {
  try {
    platforms.value = await gameApi.fetchPlatforms();
  } catch (error) {
    console.error('Failed to fetch platforms:', error);
  }
};

const searchGamesForSelect = async (keyword: string) => {
  if (keyword.length < 2) {
    gameSearchResults.value = [];
    return;
  }
  try {
    gameSearchResults.value = await gameApi.searchGamesForSelect(keyword);
  } catch (error) {
    console.error('Failed to search games:', error);
  }
};

const fetchPatchModList = async () => {
  loading.value = true;
  try {
    const params = {
      gameId: filters.selectedGameId,
      type: filters.type === 'all' ? undefined : filters.type,
      platformCode:
          filters.platformCode === 'all' ? undefined : filters.platformCode,
      page: filters.page,
      pageSize: pagination.pageSize,
    };

    const res = await gameApi.fetchPatchModList(params);
    patchModList.value = res.items;
    pagination.total = res.total;
  } catch (error) {
    console.error('Failed to fetch patch/mod list:', error);
    patchModList.value = [];
  } finally {
    loading.value = false;
  }
};

// --- Watchers ---

// 搜索框防抖
watch(gameSearchKeyword, (newVal) => {
  clearTimeout(searchTimeout);
  searchTimeout = window.setTimeout(() => {
    searchGamesForSelect(newVal);
  }, 300);
});

// 筛选条件变化时刷新列表
watch(
    () => [
      filters.selectedGameId,
      filters.type,
      filters.platformCode,
      filters.page,
    ],
    () => {
      fetchPatchModList();
    },
);

// --- 生命周期 ---
onMounted(() => {
  fetchPlatforms();
  fetchPatchModList();
});

// --- 事件处理 ---

const handleFilterChange = () => {
  filters.page = 1;
};

const handleGameSelect = (game: GameSelectOption) => {
  filters.selectedGameId = game.id;
  filters.selectedGameName = game.name;
  gameSearchKeyword.value = '';
  gameSearchResults.value = [];
  handleFilterChange();
};

const resetGameFilter = () => {
  filters.selectedGameId = undefined;
  filters.selectedGameName = '所有游戏';
  gameSearchKeyword.value = '';
  gameSearchResults.value = [];
  handleFilterChange();
};

const resetAllFilters = () => {
  filters.selectedGameId = undefined;
  filters.selectedGameName = '所有游戏';
  filters.type = 'all';
  filters.platformCode = 'all';
  filters.page = 1;
  gameSearchKeyword.value = '';
  gameSearchResults.value = [];
};

const handlePageChange = (newPage: number) => {
  if (newPage < 1 || newPage > totalPages.value) return;
  filters.page = newPage;
};

const goToGameDetail = (gameId: number) => {
  if (!gameId) return;
  router.push(`/game/${gameId}`);
};
</script>

<style scoped>
/* 需要的话可以在这里加滚动条样式 */
</style>
