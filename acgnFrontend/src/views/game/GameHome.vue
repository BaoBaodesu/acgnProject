<template>
  <div>
    <!-- Hero Banner -->
    <section
        class="group relative mb-12 aspect-[21/9] overflow-hidden rounded-2xl bg-gray-200 shadow-xl md:aspect-[21/8]"
    >
      <div
          v-if="bannerLoading"
          class="absolute inset-0 animate-pulse bg-gray-300"
      />
      <template v-else-if="banners.length > 0">
        <div
            :key="currentBanner.id"
            class="absolute inset-0 transition-transform duration-700 ease-in-out"
        >
          <img
              :src="currentBanner.imageUrl"
              class="h-full w-full object-cover"
              alt="Banner"
          >
          <div
              class="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent md:bg-gradient-to-r md:from-black/80 md:via-black/30 md:to-transparent"
          />
        </div>

        <div
            class="absolute bottom-0 left-0 w-full p-6 md:bottom-auto md:top-1/2 md:w-1/2 md:-translate-y-1/2 md:p-12 lg:w-2/5"
        >
          <h2
              class="text-2xl font-black leading-tight text-white drop-shadow-lg md:text-4xl lg:text-5xl"
          >
            {{ currentBanner.title }}
          </h2>
          <p
              class="mt-2 line-clamp-2 text-sm font-medium text-gray-200 md:mt-4 md:text-lg"
          >
            {{ currentBanner.subtitle }}
          </p>
          <button
              type="button"
              class="mt-4 rounded-full bg-red-600 px-6 py-2.5 text-sm font-bold text-white shadow-lg transition-transform hover:scale-105 hover:bg-red-700 active:scale-95 md:mt-6"
              @click="goToBanner(currentBanner.link)"
          >
            了解更多
          </button>
        </div>

        <button
            type="button"
            class="absolute left-4 top-1/2 hidden -translate-y-1/2 rounded-full bg-black/30 p-2 text-white backdrop-blur-sm transition hover:bg-white hover:text-red-600 group-hover:flex"
            @click.stop="prevBanner"
        >
          <ChevronLeftIcon class="h-8 w-8" />
        </button>
        <button
            type="button"
            class="absolute right-4 top-1/2 hidden -translate-y-1/2 rounded-full bg-black/30 p-2 text-white backdrop-blur-sm transition hover:bg-white hover:text-red-600 group-hover:flex"
            @click.stop="nextBanner"
        >
          <ChevronRightIcon class="h-8 w-8" />
        </button>

        <div
            class="absolute bottom-4 left-1/2 flex -translate-x-1/2 gap-2"
        >
          <button
              v-for="(b, idx) in banners"
              :key="b.id"
              type="button"
              class="h-1.5 rounded-full transition-all duration-300"
              :class="idx === currentBannerIndex
              ? 'w-8 bg-red-600'
              : 'w-2 bg-white/50 hover:bg-white'"
              @click="currentBannerIndex = idx"
          />
        </div>
      </template>
    </section>

    <!-- 最新动态 -->
    <section class="mb-16">
      <div class="mb-6 flex items-center gap-3">
        <div class="h-8 w-1.5 rounded-full bg-red-600" />
        <h2 class="text-2xl font-extrabold text-gray-900">
          最新动态
        </h2>
      </div>

      <div class="grid gap-6 md:grid-cols-3">
        <!-- 左侧 Featured -->
        <div class="md:col-span-1 lg:col-span-1">
          <div
              v-if="!monthlyHighlight"
              class="h-full min-h-[280px] animate-pulse rounded-2xl bg-gray-200"
          />
          <router-link
              v-else
              :to="monthlyHighlight.link"
              class="group relative block h-full min-h-[280px] overflow-hidden rounded-2xl bg-gray-900 shadow-md transition-shadow hover:shadow-xl"
          >
            <img
                :src="monthlyHighlight.coverUrl"
                class="h-full w-full object-cover opacity-80 transition-transform duration-500 group-hover:scale-105 group-hover:opacity-100"
                alt="highlight"
            >
            <div
                class="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black via-black/60 to-transparent p-6 text-white"
            >
              <span
                  class="mb-2 inline-block rounded bg-red-600 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider"
              >
                Featured
              </span>
              <h3 class="text-xl font-bold leading-tight">
                {{ monthlyHighlight.title }}
              </h3>
              <p class="mt-1 line-clamp-2 text-sm text-gray-300">
                {{ monthlyHighlight.subtitle }}
              </p>
            </div>
          </router-link>
        </div>

        <!-- 右侧新闻列表 -->
        <div
            class="flex flex-col rounded-2xl bg-white p-6 shadow-sm ring-1 ring-gray-100 md:col-span-2 lg:col-span-2"
        >
          <div class="mb-4 flex gap-6 border-b border-gray-100 pb-2">
            <button
                type="button"
                class="relative text-sm font-bold transition-colors"
                :class="activeUpdateTab === 'news'
                ? 'text-red-600'
                : 'text-gray-400 hover:text-gray-600'"
                @click="activeUpdateTab = 'news'"
            >
              最新资讯
              <span
                  v-if="activeUpdateTab === 'news'"
                  class="absolute -bottom-2.5 left-0 h-0.5 w-full bg-red-600"
              />
            </button>
            <button
                type="button"
                class="relative text-sm font-bold transition-colors"
                :class="activeUpdateTab === 'featured'
                ? 'text-red-600'
                : 'text-gray-400 hover:text-gray-600'"
                @click="activeUpdateTab = 'featured'"
            >
              编辑精选
              <span
                  v-if="activeUpdateTab === 'featured'"
                  class="absolute -bottom-2.5 left-0 h-0.5 w-full bg-red-600"
              />
            </button>
          </div>

          <div class="flex-1 space-y-1">
            <template v-if="recentNews.length">
              <div
                  v-for="news in recentNews.slice(0, 4)"
                  :key="news.id"
                  class="group flex cursor-pointer items-center justify-between rounded-lg p-3 transition-colors hover:bg-red-50"
                  @click="router.push(`/game/news/${news.id}`)"
              >
                <div class="flex flex-col gap-1">
                  <span
                      class="text-xs font-bold text-gray-400 group-hover:text-red-500"
                  >
                    {{ new Date(news.publishDate).toLocaleDateString() }}
                  </span>
                  <h4
                      class="line-clamp-1 font-semibold text-gray-800 group-hover:text-red-700"
                  >
                    {{ news.title }}
                  </h4>
                </div>
                <span
                    class="ml-4 hidden shrink-0 rounded-full bg-gray-100 px-2 py-1 text-xs font-medium text-gray-500 md:inline-block"
                >
                  {{ news.associatedGame.name }}
                </span>
              </div>
            </template>
            <div
                v-else
                class="py-8 text-center text-gray-400"
            >
              暂无数据
            </div>
          </div>

          <div class="mt-2 text-right">
            <router-link
                to="/game/news"
                class="text-xs font-bold text-red-600 hover:underline"
            >
              查看全部新闻 >
            </router-link>
          </div>
        </div>
      </div>
    </section>

    <!-- 发现游戏 -->
    <section class="mb-16">
      <GameSection
          title="发现游戏"
          subtitle="探索下一款你的最爱"
          :games="gamesList"
          :loading="gameListLoading"
          :tabs="[
          { label: '热门推荐', value: 'popular' },
          { label: '即将发售', value: 'upcoming' },
          { label: '最近上架', value: 'recent' }
        ]"
          :active-tab="activeGameTab"
          @update:activeTab="activeGameTab = $event as any"
          @card-click="(id) => router.push(`/game/${id}`)"
          more-link="/game/list"
      />
    </section>

    <!-- 底部：按平台浏览 + 补丁 & Mod -->
    <div class="grid gap-8 lg:grid-cols-2">
      <section>
        <div class="mb-5 flex items-center gap-3">
          <div class="h-6 w-1 rounded-full bg-gray-800" />
          <h3 class="text-xl font-extrabold text-gray-900">
            按平台浏览
          </h3>
        </div>
        <div class="grid grid-cols-2 gap-4 sm:grid-cols-2">
          <router-link
              v-for="p in PLATFORM_ENTRIES"
              :key="p.code"
              :to="`/game/platform/${p.code}`"
              class="group relative flex aspect-video flex-col items-center justify-center overflow-hidden rounded-xl shadow-sm transition-all duration-300 hover:-translate-y-1 hover:shadow-lg"
              :class="p.theme"
          >
            <div class="z-10 text-center">
              <span class="text-xl font-black tracking-wider">
                {{ p.name }}
              </span>
              <p class="mt-1 text-xs font-medium opacity-80">
                点击进入专区
              </p>
            </div>
            <div
                class="absolute -bottom-4 -right-4 rotate-[-15deg] opacity-20 transition-transform duration-500 group-hover:scale-110 group-hover:opacity-30"
            >
              <div class="h-24 w-24 rounded-full bg-white" />
            </div>
          </router-link>
        </div>
      </section>

      <section>
        <div class="mb-5 flex items-center gap-3">
          <div class="h-6 w-1 rounded-full bg-gray-800" />
          <h3 class="text-xl font-extrabold text-gray-900">
            补丁 &amp; Mod 速递
          </h3>
        </div>

        <div class="rounded-xl bg-white p-1 shadow-sm ring-1 ring-gray-100">
          <div
              v-if="recentPatchMods.length === 0"
              class="p-4 text-center text-gray-400"
          >
            Loading...
          </div>
          <div
              v-else
              class="divide-y divide-gray-100"
          >
            <a
                v-for="item in recentPatchMods"
                :key="item.id"
                :href="item.downloadUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="group flex items-center justify-between px-5 py-4 transition-colors hover:bg-gray-50"
            >
              <div class="flex flex-col gap-0.5">
                <span
                    class="line-clamp-1 text-sm font-bold text-gray-800 group-hover:text-red-600"
                >
                  {{ item.title }}
                </span>
                <span class="text-xs text-gray-500">
                  {{ item.associatedGame.name }} ·
                  {{ new Date(item.updatedAt).toLocaleDateString() }}
                </span>
              </div>
              <div
                  class="text-gray-300 transition-transform group-hover:translate-x-1 group-hover:text-red-500"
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
                      d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"
                  />
                </svg>
              </div>
            </a>
          </div>
          <div
              class="border-t border-gray-100 bg-gray-50 px-5 py-3 text-center"
          >
            <router-link
                to="/game/patches"
                class="text-xs font-bold text-gray-600 hover:text-red-600"
            >
              查看全部补丁 >
            </router-link>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import {
  ref,
  onMounted,
  watch,
  computed,
  onBeforeUnmount,
} from 'vue';
import { useRouter } from 'vue-router';
import GameSection from '@/components/game/GameSection.vue';
import {
  ChevronLeftIcon,
  ChevronRightIcon,
} from '@heroicons/vue/24/solid';

