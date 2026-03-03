<template>
  <div class="min-h-screen bg-gray-900 pb-12 pt-8 text-gray-100">
    <div class="container mx-auto px-4 md:px-6">

      <!-- 顶部标题 + 总数量 -->
      <h1 class="mb-4 text-4xl font-extrabold tracking-tight text-white">
        我的游戏库
        <span class="ml-3 text-lg font-medium text-gray-400">
          {{ libraryGames.length }} 款游戏
        </span>
      </h1>

      <!-- 状态统计条 -->
      <div
          v-if="libraryGames.length > 0"
          class="mb-6 flex flex-wrap gap-3 text-xs md:text-sm"
      >
        <div
            class="flex items-center gap-2 rounded-full bg-gray-800/80 px-3 py-1"
        >
          <span class="h-2 w-2 rounded-full bg-emerald-400"></span>
          <span class="text-gray-400">在玩</span>
          <span class="font-semibold text-gray-100">{{ statusCount.playing }}</span>
        </div>
        <div
            class="flex items-center gap-2 rounded-full bg-gray-800/80 px-3 py-1"
        >
          <span class="h-2 w-2 rounded-full bg-indigo-400"></span>
          <span class="text-gray-400">已通关</span>
          <span class="font-semibold text-gray-100">{{ statusCount.beaten }}</span>
        </div>
        <div
            class="flex items-center gap-2 rounded-full bg-gray-800/80 px-3 py-1"
        >
          <span class="h-2 w-2 rounded-full bg-gray-400"></span>
          <span class="text-gray-400">未开始</span>
          <span class="font-semibold text-gray-100">{{ statusCount.not_started }}</span>
        </div>
        <div
            class="flex items-center gap-2 rounded-full bg-gray-800/80 px-3 py-1"
        >
          <span class="h-2 w-2 rounded-full bg-red-400"></span>
          <span class="text-gray-400">搁置</span>
          <span class="font-semibold text-gray-100">{{ statusCount.dropped }}</span>
        </div>
      </div>

      <!-- 筛选/排序工具栏 -->
      <div
          class="mb-8 flex flex-col gap-4 rounded-xl bg-gray-800 p-4 shadow-xl sm:flex-row sm:items-center sm:justify-between"
      >
        <!-- 左侧：筛选 -->
        <div class="flex flex-wrap items-center gap-4">
          <div class="flex items-center gap-2">
            <label class="text-sm font-medium text-gray-400">状态:</label>
            <select
                v-model="filters.status"
                class="rounded-lg border-none bg-gray-700 py-2 pl-3 pr-8 text-sm text-white focus:outline-none focus:ring-2 focus:ring-red-500"
            >
              <option
                  v-for="opt in STATUS_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
              >
                {{ opt.label }}
              </option>
            </select>
          </div>

          <div class="flex items-center gap-2">
            <label class="text-sm font-medium text-gray-400">平台:</label>
            <select
                v-model="filters.platform"
                class="rounded-lg border-none bg-gray-700 py-2 pl-3 pr-8 text-sm text-white focus:outline-none focus:ring-2 focus:ring-red-500"
            >
              <option value="all">所有平台</option>
              <option
                  v-for="p in platformsMeta"
                  :key="p.code"
                  :value="p.code"
              >
                {{ p.name }}
              </option>
            </select>
          </div>
        </div>

        <!-- 右侧：排序 + 视图切换 -->
        <div class="flex flex-wrap items-center gap-4">
          <div class="flex items-center gap-2">
            <label class="text-sm font-medium text-gray-400">排序:</label>
            <select
                v-model="sortOrder"
                class="rounded-lg border-none bg-gray-700 py-2 pl-3 pr-8 text-sm text-white focus:outline-none focus:ring-2 focus:ring-red-500"
            >
              <option
                  v-for="opt in SORT_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
              >
                {{ opt.label }}
              </option>
            </select>
          </div>

          <div class="flex rounded-lg bg-gray-700 p-1">
            <button
                type="button"
                @click="viewMode = 'grid'"
                class="rounded p-1.5 transition-colors"
                :class="
                viewMode === 'grid'
                  ? 'bg-gray-600 text-white shadow-sm'
                  : 'text-gray-400 hover:text-gray-300'
              "
                aria-label="Grid View"
            >
              <svg
                  xmlns="http://www.w3.org/2000/svg"
                  class="h-5 w-5"
                  viewBox="0 0 24 24"
                  fill="currentColor"
              >
                <path
                    d="M6 4h4a2 2 0 012 2v4a2 2 0 01-2 2H6a2 2 0 01-2-2V6a2 2 0 012-2zm0 10h4a2 2 0 012 2v4a2 2 0 01-2 2H6a2 2 0 01-2-2v-4a2 2 0 012-2zm10-10h4a2 2 0 012 2v4a2 2 0 01-2 2h-4a2 2 0 01-2-2V6a2 2 0 012-2zm0 10h4a2 2 0 012 2v4a2 2 0 01-2 2h-4a2 2 0 01-2-2v-4a2 2 0 012-2z"
                />
              </svg>
            </button>
            <button
                type="button"
                @click="viewMode = 'list'"
                class="rounded p-1.5 transition-colors"
                :class="
                viewMode === 'list'
                  ? 'bg-gray-600 text-white shadow-sm'
                  : 'text-gray-400 hover:text-gray-300'
              "
                aria-label="List View"
            >
              <svg
                  xmlns="http://www.w3.org/2000/svg"
                  class="h-5 w-5"
                  viewBox="0 0 24 24"
                  fill="currentColor"
              >
                <path d="M3 4H21V6H3V4ZM3 11H21V13H3V11ZM3 18H21V20H3V18Z" />
              </svg>
            </button>
          </div>
        </div>
      </div>

      <!-- 加载态 -->
      <div
          v-if="loading"
          class="grid grid-cols-2 gap-6 md:grid-cols-3 lg:grid-cols-4"
      >
        <div
            v-for="n in 8"
            :key="n"
            class="aspect-[3/4] animate-pulse rounded-xl bg-gray-700"
        ></div>
      </div>

      <!-- 空库 -->
      <div
          v-else-if="libraryGames.length === 0"
          class="flex h-64 flex-col items-center justify-center rounded-xl border border-dashed border-gray-700 bg-gray-800 text-center"
      >
        <p class="text-lg text-gray-300">游戏库是空的，快去商店添加吧。</p>
        <p class="mt-1 text-sm text-gray-500">
          你在商店中收藏或购买的游戏会出现在这里。
        </p>
      </div>

      <!-- 有数据 -->
      <div v-else>
        <!-- 网格视图 -->
        <div
            v-if="viewMode === 'grid'"
            class="grid grid-cols-2 gap-6 md:grid-cols-3 lg:grid-cols-4"
        >
          <div
              v-for="game in libraryGames"
              :key="game.id"
          >
            <GameCard
                :game="game"
                layout="grid"
                :show-favorite="false"
                show-status
                :status-label="getStatusBadge(game.userStatus).label"
                @click="goToDetail"
            />

            <div class="mt-2 flex items-center justify-between text-sm">
              <span
                  class="rounded-full px-2 py-0.5 text-xs font-bold"
                  :class="getStatusBadge(game.userStatus).class"
              >
                {{ getStatusBadge(game.userStatus).label }}
              </span>
              <button
                  type="button"
                  @click="removeFromLibrary(game.id)"
                  class="text-xs text-gray-400 transition-colors hover:text-red-500"
              >
                移除
              </button>
            </div>
          </div>
        </div>

        <!-- 列表视图 -->
        <div v-else class="flex flex-col gap-4">
          <div
              v-for="game in libraryGames"
              :key="game.id"
              class="flex flex-col gap-3 rounded-xl bg-gray-800 p-3 transition-colors hover:bg-gray-700 md:flex-row md:items-center"
          >
            <!-- 左侧：游戏信息 -->
            <div
                class="flex-1 cursor-pointer"
                @click="goToDetail(game.id)"
            >
              <GameCard
                  :game="game"
                  layout="list"
                  :show-favorite="false"
                  class="bg-transparent hover:bg-transparent shadow-none"
              />
            </div>

            <!-- 右侧：状态/时间/操作 -->
            <div
                class="flex flex-wrap items-center justify-between gap-4 md:ml-4 md:justify-end"
            >
              <div class="w-32">
                <p class="text-xs text-gray-400">上次游玩</p>
                <p class="text-sm font-semibold text-white">
                  {{ formattedLastPlayed(game.lastPlayed) }}
                </p>
              </div>

              <div class="flex items-center gap-3">
                <select
                    :value="game.userStatus"
                    @change="
                    e =>
                      updateGameStatus(
                        game.id,
                        (e.target as HTMLSelectElement).value,
                      )
                  "
                    class="rounded-lg border-none bg-gray-700 py-2 pl-3 pr-8 text-xs font-bold text-white focus:outline-none focus:ring-2 focus:ring-red-500"
                    :class="getStatusBadge(game.userStatus).class"
                >
                  <option
                      v-for="opt in STATUS_OPTIONS.slice(1)"
                      :key="opt.value"
                      :value="opt.value"
                  >
                    {{ opt.label }}
                  </option>
                </select>

                <button
                    type="button"
                    @click="removeFromLibrary(game.id)"
                    class="rounded-lg bg-gray-700 p-2 text-gray-300 transition-colors hover:bg-red-600 hover:text-white"
                >
                  <svg
                      xmlns="http://www.w3.org/2000/svg"
                      class="h-5 w-5"
                      fill="none"
                      viewBox="0 0 24 24"
                      stroke="currentColor"
                      stroke-width="2"
                  >
                    <path
                        stroke-linecap="round"
                        stroke-linejoin="round"
                        d="M6 18L18 6M6 6l12 12"
                    />
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue';
import { useRouter } from 'vue-router';
import GameCard from '@/components/game/GameCard.vue';
import gameApi from '@/api/gameApi';

