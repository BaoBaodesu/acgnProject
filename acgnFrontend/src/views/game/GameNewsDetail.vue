<template>
  <div class="min-h-screen bg-gray-50 py-8">
    <!-- 加载骨架 -->
    <div
        v-if="loading"
        class="container mx-auto max-w-4xl px-4"
    >
      <div class="animate-pulse space-y-4" role="status" aria-label="正在加载新闻内容">
        <div class="h-6 w-24 rounded bg-gray-200"></div>
        <div class="h-10 w-full rounded bg-gray-200"></div>
        <div class="h-4 w-1/3 rounded bg-gray-200"></div>
        <div class="h-48 w-full rounded bg-gray-200"></div>
      </div>
    </div>

    <!-- 加载失败 / 未找到 -->
    <div
        v-else-if="!newsItem"
        class="container mx-auto max-w-4xl px-4 text-center"
    >
      <p class="text-xl text-gray-700">
        {{ errorMessage || '抱歉，找不到该新闻内容。' }}
      </p>
      <button
          type="button"
          @click="goBack"
          class="mt-4 text-sm font-semibold text-red-600 hover:text-red-700 hover:underline"
      >
        返回新闻列表
      </button>
    </div>

    <!-- 正文内容 -->
    <div
        v-else
        class="container mx-auto max-w-4xl px-4"
    >
      <!-- 顶部：返回 + 标题区 -->
      <header class="mb-6 flex flex-col">
        <button
            type="button"
            @click="goBack"
            class="mb-4 flex w-fit items-center text-sm font-semibold text-red-600 transition-colors hover:text-red-700"
        >
          <svg
              xmlns="http://www.w3.org/2000/svg"
              class="mr-1 h-4 w-4"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
              stroke-width="2"
          >
            <path
                stroke-linecap="round"
                stroke-linejoin="round"
                d="M15 19l-7-7 7-7"
            />
          </svg>
          返回
        </button>

        <h1 class="text-3xl font-extrabold leading-snug text-gray-900 md:text-4xl">
          {{ newsItem.title }}
        </h1>
        <p
            v-if="newsItem.subtitle"
            class="mt-2 text-lg font-medium text-gray-600 md:text-xl"
        >
          {{ newsItem.subtitle }}
        </p>
      </header>

      <!-- 元信息：来源 / 时间 / 关联游戏 -->
      <section
          class="mb-8 flex flex-wrap items-center gap-x-4 gap-y-2 border-b border-gray-200 pb-4 text-sm text-gray-500"
      >
        <span>
          来源:
          <span class="font-semibold text-gray-800">{{ newsItem.source }}</span>
        </span>
        <span>
          发布于: {{ formatDate(newsItem.publishDate) }}
        </span>

        <div
            v-if="hasAssociatedGames"
            class="flex flex-wrap gap-2"
        >
          <span class="font-medium text-gray-700">关联游戏:</span>
          <button
              v-for="game in newsItem.associatedGames"
              :key="game.id"
              type="button"
              @click="goToGameDetail(game.id)"
              class="rounded-full bg-gray-100 px-3 py-1 text-xs font-semibold text-blue-600 transition-colors hover:bg-blue-50 hover:text-blue-700"
          >
            {{ game.name }}
          </button>
        </div>
      </section>

      <!-- 正文 -->
      <article class="text-lg leading-relaxed text-gray-800">
        <!-- 如果后续改用富文本组件，可以直接替换下面这一块 -->
        <!-- <BaseRichText :content="newsItem.content" /> -->
        <div
            class="prose max-w-none"
            v-html="newsItem.content"
        ></div>

        <div class="mt-12 border-t border-gray-200 pt-6">
          <a
              v-if="newsItem.sourceUrl"
              :href="newsItem.sourceUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="inline-flex items-center rounded-lg bg-red-600 px-5 py-2 text-base font-bold text-white transition-colors hover:bg-red-700"
          >
            查看原文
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

      <!-- 评论区占位 -->
      <section class="mt-16">
        <h2 class="mb-6 text-2xl font-bold text-gray-900">
          评论
        </h2>

        <!-- 之后可以替换为通用 BaseCommentSection -->
        <!-- <BaseCommentSection :topic-id="newsItem.id" type="game-news" /> -->
        <div class="rounded-xl border border-gray-100 bg-gray-50 p-6 text-sm text-gray-600">
          [评论组件占位：后续接入加载、提交、展示评论功能]
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import gameApi from '@/api/gameApi';