interface Banner {
  id: number;
  imageUrl: string;
  title: string;
  subtitle: string;
  link: string;
}

interface MonthlyHighlight {
  id: number;
  title: string;
  subtitle: string;
  coverUrl: string;
  link: string;
}

interface NewsItem {
  id: number;
  title: string;
  publishDate: string;
  associatedGame: { id: number; name: string };
}

interface GameBrief {
  id: number;
  title: string;
  coverUrl: string;
  releaseDate?: string;
  platforms?: { code: string; name: string }[];
}

interface PatchModItem {
  id: number;
  title: string;
  associatedGame: { id: number; name: string };
  updatedAt: string;
  downloadUrl: string;
}

// 平台入口配置
const PLATFORM_ENTRIES = [
  {
    code: 'steam',
    name: 'Steam',
    theme: 'bg-[#171a21] text-white hover:bg-[#2a475e]',
  },
  {
    code: 'ps',
    name: 'PlayStation',
    theme: 'bg-[#003087] text-white hover:bg-[#00439c]',
  },
  {
    code: 'xbox',
    name: 'Xbox',
    theme: 'bg-[#107c10] text-white hover:bg-[#159415]',
  },
  {
    code: 'nintendo',
    name: 'Nintendo',
    theme: 'bg-[#e60012] text-white hover:bg-[#ff1a2e]',
  },
];