interface Platform {
  code: string;
  name: string;
}

interface GameBrief {
  id: number;
  title: string;
  coverUrl: string;
  releaseDate?: string;
  platforms?: Platform[];
}

interface MyGameItem extends GameBrief {
  userStatus: 'not_started' | 'playing' | 'beaten' | 'dropped' | string;
  lastPlayed?: string;
  addedDate: string;
  isFavorited: boolean;
}

const STATUS_OPTIONS = [
  { label: '全部', value: 'all' },
  { label: '未开始', value: 'not_started' },
  { label: '在玩', value: 'playing' },
  { label: '已通关', value: 'beaten' },
  { label: '搁置/放弃', value: 'dropped' },
];

const SORT_OPTIONS = [
  { label: '最近游玩', value: 'lastPlayed' },
  { label: '添加时间', value: 'addedDate' },
  { label: '游戏名称', value: 'title' },
  { label: '发售时间', value: 'releaseDate' },
];

const getStatusBadge = (status: string) => {
  switch (status) {
    case 'playing':
      return { label: '在玩', class: 'bg-emerald-500/90 text-white' };
    case 'beaten':
      return { label: '已通关', class: 'bg-indigo-500/90 text-white' };
    case 'dropped':
      return { label: '搁置', class: 'bg-red-500/90 text-white' };
    case 'not_started':
      return { label: '未开始', class: 'bg-gray-500/90 text-white' };
    default:
      return { label: '未设置', class: 'bg-gray-500/60 text-white' };
  }
};

