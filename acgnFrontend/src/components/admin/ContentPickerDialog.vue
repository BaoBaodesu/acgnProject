<template>
  <el-dialog v-model="visible" title="从现有内容选择" width="880px" destroy-on-close>
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane v-for="tab in tabs" :key="tab.key" :name="tab.key" :label="tab.label" />
    </el-tabs>

    <div class="search-bar">
      <el-input v-model="search.keyword" placeholder="关键词" clearable class="search-input" />
      <el-select v-model="search.status" placeholder="状态" clearable class="search-select">
        <el-option label="上架/发布" :value="1" />
        <el-option label="下架/草稿" :value="0" />
      </el-select>
      <el-button type="primary" @click="fetchList">搜索</el-button>
    </div>

    <el-table
      :data="items"
      border
      stripe
      v-loading="loading"
      @selection-change="handleSelection"
    >
      <el-table-column type="selection" width="50" />
      <el-table-column label="封面" width="100">
        <template #default="{ row }">
          <el-image v-if="row.cover" :src="row.cover" fit="cover" class="cover-thumb" />
          <div v-else class="cover-placeholder">暂无</div>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="typeLabel" label="类型" width="120" />
      <el-table-column prop="updatedAt" label="更新时间" width="160" />
      <el-table-column prop="heat" label="热度" width="120" />
    </el-table>

    <div class="pagination">
      <el-pagination
        background
        layout="prev, pager, next, sizes"
        :total="pagination.total"
        v-model:page-size="pagination.pageSize"
        v-model:current-page="pagination.page"
        @size-change="fetchList"
        @current-change="fetchList"
      />
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirmSelection">确认选择</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import request, { BASE_URL } from "@/api/request.js";
import { getAnimeList } from "@/api/animeApi.js";
import { getComicList, toAbsoluteUrl as toComicCover } from "@/api/comicApi.js";
import { getNovelPage, toAbsoluteUrl as toNovelCover } from "@/api/novelApi.js";

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
});

const emit = defineEmits(["update:modelValue", "confirm"]);

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit("update:modelValue", val),
});

const tabs = [
  { key: "anime", label: "动画", type: "anime" },
  { key: "comic", label: "漫画", type: "comic" },
  { key: "novel", label: "小说", type: "novel" },
  { key: "game", label: "游戏", type: "game" },
  { key: "album", label: "音乐专辑", type: "album" },
  { key: "news", label: "资讯", type: "news" },
];

const typeLabels = {
  anime: "动画",
  comic: "漫画",
  novel: "小说",
  game: "游戏",
  album: "音乐专辑",
  news: "资讯",
};

const activeTab = ref("anime");
const search = reactive({
  keyword: "",
  status: null,
});
const items = ref([]);
const selection = ref([]);
const loading = ref(false);
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0,
});

const normalizeCover = (url) => {
  if (!url) return "";
  if (/^https?:/i.test(url)) return url;
  return `${BASE_URL}${url.startsWith("/") ? url : `/${url}`}`;
};

const fetchAnime = async () => {
  const res = await getAnimeList({
    page: pagination.page,
    pageSize: pagination.pageSize,
    keyword: search.keyword,
    status: search.status,
  });
  const list = res?.items || [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: item.cover || item.coverUrl,
      updatedAt: item.releaseDate || "-",
      heat: item.viewCount || "-",
    })),
    total: res?.total || list.length,
  };
};

const fetchComic = async () => {
  const res = await getComicList({
    page: pagination.page,
    pageSize: pagination.pageSize,
    keyword: search.keyword,
    status: search.status,
  });
  const list = res?.items || [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: item.cover || toComicCover(item.coverUrl),
      updatedAt: item.uploadTime || "-",
      heat: item.totalChapters || "-",
    })),
    total: res?.total || list.length,
  };
};

const fetchNovel = async () => {
  const res = await getNovelPage({
    page: pagination.page,
    pageSize: pagination.pageSize,
    keyword: search.keyword,
    status: search.status,
  });
  const list = res?.items || [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: item.cover || toNovelCover(item.coverUrl),
      updatedAt: item.latestUpdateTime || "-",
      heat: item.totalWords || "-",
    })),
    total: res?.total || list.length,
  };
};

const fetchGame = async () => {
  const res = await request.get("/admin/game/list", {
    params: {
      pageNum: pagination.page,
      pageSize: pagination.pageSize,
      keyword: search.keyword,
      status: search.status,
    },
  });
  const data = res?.data ?? res;
  const list = Array.isArray(data?.records) ? data.records : Array.isArray(data?.items) ? data.items : [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: normalizeCover(item.coverUrl),
      updatedAt: item.updateTime || item.uploadTime || "-",
      heat: item.viewCount || "-",
    })),
    total: data?.total || list.length,
  };
};

const fetchAlbum = async () => {
  const res = await request.get("/admin/music/albums", {
    params: {
      pageNo: pagination.page,
      pageSize: pagination.pageSize,
      keyword: search.keyword,
      status: search.status,
    },
  });
  const data = res?.data ?? res;
  const pageData = data?.data ?? data;
  const list = Array.isArray(pageData?.records) ? pageData.records : [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: normalizeCover(item.coverUrl),
      updatedAt: "-",
      heat: item.trackCount || "-",
    })),
    total: pageData?.total || list.length,
  };
};

const fetchNews = async () => {
  const res = await request.get("/game/news", {
    params: {
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: search.keyword,
    },
  });
  const data = res?.data ?? res;
  const pageData = data?.data ?? data;
  const list = Array.isArray(pageData?.items) ? pageData.items : [];
  return {
    items: list.map((item) => ({
      id: item.id,
      title: item.title,
      cover: normalizeCover(item.coverUrl),
      updatedAt: item.publishDate || "-",
      heat: item.viewCount || "-",
    })),
    total: pageData?.total || list.length,
  };
};

const fetcherMap = {
  anime: fetchAnime,
  comic: fetchComic,
  novel: fetchNovel,
  game: fetchGame,
  album: fetchAlbum,
  news: fetchNews,
};

const fetchList = async () => {
  loading.value = true;
  try {
    const fetcher = fetcherMap[activeTab.value];
    if (!fetcher) return;
    const res = await fetcher();
    items.value = (res?.items || []).map((item) => ({
      ...item,
      type: activeTab.value,
      typeLabel: typeLabels[activeTab.value] || activeTab.value,
    }));
    pagination.total = res?.total || items.value.length;
  } catch (error) {
    console.error("加载内容失败", error);
    ElMessage.error("加载内容失败");
  } finally {
    loading.value = false;
  }
};

const handleSelection = (rows) => {
  selection.value = rows || [];
};

const confirmSelection = () => {
  const result = selection.value.map((item) => ({
    type: item.type,
    id: item.id,
    title: item.title,
    cover: item.cover,
  }));
  emit("confirm", result);
  visible.value = false;
};

const handleTabChange = () => {
  pagination.page = 1;
  selection.value = [];
  fetchList();
};

watch(
  () => visible.value,
  (val) => {
    if (val) {
      fetchList();
    }
  },
  { immediate: true },
);
</script>

<style scoped>
.search-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin: 12px 0 16px;
}

.search-input {
  flex: 1;
}

.search-select {
  width: 160px;
}

.cover-thumb {
  width: 64px;
  height: 64px;
  border-radius: 6px;
}

.cover-placeholder {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  background: #f2f3f5;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 12px;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