// --- Mock API ---
const gameApi = {
  fetchFeaturedBanners: async () =>
      new Promise<Banner>((resolve) =>
          setTimeout(
              () =>
                  resolve([
                    {
                      id: 1,
                      imageUrl:
                          'https://images.unsplash.com/photo-1550745165-9bc0b252726f?auto=format&fit=crop&q=80&w=2070',
                      title: '探索未知的复古世界',
                      subtitle: '《像素编年史》现已发售，由你书写传奇',
                      link: '/game/1001',
                    },
                    {
                      id: 2,
                      imageUrl:
                          'https://images.unsplash.com/photo-1538481199705-c710c4e965fc?auto=format&fit=crop&q=80&w=2070',
                      title: '赛博朋克 2077 2.1 版本更新',
                      subtitle: '地铁系统上线，重返夜之城',
                      link: '/game/news/202',
                    },
                    {
                      id: 3,
                      imageUrl:
                          'https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&q=80&w=2070',
                      title: 'E3 游戏展精彩回顾',
                      subtitle: '盘点那些令人期待的独立游戏新作',
                      link: '/game/news/303',
                    },
                  ] as unknown as Banner[]),
              800,
          ),
      ),

  fetchMonthlyHighlight: async () =>
      new Promise<MonthlyHighlight>((resolve) =>
          setTimeout(
              () =>
                  resolve({
                    id: 99,
                    title: '2025 年 12 月新作前瞻',
                    subtitle: '年度压轴大作抢先看！包含《GTA 6》最新实机演示解析。',
                    coverUrl:
                        'https://images.unsplash.com/photo-1493711662062-fa541adb3fc8?auto=format&fit=crop&q=80&w=1600',
                    link: '/game/list?status=upcoming&date=2025-12',
                  }),
              600,
          ),
      ),

  fetchRecentNews: async () =>
      new Promise<NewsItem[]>((resolve) =>
          setTimeout(
              () =>
                  resolve([
                    {
                      id: 10,
                      title: '《艾尔登法环》DLC "黄金树之影" 发售日确定',
                      publishDate: '2025-12-04',
                      associatedGame: { id: 201, name: '艾尔登法环' },
                    },
                    {
                      id: 11,
                      title: 'Steam 冬季特卖将于下周开启，准备好钱包了吗？',
                      publishDate: '2025-12-03',
                      associatedGame: { id: 301, name: 'Steam' },
                    },
                    {
                      id: 12,
                      title: 'TGA 2025 年度最佳游戏提名名单公布',
                      publishDate: '2025-12-02',
                      associatedGame: { id: 0, name: '业界新闻' },
                    },
                    {
                      id: 13,
                      title: '《黑神话：悟空》销量突破 2000 万份',
                      publishDate: '2025-12-01',
                      associatedGame: { id: 404, name: '黑神话：悟空' },
                    },
                  ]),
              600,
          ),
      ),

  fetchGamesListMock: async () =>
      new Promise<GameBrief[]>((resolve) =>
          setTimeout(
              () =>
                  resolve(
                      Array.from({ length: 8 }).map((_, i) => ({
                        id: i + 100,
                        title: `示例游戏标题 ${i + 1}`,
                        coverUrl:
                            'https://images.unsplash.com/photo-1552820728-8b83bb6b773f?auto=format&fit=crop&q=80&w=600&h=800',
                        releaseDate: '2025-01-15',
                        platforms: [
                          { code: 'Switch', name: 'Switch' },
                          { code: 'PC', name: 'PC' },
                        ],
                      })),
                  ),
              1000,
          ),
      ),

  fetchRecentPatchMods: async () =>
      new Promise<PatchModItem[]>((resolve) =>
          setTimeout(
              () =>
                  resolve([
                    {
                      id: 1,
                      title: '高清材质包 4K Texture Pack',
                      associatedGame: { id: 501, name: '上古卷轴5' },
                      updatedAt: '2025-12-04',
                      downloadUrl: '#',
                    },
                    {
                      id: 2,
                      title: 'SteamDeck 电池寿命优化补丁',
                      associatedGame: { id: 502, name: 'Steam Deck' },
                      updatedAt: '2025-12-03',
                      downloadUrl: '#',
                    },
                    {
                      id: 3,
                      title: '汉化补丁 v1.2 (修正字体)',
                      associatedGame: { id: 503, name: '星空' },
                      updatedAt: '2025-12-02',
                      downloadUrl: '#',
                    },
                    {
                      id: 4,
                      title: '无主之地3：乱斗模式 Mod',
                      associatedGame: { id: 504, name: '无主之地3' },
                      updatedAt: '2025-12-01',
                      downloadUrl: '#',
                    },
                    {
                      id: 5,
                      title: '帧数解锁工具',
                      associatedGame: { id: 505, name: '艾尔登法环' },
                      updatedAt: '2025-11-30',
                      downloadUrl: '#',
                    },
                  ]),
              800,
          ),
      ),
};

