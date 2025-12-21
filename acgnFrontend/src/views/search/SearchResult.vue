<template>
  <div class="min-h-screen bg-slate-950 text-slate-100">
    <!-- 顶部搜索栏 -->
    <div
      class="border-b border-slate-800 px-4 py-3 flex items-center gap-4 sticky top-0 bg-slate-950/95 backdrop-blur z-20"
    >
      <form class="flex-1 flex" @submit.prevent="handleSearchSubmit">
        <input
          v-model="q"
          type="text"
          class="flex-1 rounded-l-full bg-slate-900 border border-slate-700 px-4 py-2 text-sm focus:outline-none focus:border-blue-500"
          placeholder="搜索番剧 / 漫画 / 小说 / 游戏 / 音乐 / 用户"
        />
        <button
          type="submit"
          class="w-12 rounded-r-full bg-slate-800 flex items-center justify-center hover:bg-slate-700"
        >
          <MagnifyingGlassIcon class="w-5 h-5" />
        </button>
      </form>
      <div class="hidden md:flex items-center gap-2 text-xs text-slate-400">
        <span>参考 YouTube / B站 / niconico 搜索布局</span>
      </div>
    </div>

    <!-- Tabs -->
    <div class="border-b border-slate-800 px-4">
      <nav class="flex gap-4 overflow-x-auto text-sm">
        <button
          v-for="tab in tabOptions"
          :key="tab.key"
          class="py-3 border-b-2 transition-colors"
          :class="activeTab === tab.key ? 'border-blue-500 text-blue-400' : 'border-transparent text-slate-400 hover:text-slate-200'"
          @click="handleTabChange(tab.key)"
        >
          {{ tab.label }}
        </button>
      </nav>
    </div>

    <!-- Filters -->
    <div class="px-4 py-2 flex flex-wrap gap-3 text-xs text-slate-300 border-b border-slate-800">
      <div class="flex items-center gap-2">
        <span class="text-slate-400">排序:</span>
        <button
          v-for="opt in sortOptions"
          :key="opt.value"
          class="px-3 py-1 rounded-full border border-slate-700 hover:border-blue-500"
          :class="sort === opt.value ? 'bg-blue-900/40 text-blue-200 border-blue-500' : ''"
          @click="changeSort(opt.value)"
        >
          {{ opt.label }}
        </button>
      </div>
      <div class="flex items-center gap-2">
        <span class="text-slate-400">时间:</span>
        <button
          v-for="opt in timeOptions"
          :key="opt.value"
          class="px-3 py-1 rounded-full border border-slate-700 hover:border-blue-500"
          :class="timeRange === opt.value ? 'bg-blue-900/40 text-blue-200 border-blue-500' : ''"
          @click="changeTime(opt.value)"
        >
          {{ opt.label }}
        </button>
      </div>
    </div>

    <!-- Content -->
    <div class="px-4 py-4 space-y-6">
      <!-- 综合 -->
      <div v-if="activeTab === 'all'">
        <div v-if="resultAll?.topResult" class="bg-slate-900 border border-slate-800 rounded-xl p-4 mb-6">
          <div class="text-xs text-slate-400 mb-2">最佳匹配</div>
          <SearchContentCard :item="resultAll.topResult" highlight />
        </div>
        <SearchSection v-for="block in allBlocks" :key="block.key" :title="block.title" :items="block.items">
          <template #default="{ item }">
            <SearchContentCard :item="item" compact />
          </template>
        </SearchSection>
        <SearchSection title="相关用户" :items="resultAll?.userList">
          <template #default="{ item }">
            <SearchUserCard :item="item" />
          </template>
        </SearchSection>
      </div>

      <!-- 单类型内容 -->
      <div v-else-if="activeTab !== 'user'" class="space-y-4">
        <SearchContentCard v-for="item in list" :key="item.id" :item="item" />
        <div class="text-center" v-if="hasMore || loading">
          <button
            v-if="hasMore && !loading"
            class="px-4 py-2 rounded-lg bg-slate-800 hover:bg-slate-700"
            @click="loadMore"
          >
            加载更多
          </button>
          <div v-else-if="loading" class="text-slate-400 text-sm">加载中...</div>
          <div v-else class="text-slate-500 text-sm">没有更多了</div>
        </div>
      </div>
      <!-- 用户类型 -->
      <div v-else class="space-y-4">
        <SearchUserCard v-for="item in userList" :key="item.uid" :item="item" />
        <div class="text-center" v-if="hasMore || loading">
          <button
            v-if="hasMore && !loading"
            class="px-4 py-2 rounded-lg bg-slate-800 hover:bg-slate-700"
            @click="loadMore"
          >
            加载更多
          </button>
          <div v-else-if="loading" class="text-slate-400 text-sm">加载中...</div>
          <div v-else class="text-slate-500 text-sm">没有更多了</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { MagnifyingGlassIcon } from "@heroicons/vue/24/outline";
