<template>
  <div class="min-h-screen bg-white text-gray-900">
    <div class="border-b border-gray-200 px-4 py-3 flex items-center gap-2 sticky top-0 bg-white/95 backdrop-blur z-20 shadow-sm">
      <form class="flex-1 flex items-center gap-0" @submit.prevent="handleSearchSubmit">
        <input
          v-model="q"
          type="text"
          class="flex-1 rounded-l-lg border border-gray-300 px-4 h-10 text-sm text-gray-900 bg-white focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
          placeholder="搜索番剧 / 漫画 / 小说 / 游戏 / 音乐 / 用户"
        />
        <button
          type="submit"
          class="-ml-px px-4 h-10 rounded-r-lg bg-blue-600 text-white flex items-center justify-center hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-200"
        >
          <MagnifyingGlassIcon class="w-5 h-5" />
        </button>
      </form>
    </div>

    <div class="border-b border-gray-200 px-4 bg-white">
      <nav class="flex gap-4 overflow-x-auto text-sm text-gray-600">
        <button
          v-for="tab in tabOptions"
          :key="tab.key"
          class="py-3 border-b-2 transition-colors"
          :class="activeTab === tab.key ? 'border-blue-500 text-blue-600 font-semibold' : 'border-transparent text-gray-500 hover:text-gray-800'"
          @click="handleTabChange(tab.key)"
        >
          {{ tab.label }}
        </button>
      </nav>
    </div>

    <div class="px-4 py-2 flex flex-wrap gap-3 text-xs text-gray-600 border-b border-gray-200 bg-gray-50">
      <div class="flex items-center gap-2">
        <span class="text-gray-500">排序:</span>
        <button
          v-for="opt in sortOptions"
          :key="opt.value"
          class="px-3 py-1 rounded-full border border-gray-300 hover:border-blue-500 hover:text-blue-600"
          :class="sort === opt.value ? 'bg-blue-50 text-blue-700 border-blue-500' : ''"
          @click="changeSort(opt.value)"
        >
          {{ opt.label }}
        </button>
      </div>
      <div class="flex items-center gap-2">
        <span class="text-gray-500">时间:</span>
        <button
          v-for="opt in timeOptions"
          :key="opt.value"
          class="px-3 py-1 rounded-full border border-gray-300 hover:border-blue-500 hover:text-blue-600"
          :class="timeRange === opt.value ? 'bg-blue-50 text-blue-700 border-blue-500' : ''"
          @click="changeTime(opt.value)"
        >
          {{ opt.label }}
        </button>
      </div>
    </div>

    <div class="px-4 py-4 space-y-6 bg-white">
      <div v-if="activeTab === 'all'">
        <div v-if="resultAll?.topResult" class="bg-blue-50 border border-blue-100 rounded-xl p-4 mb-6">
          <div class="text-xs text-blue-700 mb-2">最佳匹配</div>
          <SearchContentCard :item="resultAll.topResult" highlight />
        </div>

        <SearchSection v-for="block in allBlocks" :key="block.key" :title="block.title" :items="block.items">
          <template #default="{ item }">
            <SearchContentCard :item="item" compact />
          </template>
        </SearchSection>

        <SearchSection title="相关用户" :items="allUserList">
          <template #default="{ item }">
            <SearchUserCard :item="item" />
          </template>
        </SearchSection>
      </div>

      <div v-else-if="activeTab !== 'user'" class="space-y-4">
        <SearchContentCard v-for="item in list" :key="item.id" :item="item" />
        <div class="text-center" v-if="hasMore || loading">
          <button
            v-if="hasMore && !loading"
            class="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700 shadow-sm"
            @click="loadMore"
          >
            加载更多
          </button>
          <div v-else-if="loading" class="text-gray-500 text-sm">加载中...</div>
          <div v-else class="text-gray-500 text-sm">没有更多了</div>
        </div>
      </div>

      <div v-else class="space-y-4">
        <SearchUserCard v-for="item in userList" :key="item.uid || `artist-${item.artistId}`" :item="item" />
        <div class="text-center" v-if="hasMore || loading">
          <button
            v-if="hasMore && !loading"
            class="px-4 py-2 rounded-lg bg-blue-600 text-white hover:bg-blue-700 shadow-sm"
            @click="loadMore"
          >
            加载更多
          </button>
          <div v-else-if="loading" class="text-gray-500 text-sm">加载中...</div>
          <div v-else class="text-gray-500 text-sm">没有更多了</div>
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
import { searchMusic } from "@/api/musicApi";
import SearchContentCard from "../components/search/SearchContentCard.vue";
import SearchUserCard from "../components/search/SearchUserCard.vue";
import SearchSection from "../components/search/SearchSection.vue";
import { toAbsoluteUrl } from "@/api/animeApi.js";
import { normalizeKeywordForSearch } from "@/utils/searchKeyword";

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

