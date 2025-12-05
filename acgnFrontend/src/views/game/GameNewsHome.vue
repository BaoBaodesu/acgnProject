<template>
  <div class="min-h-screen bg-gray-50 pb-12 pt-4">
    <div class="container mx-auto px-4 md:px-6">

      <!-- 顶部：分类 + 搜索 -->
      <div class="mb-8 flex flex-col gap-4">

        <!-- 分类切换 -->
        <div class="flex overflow-x-auto pb-2 scrollbar-hide md:pb-0">
          <div class="flex gap-2 rounded-lg bg-gray-100 p-1 shadow-inner">
            <button
                v-for="cat in CATEGORIES"
                :key="cat.value"
                @click="handleCategoryChange(cat.value)"
                class="whitespace-nowrap rounded-md px-4 py-2 text-sm font-semibold transition-all duration-200"
                :class="[
                activeCategory === cat.value
                  ? 'bg-white text-red-600 shadow-md ring-1 ring-black/5'
                  : 'text-gray-600 hover:text-gray-800'
              ]"
            >
              {{ cat.label }}
            </button>
          </div>
        </div>

        <!-- 搜索框 -->
        <div class="relative w-full sm:w-80">
          <input
              type="text"
              v-model="keyword"
              @input="handleSearch"
              placeholder="搜索新闻标题、游戏名..."
              class="w-full rounded-full border-gray-300 py-2 pl-10 pr-4 text-sm focus:border-red-600 focus:ring-red-600"
          >
          <svg
              xmlns="http://www.w3.org/2000/svg"
              class="absolute left-3 top-2.5 h-4 w-4 text-gray-400"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
          >
            <path
                stroke-linecap="round"
                stroke-linejoin="round"
                stroke-width="2"
                d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"
            />
          </svg>
        </div>
      </div>

      <div class="grid grid-cols-1 gap-8 lg:grid-cols-3">

        <!-- 左侧：主列表区域 -->
        <div class="lg:col-span-2">

          <!-- 头条新闻 -->
          <div
              v-if="!loading && topNews.length > 0"
              class="mb-8"
          >
            <h2 class="mb-4 text-xl font-bold text-gray-800">头条新闻</h2>
            <div class="grid grid-cols-1 gap-4 md:grid-cols-3">

              <!-- 大卡片：第一条 -->
              <div
                  class="col-span-1 cursor-pointer md:col-span-2"
                  @click="goToNewsDetail(topNews[0].id)"
              >
                <div class="relative overflow-hidden rounded-xl bg-gray-800 shadow-xl transition-transform hover:scale-[1.01]">
                  <div class="aspect-[3/2] w-full">
                    <img
                        :src="topNews[0].coverUrl"
                        :alt="topNews[0].title"
                        class="h-full w-full object-cover"
                    >
                  </div>
                  <div class="absolute inset-0 bg-gradient-to-t from-black/70 to-transparent"></div>
                  <div class="absolute bottom-0 p-6 text-white">
                    <span class="rounded bg-red-600 px-2 py-0.5 text-xs font-bold uppercase">
                      {{ topNews[0].category }}
                    </span>
                    <h3 class="mt-2 text-2xl font-extrabold leading-tight">
                      {{ topNews[0].title }}
                    </h3>
                    <p class="mt-1 text-sm text-gray-300 line-clamp-2">
                      {{ topNews[0].summary }}
                    </p>
                  </div>
                </div>
              </div>

              <!-- 右侧两条 -->
              <div class="col-span-1 space-y-4">
                <div
                    v-for="item in topNews.slice(1, 3)"
                    :key="item.id"
                    @click="goToNewsDetail(item.id)"
                    class="group flex cursor-pointer gap-3"
                >
                  <div class="aspect-[4/3] w-24 shrink-0 overflow-hidden rounded-md bg-gray-200">
                    <img
                        :src="item.coverUrl"
                        :alt="item.title"
                        class="h-full w-full object-cover transition-transform group-hover:scale-105"
                    >
                  </div>
                  <div>
                    <span class="text-[10px] font-bold uppercase text-red-600">
                      {{ item.category }}
                    </span>
                    <p class="text-sm font-semibold leading-snug text-gray-900 group-hover:text-red-700 line-clamp-3">
                      {{ item.title }}
                    </p>
                    <p class="text-xs text-gray-500">
                      {{ formatCompactDate(item.publishDate) }}
                    </p>
                  </div>
                </div>
              </div>

            </div>
          </div>

          <!-- 全部动态 -->
          <h2 class="mb-4 text-xl font-bold text-gray-800">全部动态</h2>

          <!-- 骨架屏 -->
          <div
              v-if="loading"
              class="space-y-6"
          >
            <div
                v-for="n in 5"
                :key="n"
                class="flex gap-4 animate-pulse"
            >
              <div class="aspect-video h-24 w-32 shrink-0 rounded-lg bg-gray-200"></div>
              <div class="flex-1 space-y-2 pt-2">
                <div class="h-5 w-full rounded bg-gray-200"></div>
                <div class="h-3 w-5/6 rounded bg-gray-200"></div>
                <div class="h-3 w-1/4 rounded bg-gray-200"></div>
              </div>
            </div>
          </div>

          <!-- 列表 -->
          <div
              v-else
              class="space-y-6"
          >
            <div
                v-for="item in newsList"
                :key="item.id"
                @click="goToNewsDetail(item.id)"
                class="group flex cursor-pointer gap-4 border-b border-gray-200 pb-6 transition-transform hover:translate-x-1"
            >
              <div class="aspect-video h-24 w-32 shrink-0 overflow-hidden rounded-lg bg-gray-200 md:h-28 md:w-40">
                <img
                    :src="item.coverUrl"
                    :alt="item.title"
                    class="h-full w-full object-cover"
                >
              </div>

              <div>
                <p class="text-xs font-medium uppercase text-gray-500">
                  {{ item.source }}
                </p>
                <h3 class="mt-1 text-lg font-bold text-gray-900 group-hover:text-red-700 line-clamp-2">
                  {{ item.title }}
                </h3>
                <p class="mt-1 text-sm text-gray-600 line-clamp-2">
                  {{ item.summary }}
                </p>

                <div class="mt-2 flex items-center gap-3 text-xs text-gray-400">
                  <span>发布于: {{ formatCompactDate(item.publishDate) }}</span>

                  <div
                      v-if="item.associatedGames && item.associatedGames.length"
                      class="flex flex-wrap gap-1"
                  >
                    <span
                        v-for="game in item.associatedGames.slice(0, 2)"
                        :key="game.id"
                        class="rounded bg-gray-100 px-2 py-0.5 text-[10px] font-semibold text-gray-700"
                    >
                      {{ game.name }}
                    </span>
                  </div>
                </div>
              </div>
            </div>

            <p
                v-if="newsList.length === 0 && !loading"
                class="text-center text-gray-500"
            >
              该分类下暂无新闻。
            </p>
          </div>

          <!-- 分页 -->
          <div
              v-if="totalPages > 1 && !loading"
              class="mt-8 flex items-center justify-center gap-2"
          >
            <button
                @click="handlePageChange(pagination.page - 1)"
                :disabled="pagination.page === 1"
                class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
            >
              <svg
                  xmlns="http://www.w3.org/2000/svg"
                  class="h-4 w-4"
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
              >
                <path
                    stroke-linecap="round"
                    stroke-linejoin="round"
                    stroke-width="2"
                    d="M15 19l-7-7 7-7"
                />
              </svg>
            </button>

            <span class="px-2 text-sm font-medium text-gray-600">
              页码: {{ pagination.page }} / {{ totalPages }}
            </span>

            <button
                @click="handlePageChange(pagination.page + 1)"
                :disabled="pagination.page === totalPages"
                class="rounded-lg border bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
            >
              <svg
                  xmlns="http://www.w3.org/2000/svg"
                  class="h-4 w-4"
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
              >
                <path
                    stroke-linecap="round"
                    stroke-linejoin="round"
                    stroke-width="2"
                    d="M9 5l7 7-7 7"
                />
              </svg>
            </button>
          </div>
        </div>

        <!-- 右侧：热门 / 标签 -->
        <aside class="lg:col-span-1">
          <div class="sticky top-8 space-y-6">

            <!-- 热门新闻榜单 -->
            <div class="rounded-xl bg-white p-5 shadow-lg ring-1 ring-gray-100">
              <h3 class="mb-4 border-b border-red-300 pb-2 text-lg font-bold text-red-600">
                热门新闻
              </h3>
              <ol class="space-y-4">
                <li
                    v-for="(item, index) in hotNews.slice(0, 5)"
                    :key="item.id"
                    @click="goToNewsDetail(item.id)"
                    class="group flex cursor-pointer items-start gap-3"
                >
                  <span
                      class="text-xl font-extrabold"
                      :class="index < 3 ? 'text-red-500' : 'text-gray-400'"
                  >
                    {{ index + 1 }}
                  </span>
                  <div>
                    <p class="text-sm font-semibold text-gray-800 group-hover:text-red-700 line-clamp-2">
                      {{ item.title }}
                    </p>
                    <p class="text-xs text-gray-500">
                      {{ item.viewCount }} 次阅读
                    </p>
                  </div>
                </li>
              </ol>
            </div>

            <!-- 热门标签 -->
            <div class="rounded-xl bg-white p-5 shadow-lg ring-1 ring-gray-100">
              <h3 class="mb-4 text-lg font-bold text-gray-800">
                热门标签
              </h3>
              <div class="flex flex-wrap gap-2">
                <button
                    v-for="tag in ['独立游戏', '首发', '更新日志', 'DLC', 'Switch']"
                    :key="tag"
                    @click="() => handleQuickTagClick(tag)"
                    class="rounded-full bg-gray-100 px-3 py-1 text-sm text-gray-700 transition-colors hover:bg-red-100 hover:text-red-600"
                >
                  #{{ tag }}
                </button>
              </div>
            </div>

          </div>
        </aside>

      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import gameApi from '@/api/gameApi';