import { searchAll, searchContent, searchUser, type SearchRequest } from "@/api/search";
import SearchContentCard from "./components/SearchContentCard.vue";
import SearchUserCard from "./components/SearchUserCard.vue";
import SearchSection from "./components/SearchSection.vue";

const route = useRoute();
const router = useRouter();

const q = ref<string>((route.query.q as string) || "");
const activeTab = ref<string>((route.query.type as string) || "all");
const sort = ref<string>((route.query.sort as string) || "relevance");
const timeRange = ref<string>((route.query.timeRange as string) || "all");

const loading = ref(false);
const resultAll = ref<any | null>(null);
const list = ref<any[]>([]);
const userList = ref<any[]>([]);
const page = ref(1);
const hasMore = ref(true);

const tabOptions = [
  { key: "all", label: "综合" },
  { key: "anime", label: "番剧" },
  { key: "comic", label: "漫画" },
  { key: "novel", label: "轻小说" },
  { key: "game", label: "游戏" },
  { key: "music", label: "音乐" },
  { key: "user", label: "用户" },
];

const sortOptions = [
  { value: "relevance", label: "相关度" },
  { value: "newest", label: "最新" },
  { value: "popular", label: "热度" },
];

const timeOptions = [
  { value: "all", label: "全部" },
  { value: "day", label: "24小时" },
  { value: "week", label: "近7天" },
  { value: "month", label: "近30天" },
];

const typeMap: Record<string, number> = {
  all: 0,
  anime: 1,
  comic: 2,
  novel: 3,
  game: 4,
  music: 5,
  user: 6,
};

const allBlocks = computed(() => [
  { key: "anime", title: "番剧", items: resultAll.value?.animeList || [] },
  { key: "comic", title: "漫画", items: resultAll.value?.comicList || [] },
  { key: "novel", title: "轻小说", items: resultAll.value?.novelList || [] },
  { key: "game", title: "游戏", items: resultAll.value?.gameList || [] },
  { key: "music", title: "音乐", items: resultAll.value?.musicList || [] },
]);

function buildReq(): SearchRequest {
  return {
    q: q.value.trim(),
    type: typeMap[activeTab.value],
    page: page.value,
    size: 20,
    sort: sort.value,
    timeRange: timeRange.value,
  };
}

async function loadAll() {
  if (!q.value.trim()) return;
  loading.value = true;
  try {
    const res = await searchAll(buildReq());
    resultAll.value = res.data;
  } finally {
    loading.value = false;
  }
}

async function loadList(reset = true) {
  if (!q.value.trim()) return;
  loading.value = true;
  if (reset) {
    page.value = 1;
    hasMore.value = true;
  }
  try {
    if (activeTab.value === "user") {
      const res = await searchUser(buildReq());
      const records = res.data?.items || [];
      userList.value = reset ? records : userList.value.concat(records);
      hasMore.value = records.length === 20;
    } else {
      const res = await searchContent(buildReq());
      const records = res.data?.items || [];
      list.value = reset ? records : list.value.concat(records);
      hasMore.value = records.length === 20;
    }
  } finally {
    loading.value = false;
  }
}

function handleTabChange(key: string) {
  activeTab.value = key;
  router.replace({ query: { ...route.query, type: key } });
  if (key === "all") {
    loadAll();
  } else {
    loadList(true);
  }
}

function handleSearchSubmit() {
  const keyword = q.value.trim();
  if (!keyword) return;
  router.push({
    name: "SearchResult",
    query: { q: keyword, type: activeTab.value, sort: sort.value, timeRange: timeRange.value },
  });
}

function changeSort(val: string) {
  sort.value = val;
  router.replace({ query: { ...route.query, sort: val } });
  activeTab.value === "all" ? loadAll() : loadList(true);
}

function changeTime(val: string) {
  timeRange.value = val;
  router.replace({ query: { ...route.query, timeRange: val } });
  activeTab.value === "all" ? loadAll() : loadList(true);
}

function loadMore() {
  if (!hasMore.value || loading.value) return;
  page.value += 1;
  loadList(false);
}

watch(
  () => route.query.q,
  (val) => {
    q.value = (val as string) || "";
    if (!q.value) return;
    if (activeTab.value === "all") loadAll();
    else loadList(true);
  }
);

watch(
  () => route.query.type,
  (val) => {
    activeTab.value = (val as string) || "all";
  }
);

onMounted(() => {
  if (activeTab.value === "all") loadAll();
  else loadList(true);
});
</script>
