<template>
  <div>
    <section
      class="group relative mb-12 aspect-[21/9] overflow-hidden rounded-2xl bg-gray-200 shadow-xl md:aspect-[21/8]"
    >
      <div v-if="bannerLoading" class="absolute inset-0 animate-pulse bg-gray-300" />
      <template v-else-if="banners.length > 0 && currentBanner">
        <!-- 多层横幅叠放，用 opacity 做淡入淡出 -->
        <div
          v-for="(banner, idx) in banners"
          :key="banner.id"
          class="absolute inset-0 transition-opacity duration-700 ease-in-out"
          :class="idx === currentBannerIndex ? 'opacity-100 z-0' : 'opacity-0 pointer-events-none z-0'"
        >
          <img :src="banner.imageUrl" class="h-full w-full object-cover" alt="Banner">
          <div
            class="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent md:bg-gradient-to-r md:from-black/80 md:via-black/30 md:to-transparent"
          />
        </div>

        <div
          class="absolute bottom-0 left-0 z-10 w-full p-6 md:bottom-auto md:top-1/2 md:w-1/2 md:-translate-y-1/2 md:p-12 lg:w-2/5"
        >
          <h2 class="text-2xl font-black leading-tight text-white drop-shadow-lg md:text-4xl lg:text-5xl">
            {{ currentBanner.title }}
          </h2>
          <p class="mt-2 line-clamp-2 text-sm font-medium text-gray-200 md:mt-4 md:text-lg">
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
          class="absolute left-4 top-1/2 z-10 hidden -translate-y-1/2 rounded-full bg-black/30 p-2 text-white backdrop-blur-sm transition hover:bg-white hover:text-red-600 group-hover:flex"
          @click.stop="prevBanner"
        >
          <ChevronLeftIcon class="h-8 w-8" />
        </button>
        <button
          type="button"
          class="absolute right-4 top-1/2 z-10 hidden -translate-y-1/2 rounded-full bg-black/30 p-2 text-white backdrop-blur-sm transition hover:bg-white hover:text-red-600 group-hover:flex"
          @click.stop="nextBanner"
        >
          <ChevronRightIcon class="h-8 w-8" />
        </button>

        <div class="absolute bottom-4 left-1/2 z-10 flex -translate-x-1/2 gap-2">
          <button
            v-for="(banner, idx) in banners"
            :key="banner.id"
            type="button"
            class="h-1.5 rounded-full transition-all duration-300"
            :class="idx === currentBannerIndex ? 'w-8 bg-red-600' : 'w-2 bg-white/50 hover:bg-white'"
            @click="currentBannerIndex = idx"
          />
        </div>
      </template>
    </section>

    <section class="mb-16">
      <div class="mb-6 flex items-center gap-3">
        <div class="h-8 w-1.5 rounded-full bg-red-600" />
        <h2 class="text-2xl font-extrabold text-gray-900">
          最新动态
        </h2>
      </div>

      <div class="grid gap-6 md:grid-cols-3">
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

        <div
          class="flex flex-col rounded-2xl bg-white p-6 shadow-sm ring-1 ring-gray-100 md:col-span-2 lg:col-span-2"
        >
          <div class="mb-4 flex gap-6 border-b border-gray-100 pb-2">
            <button
              type="button"
              class="relative text-sm font-bold transition-colors"
              :class="activeUpdateTab === 'news' ? 'text-red-600' : 'text-gray-400 hover:text-gray-600'"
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
              :class="activeUpdateTab === 'featured' ? 'text-red-600' : 'text-gray-400 hover:text-gray-600'"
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
                v-for="news in visibleNews"
                :key="news.id"
                class="group flex cursor-pointer items-center justify-between rounded-lg p-3 transition-colors hover:bg-red-50"
                @click="router.push(`/game/news/${news.id}`)"
              >
                <div class="flex flex-col gap-1">
                  <span class="text-xs font-bold text-gray-400 group-hover:text-red-500">
                    {{ formatDate(news.publishDate) }}
                  </span>
                  <h4 class="line-clamp-1 font-semibold text-gray-800 group-hover:text-red-700">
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
            <div v-else class="py-8 text-center text-gray-400">
              暂无数据
            </div>
          </div>

          <div class="mt-2 text-right">
            <router-link to="/game/news" class="text-xs font-bold text-red-600 hover:underline">
              查看全部新闻 >
            </router-link>
          </div>
        </div>
      </div>
    </section>

    <section class="mb-16">
      <GameSection
        title="发现游戏"
        subtitle="探索下一款你的最爱"
        :games="gamesList"
        :loading="gameListLoading"
        :tabs="[
          { label: '热门推荐', value: 'popular' },
          { label: '即将发售', value: 'upcoming' },
          { label: '最近上架', value: 'recent' },
        ]"
        :active-tab="activeGameTab"
        @update:activeTab="activeGameTab = $event as any"
        @card-click="(id) => router.push(`/game/${id}`)"
        more-link="/game/list"
      />
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ChevronLeftIcon, ChevronRightIcon } from '@heroicons/vue/24/solid';
import GameSection from '@/components/game/GameSection.vue';
import gameApi from '@/api/gameApi';
import { toAbsoluteUrl } from '@/api/animeApi';
import { toIdString } from '@/js/id';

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
  id: string;
  title: string;
  publishDate: string;
  associatedGame: {
    id: number;
    name: string;
  };
}