// --- 类型定义 ---
interface GameBadge {
  id: number;
  name: string;
}

interface NewsDetail {
  id: number;
  title: string;
  subtitle?: string;
  source: string;
  publishDate: string;
  content: string; // HTML 或 Markdown 内容
  sourceUrl?: string;
  associatedGames?: GameBadge[];
}

// --- State Management ---
const route = useRoute();
const router = useRouter();

const newsItem = ref<NewsDetail | null>(null);
const loading = ref(false);
const errorMessage = ref('');

// 当前新闻 ID
const newsId = computed(() => {
  const raw = route.params.id;
  const num = Number(raw);
  return Number.isNaN(num) ? 0 : num;
});

// 是否存在关联游戏
const hasAssociatedGames = computed(
    () => !!newsItem.value?.associatedGames && newsItem.value.associatedGames.length > 0,
);

// --- Data Fetching ---
const fetchDetail = async (id: number) => {
  if (!id) {
    newsItem.value = null;
    errorMessage.value = '无效的新闻 ID。';
    return;
  }

  loading.value = true;
  newsItem.value = null;
  errorMessage.value = '';

  try {
    const data = await gameApi.fetchNewsDetail(id);
    if (!data) {
      newsItem.value = null;
      errorMessage.value = '抱歉，找不到该新闻内容。';
    } else {
      newsItem.value = data;
      // 确保页面回到顶部
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  } catch (error) {
    console.error(`Failed to fetch news detail for ID ${id}:`, error);
    newsItem.value = null;
    errorMessage.value = '加载新闻内容时出现问题，请稍后重试。';
  } finally {
    loading.value = false;
  }
};

// --- Lifecycle & Watchers ---
onMounted(() => {
  fetchDetail(newsId.value);
});

// 监听路由参数变化，处理复用
watch(newsId, (newId) => {
  fetchDetail(newId);
});

// --- Utility Functions ---
const goBack = () => {
  // 如果有浏览历史，则后退；否则回到新闻列表首页
  if (window.history.length > 1) {
    router.go(-1);
  } else {
    router.push('/game/news');
  }
};

const goToGameDetail = (gameId: number) => {
  router.push(`/game/${gameId}`);
};

const formatDate = (dateStr: string) => {
  if (!dateStr) return '未知日期';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return '未知日期';
  return d.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  });
};
</script>

<style>
/* Prose 基础样式，增强正文可读性 */
.prose {
  font-size: 1rem;
  line-height: 1.8;
  color: #1f2933;
}

.prose h2 {
  font-size: 1.5rem;
  font-weight: 700;
  margin-top: 1.75em;
  margin-bottom: 0.8em;
  border-left: 4px solid #dc2626;
  padding-left: 1rem;
}

.prose h3 {
  font-size: 1.25rem;
  font-weight: 600;
  margin-top: 1.5em;
  margin-bottom: 0.6em;
}

.prose p {
  margin-bottom: 1em;
}

.prose a {
  color: #2563eb;
  text-decoration: underline;
  text-underline-offset: 2px;
}

.prose ul,
.prose ol {
  padding-left: 1.4em;
  margin-bottom: 1em;
}

.prose li {
  margin-bottom: 0.25em;
}

.prose blockquote {
  margin: 1.5em 0;
  padding-left: 1em;
  border-left: 4px solid #e5e7eb;
  color: #4b5563;
  font-style: italic;
}

.prose img {
  max-width: 100%;
  height: auto;
  border-radius: 0.5rem;
  margin-top: 1.5em;
  margin-bottom: 1.5em;
}
</style>