const allMusicArtists = ref<any[]>([]);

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
  { value: "week", label: "7天" },
  { value: "month", label: "30天" },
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

const allUserList = computed(() => mergeUsers(resultAll.value?.userList || [], allMusicArtists.value));

function buildReq(): SearchRequest {
  return {
    q: normalizeKeywordForSearch(q.value),
    type: typeMap[activeTab.value],
    page: page.value,
    size: 20,
    sort: sort.value,
    timeRange: timeRange.value,
  };
}

function mapMusicTrackToSearchItem(track: any) {
  const id = track?.contentId ?? track?.id;
  const albumContentId = track?.albumContentId;
  const albumId = track?.albumId;
  return {
    id,
    title: track?.title,
    contentType: 6,
    coverUrl: toAbsoluteUrl(track?.coverUrl),
    viewCount: track?.playCount ?? null,
    score: null,
    createTime: null,
    artistName: track?.primaryArtistName ?? track?.artistName ?? "",
    albumTitle: track?.albumTitle ?? track?.albumName ?? "",
    albumContentId,
    albumRouteId: albumContentId,
    albumId,
    subTitle: [track?.primaryArtistName ?? track?.artistName, track?.albumTitle ?? track?.albumName].filter(Boolean).join(" · "),
  };
}

function mapMusicAlbumToSearchItem(album: any) {
  const id = album?.id ?? album?.contentId ?? album?.content_id;
  return {
    id,
    title: album?.title,
    contentType: 7,
    coverUrl: toAbsoluteUrl(album?.coverUrl),
    viewCount: null,
    score: null,
    createTime: null,
    artistName: album?.artistName ?? "",
    subTitle: [album?.artistName, album?.releaseDate].filter(Boolean).join(" · "),
  };
}

function mapMusicArtistToUserItem(artist: any) {
  return {
    uid: `artist-${artist?.id}`,
    nickname: artist?.name,
    username: "音乐艺人",
    avatar: toAbsoluteUrl(artist?.avatarUrl),
    intro: artist?.description,
    userType: "music-artist",
    artistId: artist?.id,
  };
}

function dedupeBy<T>(arr: T[], keyGetter: (item: T) => string) {
  const m = new Map<string, T>();
  for (const item of arr) {
    const key = keyGetter(item);
    if (!key) continue;
    if (!m.has(key)) m.set(key, item);
  }
  return Array.from(m.values());
}

function mergeUsers(users: any[], musicArtists: any[]) {
  return dedupeBy([...(users || []), ...(musicArtists || [])], (item) => String(item?.uid ?? `artist-${item?.artistId ?? ""}`));
}

function normalizeContentRecords(records: any[]) {
  if (!Array.isArray(records)) return [];
  const typeKeyToCode: Record<string, number> = { anime: 1, comic: 3, novel: 4, game: 5, music: 6 };
  return records.map((item) => {
    const rawType = item?.contentType;
    const typeCode = typeof rawType === "string" ? typeKeyToCode[rawType.toLowerCase()] : Number(rawType);
    return {
      ...item,
      id: item?.id ?? item?.contentId,
      contentType: Number.isFinite(typeCode) && typeCode > 0 ? typeCode : rawType,
    };
  });
}

async function loadMusicExtra(keyword: string, musicPageNo = 1, musicPageSize = 20) {
  try {
    const res = await searchMusic({ keyword: normalizeKeywordForSearch(keyword), pageNo: musicPageNo, pageSize: musicPageSize });
    const data = res?.data ?? res ?? {};
    const tracks = Array.isArray(data?.tracks) ? data.tracks : [];
    const albums = Array.isArray(data?.albums) ? data.albums : [];
    const artists = Array.isArray(data?.artists) ? data.artists : [];
    return {
      tracks: tracks.map(mapMusicTrackToSearchItem),
      albums: albums.map(mapMusicAlbumToSearchItem),
      artists: artists.map(mapMusicArtistToUserItem),
    };
  } catch (error) {
    return { tracks: [], albums: [], artists: [] };
  }
}