interface GameBrief {
  id: number;
  title: string;
  coverUrl: string;
  releaseDate?: string;
  descrBrief?: string;
}

const router = useRouter();

const banners = ref<Banner[]>([]);
const currentBannerIndex = ref(0);
const bannerLoading = ref(true);

const monthlyHighlight = ref<MonthlyHighlight | null>(null);
const recentNews = ref<NewsItem[]>([]);
const activeUpdateTab = ref<'news' | 'featured'>('news');

const activeGameTab = ref<'popular' | 'upcoming' | 'recent'>('popular');
const gamesList = ref<GameBrief[]>([]);
const gameListLoading = ref(false);

const normalizeBanner = (game: GameBrief): Banner => {
  const cover = toAbsoluteUrl((game as any)?.coverBannerUrl || game?.coverUrl || '');
  return {
    id: Number(game?.id || 0),
    imageUrl: cover,
    title: game?.title || '',
    subtitle: game?.descrBrief || '',
    link: `/game/${game?.id}`,
  };
};

const normalizeMonthlyHighlight = (payload: any): MonthlyHighlight | null => {
  const game = payload?.highlightGame;
  if (!game?.id) {
    return null;
  }
  return {
    id: Number(game.id),
    title: game.title || '',
    subtitle: payload?.summary || game.descrBrief || '',
    coverUrl: toAbsoluteUrl(game.coverUrl || ''),
    link: `/game/${game.id}`,
  };
};

const normalizeNewsItem = (item: any): NewsItem => {
  const firstGame = Array.isArray(item?.associatedGames) ? item.associatedGames[0] : null;
  return {
    id: toIdString(item?.id),
    title: item?.title || '',
    publishDate: item?.publishDate || '',
    associatedGame: {
      id: Number(firstGame?.id || 0),
      name: firstGame?.name || '行业新闻',
    },
  };
};

const initData = async () => {
  bannerLoading.value = true;
  try {
    const [bannerData, highlightData, newsData] = await Promise.all([
      gameApi.fetchFeaturedBanners(),
      gameApi.fetchMonthlyHighlight(),
      gameApi.fetchRecentNews({ page: 1, pageSize: 4 }),
    ]);

    banners.value = Array.isArray(bannerData)
      ? bannerData.map(normalizeBanner).filter((item) => item.id > 0)
      : [];
    monthlyHighlight.value = normalizeMonthlyHighlight(highlightData);
    recentNews.value = Array.isArray(newsData) ? newsData.map(normalizeNewsItem) : [];
  } catch (error) {
    console.error(error);
    banners.value = [];
    monthlyHighlight.value = null;
    recentNews.value = [];
  } finally {
    bannerLoading.value = false;
  }

  await fetchGameList(activeGameTab.value);
};

const fetchGameList = async (mode: string) => {
  gameListLoading.value = true;
  gamesList.value = [];
  try {
    gamesList.value = await gameApi.fetchGamesListMock(mode);
  } catch (error) {
    console.error(error);
  } finally {
    gameListLoading.value = false;
  }
};

const nextBanner = () => {
  if (!banners.value.length) {
    return;
  }
  currentBannerIndex.value = (currentBannerIndex.value + 1) % banners.value.length;
};

const prevBanner = () => {
  if (!banners.value.length) {
    return;
  }
  currentBannerIndex.value =
    (currentBannerIndex.value - 1 + banners.value.length) % banners.value.length;
};

const goToBanner = (link: string) => router.push(link);

const formatDate = (value: string) => {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
};

watch(activeGameTab, (value) => {
  void fetchGameList(value);
});

let bannerTimer: ReturnType<typeof setInterval> | null = null;

onMounted(() => {
  void initData();
  bannerTimer = setInterval(nextBanner, 6000);
});

onBeforeUnmount(() => {
  if (!bannerTimer) {
    return;
  }
  clearInterval(bannerTimer);
  bannerTimer = null;
});

const currentBanner = computed(() => banners.value[currentBannerIndex.value] || null);

const visibleNews = computed(() =>
  activeUpdateTab.value === 'featured'
    ? recentNews.value.slice(0, 4).reverse()
    : recentNews.value.slice(0, 4),
);
</script>