// 类型定义
interface GameBadge {
  id: number;
  name: string;
}

interface NewsItem {
  id: number;
  title: string;
  summary: string;
  coverUrl: string;
  publishDate: string;
  source: string;
  category: string;
  viewCount: number;
  associatedGames?: GameBadge[];
}

interface Pagination {
  page: number;
  pageSize: number;
  total: number;
}

// 静态分类配置
const CATEGORIES = [
  { label: '全部', value: 'all' },
  { label: '官方公告', value: 'official' },
  { label: '版本更新', value: 'patch' },
  { label: '活动', value: 'event' },
  { label: '评测', value: 'review' },
  { label: '专栏', value: 'column' },
];

// 状态
const router = useRouter();

const activeCategory = ref('all');
const keyword = ref('');
const loading = ref(false);

const topNews = ref<NewsItem[]>([]);
const newsList = ref<NewsItem[]>([]);
const hotNews = ref<NewsItem[]>([]);

const pagination = reactive<Pagination>({
  page: 1,
  pageSize: 10,
  total: 0,
});

// 构造列表查询参数
const buildListParams = () => ({
  category: activeCategory.value === 'all' ? undefined : activeCategory.value,
  keyword: keyword.value || undefined,
  page: pagination.page,
  pageSize: pagination.pageSize,
});

