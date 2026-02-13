<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 sticky top-0 bg-white/95 backdrop-blur z-20 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">全部专辑</h1>
    </div>

    <div class="px-8 py-6">
      <div v-if="loading && pageNo === 1" class="flex items-center justify-center h-64">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
      </div>

      <div v-else-if="albums.length" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 2xl:grid-cols-6 gap-6">
        <div v-for="album in albums" :key="album.id" class="group cursor-pointer" @click="goAlbum(album)">
          <div class="aspect-square rounded-xl overflow-hidden bg-gray-100 shadow-sm group-hover:shadow-md transition-shadow duration-200">
            <img
              v-if="album.coverUrl"
              :src="toAbsUrl(album.coverUrl)"
              :alt="album.title"
              class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
              loading="lazy"
            />
            <div v-else class="w-full h-full flex items-center justify-center">
              <CircleStackIcon class="w-12 h-12 text-gray-300" />
            </div>
          </div>
          <p class="mt-2 text-sm font-medium text-gray-900 truncate">{{ album.title }}</p>
          <p class="text-xs text-gray-500 truncate">{{ album.artistName }}</p>
        </div>
      </div>

      <p v-else-if="!loading" class="text-gray-400 py-10 text-center">暂无专辑</p>

      <div v-if="hasMore" class="flex justify-center mt-8">
        <button class="px-6 py-2 text-sm text-red-500 bg-red-50 rounded-full hover:bg-red-100 transition-colors" :disabled="loading" @click="loadMore">
          {{ loading ? '加载中...' : '加载更多' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { fetchAllAlbums } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import { CircleStackIcon } from '@heroicons/vue/24/outline';

const router = useRouter();
const albums = ref([]);
const loading = ref(false);
const pageNo = ref(1);
const pageSize = 24;
const total = ref(0);
const hasMore = ref(false);

const toAbsUrl = (url) => toAbsoluteUrl(url);

async function fetchData() {
  loading.value = true;
  try {
    const res = await fetchAllAlbums(pageNo.value, pageSize);
    const data = res?.data?.data ?? res?.data ?? res;
    const list = data?.records || data?.items || data?.list || [];
    const mapped = list.map((a) => ({
      id: a.id,
      title: a.title,
      coverUrl: a.coverUrl,
      artistName: a.artistName,
      releaseDate: a.releaseDate,
    }));
    if (pageNo.value === 1) {
      albums.value = mapped;
    } else {
      albums.value.push(...mapped);
    }
    total.value = data?.total ?? albums.value.length;
    hasMore.value = albums.value.length < total.value;
  } catch (e) {
    hasMore.value = false;
  } finally {
    loading.value = false;
  }
}

function loadMore() {
  if (loading.value) return;
  pageNo.value += 1;
  fetchData();
}

function goAlbum(album) {
  router.push({ name: 'musicAlbumDetail', params: { id: album.id } });
}

onMounted(() => fetchData());
</script>