const router = useRouter();

// Hero Banner
const banners = ref<Banner[]>([]);
const currentBannerIndex = ref(0);
const bannerLoading = ref(true);

// Updates Section
const monthlyHighlight = ref<MonthlyHighlight | null>(null);
const recentNews = ref<NewsItem[]>([]);
const activeUpdateTab = ref<'news' | 'featured'>('news');

// Games Section
const activeGameTab = ref<'popular' | 'upcoming' | 'recent'>('popular');
const gamesList = ref<GameBrief[]>([]);
const gameListLoading = ref(false);

// Bottom Section
const recentPatchMods = ref<PatchModItem[]>([]);

// 数据初始化
const initData = async () => {
  const [bannerData, highlightData, newsData, patchData] = await Promise.all([
    gameApi.fetchFeaturedBanners(),
    gameApi.fetchMonthlyHighlight(),
    gameApi.fetchRecentNews(),
    gameApi.fetchRecentPatchMods(),
  ]);

  banners.value = bannerData as unknown as Banner[];
  bannerLoading.value = false;

  monthlyHighlight.value = highlightData;
  recentNews.value = newsData;
  recentPatchMods.value = patchData;

  fetchGameList('popular');
};

const fetchGameList = async (mode: string) => {
  gameListLoading.value = true;
  gamesList.value = [];
  try {
    void mode;
    gamesList.value = await gameApi.fetchGamesListMock();
  } catch (e) {
    console.error(e);
  } finally {
    gameListLoading.value = false;
  }
};

// Banner 导航
const nextBanner = () => {
  if (banners.value.length) {
    currentBannerIndex.value =
        (currentBannerIndex.value + 1) % banners.value.length;
  }
};
const prevBanner = () => {
  if (banners.value.length) {
    currentBannerIndex.value =
        (currentBannerIndex.value - 1 + banners.value.length) %
        banners.value.length;
  }
};
const goToBanner = (link: string) => router.push(link);

// 监听 tab
watch(activeGameTab, (v) => {
  fetchGameList(v);
});

// 轮播定时器
let bannerTimer: ReturnType<typeof setInterval> | null = null;

onMounted(() => {
  void initData();
  bannerTimer = setInterval(nextBanner, 6000);
});

onBeforeUnmount(() => {
  if (bannerTimer) {
    clearInterval(bannerTimer);
    bannerTimer = null;
  }
});

const currentBanner = computed(
    () => banners.value[currentBannerIndex.value],
);
</script>