const router = useRouter();
const libraryGames = ref<MyGameItem[]>([]);
const loading = ref(false);
const platformsMeta = ref<Platform[]>([]);
const viewMode = ref<'grid' | 'list'>('grid');

const filters = reactive({
  status: 'all',
  platform: 'all',
});
const sortOrder = ref('lastPlayed');

const sortGames = (items: MyGameItem[]) => {
  const list = [...items];
  switch (sortOrder.value) {
    case 'title':
      return list.sort((a, b) => (a.title || '').localeCompare(b.title || ''));
    case 'releaseDate':
      return list.sort((a, b) => new Date(b.releaseDate || 0).getTime() - new Date(a.releaseDate || 0).getTime());
    case 'addedDate':
      return list.sort((a, b) => new Date(b.addedDate || 0).getTime() - new Date(a.addedDate || 0).getTime());
    case 'lastPlayed':
    default:
      return list.sort((a, b) => new Date(b.lastPlayed || 0).getTime() - new Date(a.lastPlayed || 0).getTime());
  }
};

// 从后端拉用户平台元数据
const fetchMetaData = async () => {
  try {
    platformsMeta.value = await gameApi.fetchPlatformsForUser();
  } catch (e) {
    console.error('Failed to fetch platforms for user:', e);
    platformsMeta.value = [];
  }
};

// 拉取游戏库数据
const fetchMyGames = async () => {
  loading.value = true;
  try {
    const params = {
      status: filters.status,
      platformCode: filters.platform,
    };
    const data = await gameApi.fetchMyGames(params);
    libraryGames.value = sortGames(data);
  } catch (error) {
    console.error('Failed to fetch library games:', error);
    libraryGames.value = [];
  } finally {
    loading.value = false;
  }
};

// 更新游戏状态
const updateGameStatus = async (gameId: number, newStatus: string) => {
  try {
    const game = libraryGames.value.find((g) => g.id === gameId);
    if (!game) return;

    const oldStatus = game.userStatus;
    game.userStatus = newStatus;

    await gameApi.updateGameStatus(gameId, newStatus);

    if (filters.status !== 'all' && filters.status !== newStatus) {
      libraryGames.value = libraryGames.value.filter((g) => g.id !== gameId);
    }
  } catch (error) {
    console.error('Failed to update status:', error);
    alert('状态更新失败。');
  }
};

// 从游戏库移除
const removeFromLibrary = async (gameId: number) => {
  if (!confirm('确定要将该游戏从游戏库中移除吗？')) return;

  try {
    await gameApi.removeFromLibrary(gameId);
    libraryGames.value = libraryGames.value.filter((g) => g.id !== gameId);
  } catch (error) {
    console.error('Failed to remove from library:', error);
    alert('移除失败。');
  }
};

// 监听筛选和排序变化，刷新列表
watch(
    [() => filters.status, () => filters.platform, sortOrder],
    () => {
      fetchMyGames();
    },
);

onMounted(() => {
  fetchMetaData();
  fetchMyGames();
});

// 上次游玩格式化
const formattedLastPlayed = (dateStr?: string) => {
  if (!dateStr) return '未游玩';
  return new Date(dateStr).toLocaleDateString('zh-CN');
};

// 头部状态统计
const statusCount = computed(() => {
  const result = {
    playing: 0,
    beaten: 0,
    not_started: 0,
    dropped: 0,
  };
  for (const g of libraryGames.value) {
    if (g.userStatus in result) {
      result[g.userStatus as keyof typeof result]++;
    }
  }
  return result;
});

const goToDetail = (id: number) => {
  router.push(`/game/${id}`);
};
</script>

<style scoped>
.bg-transparent:hover {
  background-color: transparent !important;
}
</style>