async function loadAll() {
  if (!q.value.trim()) return;
  loading.value = true;
  try {
    const [allRes, musicExtra] = await Promise.all([
      searchAll(buildReq()),
      loadMusicExtra(q.value.trim(), 1, 20),
    ]);
    resultAll.value = allRes?.data ?? allRes;
    if (!resultAll.value) resultAll.value = {};
    resultAll.value.animeList = normalizeContentRecords(resultAll.value.animeList || []);
    resultAll.value.comicList = normalizeContentRecords(resultAll.value.comicList || []);
    resultAll.value.novelList = normalizeContentRecords(resultAll.value.novelList || []);
    resultAll.value.gameList = normalizeContentRecords(resultAll.value.gameList || []);
    const mixedMusicList = [...musicExtra.albums, ...musicExtra.tracks];
    resultAll.value.musicList = mixedMusicList.slice(0, 6);
    if (Number(resultAll.value?.topResult?.contentType) === 6) {
      const topId = String(resultAll.value.topResult?.id ?? "");
      const topTitle = String(resultAll.value.topResult?.title ?? "").trim().toLowerCase();
      const matched = musicExtra.tracks.find((item: any) => String(item?.id ?? "") === topId)
        || musicExtra.tracks.find((item: any) => String(item?.title ?? "").trim().toLowerCase() === topTitle);
      if (matched) {
        resultAll.value.topResult = { ...resultAll.value.topResult, ...matched };
      }
    } else if (Number(resultAll.value?.topResult?.contentType) === 7) {
      const topId = String(resultAll.value.topResult?.id ?? "");
      const topTitle = String(resultAll.value.topResult?.title ?? "").trim().toLowerCase();
      const matched = musicExtra.albums.find((item: any) => String(item?.id ?? "") === topId)
        || musicExtra.albums.find((item: any) => String(item?.title ?? "").trim().toLowerCase() === topTitle);
      if (matched) {
        resultAll.value.topResult = { ...resultAll.value.topResult, ...matched };
      }
    }
    allMusicArtists.value = musicExtra.artists.slice(0, 6);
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
      const [userRes, musicExtra] = await Promise.all([
        searchUser(buildReq()),
        loadMusicExtra(q.value.trim(), 1, 20),
      ]);
      const userPayload = (userRes?.data && Array.isArray(userRes?.data?.items)) ? userRes.data : (userRes ?? {});
      const records = Array.isArray(userPayload?.items) ? userPayload.items : [];
      const merged = mergeUsers(records, musicExtra.artists);
      userList.value = reset ? merged : mergeUsers(userList.value.concat(records), musicExtra.artists);
      hasMore.value = records.length === 20;
      return;
    }

    if (activeTab.value === "music") {
      const musicExtra = await loadMusicExtra(q.value.trim(), page.value, 20);
      // 专辑列表当前接口非分页数据，只在第一页展示，避免“加载更多”重复专辑
      const records = reset
        ? [...musicExtra.albums, ...musicExtra.tracks]
        : musicExtra.tracks;
      list.value = reset ? records : list.value.concat(records);
      hasMore.value = musicExtra.tracks.length === 20;
      return;
    }

    const res = await searchContent(buildReq());
    const contentPayload = (res?.data && Array.isArray(res?.data?.items)) ? res.data : (res ?? {});
    const records = normalizeContentRecords(Array.isArray(contentPayload?.items) ? contentPayload.items : []);
    list.value = reset ? records : list.value.concat(records);
    hasMore.value = records.length === 20;
  } finally {
    loading.value = false;
  }
}

function handleTabChange(key: string) {
  activeTab.value = key;
  router.replace({ query: { ...route.query, type: key } });
  if (key === "all") loadAll();
  else loadList(true);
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
  () => route.query,
  (val) => {
    q.value = (val.q as string) || "";
    activeTab.value = (val.type as string) || "all";
    sort.value = (val.sort as string) || "relevance";
    timeRange.value = (val.timeRange as string) || "all";
    if (!q.value.trim()) return;
    if (activeTab.value === "all") loadAll();
    else loadList(true);
  }
);

onMounted(() => {
  if (!q.value.trim()) return;
  if (activeTab.value === "all") loadAll();
  else loadList(true);
});
</script>