// 只负责列表的请求
const fetchNewsList = async () => {
  loading.value = true;
  try {
    const params = buildListParams();
    const res = await gameApi.fetchNews(params);
    newsList.value = res.items;
    pagination.total = res.total;
  } catch (error) {
    console.error('Failed to fetch news list:', error);
    newsList.value = [];
  } finally {
    loading.value = false;
  }
};

// 头条和热门（不随分页变化）
const fetchTopAndHotNews = async () => {
  try {
    const [topRes, hotRes] = await Promise.all([
      gameApi.fetchTopNews(activeCategory.value),
      gameApi.fetchHotTopics(),
    ]);
    topNews.value = topRes || [];
    hotNews.value = hotRes || [];
  } catch (error) {
    console.error('Failed to fetch top/hot news:', error);
    topNews.value = [];
    hotNews.value = [];
  }
};

// 统一刷新入口
const refreshNews = async (options: { reloadTopAndHot?: boolean } = {}) => {
  const { reloadTopAndHot = false } = options;
  if (reloadTopAndHot) {
    await fetchTopAndHotNews();
  }
  await fetchNewsList();
};

// 分类切换
const handleCategoryChange = (category: string) => {
  if (activeCategory.value === category) return;
  activeCategory.value = category;
  pagination.page = 1;
  void refreshNews({ reloadTopAndHot: true });
};

// 搜索防抖
let searchTimeout: ReturnType<typeof setTimeout> | null = null;

const handleSearch = () => {
  if (searchTimeout) clearTimeout(searchTimeout);
  searchTimeout = setTimeout(() => {
    pagination.page = 1;
    void refreshNews({ reloadTopAndHot: true });
  }, 400);
};

// 点热门标签快速搜索
const handleQuickTagClick = (tag: string) => {
  keyword.value = tag;
  pagination.page = 1;
  void refreshNews({ reloadTopAndHot: true });
};

// 分页
const handlePageChange = (newPage: number) => {
  if (newPage < 1 || newPage > totalPages.value || newPage === pagination.page) {
    return;
  }
  pagination.page = newPage;
  void fetchNewsList();
};

// 跳转详情
const goToNewsDetail = (id: number) => {
  router.push(`/game/news/${id}`);
};

// 计算属性
const totalPages = computed(() =>
    pagination.total > 0
        ? Math.ceil(pagination.total / pagination.pageSize)
        : 1,
);

// 日期格式
const formatCompactDate = (dateStr: string) => {
  if (!dateStr) return '未知日期';
  const date = new Date(dateStr);
  if (Number.isNaN(date.getTime())) return '未知日期';
  return date.toLocaleDateString('zh-CN', {
    month: 'numeric',
    day: 'numeric',
  });
};

// 初始加载
onMounted(() => {
  void refreshNews({ reloadTopAndHot: true });
});
</script>

<style scoped>
/* 隐藏滚动条但保留功能 */
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
