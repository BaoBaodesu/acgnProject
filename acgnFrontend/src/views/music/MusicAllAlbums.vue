<script setup>
import { onMounted, ref } from 'vue';
import MusicCard from '@/components/music/MusicCard.vue';
import { getAllAlbumsPage } from '@/api/musicApi';

const keyword = ref('');
const page = ref(1);
const size = ref(24);
const total = ref(0);
const list = ref([]);
const loading = ref(false);

const resolvePayload = (resp) => resp?.data?.data ?? resp?.data ?? resp;

async function fetchData() {
  loading.value = true;
  try {
    const res = await getAllAlbumsPage({ page: page.value, size: size.value, keyword: keyword.value });
    const data = resolvePayload(res);
    list.value = data?.records || [];
    total.value = data?.total || 0;
  } finally {
    loading.value = false;
  }
}

function onSearch() {
  page.value = 1;
  fetchData();
}

function nextPage() {
  page.value += 1;
  fetchData();
}

function prevPage() {
  if (page.value <= 1) return;
  page.value -= 1;
  fetchData();
}

onMounted(fetchData);
</script>

<template>
  <div class="px-6 py-5">
    <div class="flex items-center justify-between gap-4">
      <h1 class="text-xl font-semibold text-gray-900">所有专辑</h1>
      <div class="w-[320px]">
        <input
          v-model="keyword"
          class="w-full rounded-xl border border-gray-200 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-gray-200"
          placeholder="搜索专辑"
          @keyup.enter="onSearch"
        />
      </div>
    </div>

    <div v-if="loading" class="py-16 text-center text-sm text-gray-500">加载中...</div>

    <div v-else class="mt-5 grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
      <MusicCard
        v-for="item in list"
        :key="item.id"
        :id="item.id"
        :title="item.title"
        :description="[item.artistName, item.releaseDate].filter(Boolean).join(' · ')"
        :cover-url="item.coverUrl"
        type="album"
      />
    </div>

    <div class="mt-6 flex items-center justify-center gap-2 text-sm text-gray-600">
      <button class="px-3 py-1 rounded-lg border" :disabled="page <= 1" @click="prevPage">上一页</button>
      <span>{{ page }}</span>
      <button class="px-3 py-1 rounded-lg border" :disabled="list.length < size" @click="nextPage">下一页</button>
      <span class="ml-2 text-gray-400">共 {{ total }} 条</span>
    </div>
  </div>
</template>
