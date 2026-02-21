<template>
  <div class="w-full min-h-full pb-20 bg-white">
    <div class="px-8 pt-8 pb-4 sticky top-0 bg-white/95 backdrop-blur z-20 border-b border-gray-100/50">
      <h1 class="text-3xl font-bold text-gray-900 tracking-tight">全部艺人</h1>
    </div>

    <div class="px-8 py-6">
      <div v-if="loading && pageNo === 1" class="flex items-center justify-center h-64">
        <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-red-600"></div>
      </div>

      <div v-else-if="artists.length" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-y-8 gap-x-6 justify-items-center sm:justify-items-start">
        <ArtistCard
          v-for="artist in artists"
          :key="artist.id"
          :artist="artist"
          @click="handleArtistClick"
        />
      </div>

      <p v-else-if="!loading" class="text-gray-400 py-10 text-center">暂无艺人</p>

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
import { fetchAllArtists } from '@/api/musicApi';
import { toAbsoluteUrl } from '@/api/animeApi.js';
import ArtistCard from '@/components/music/ArtistCard.vue';

const router = useRouter();
const artists = ref([]);
const loading = ref(false);
const pageNo = ref(1);
const pageSize = 24;
const total = ref(0);
const hasMore = ref(false);

async function fetchData() {
  loading.value = true;
  try {
    const res = await fetchAllArtists(pageNo.value, pageSize);
    const data = res?.data?.data ?? res?.data ?? res;
    const list = data?.items ?? data?.records ?? data?.list ?? [];
    const mapped = list.map((a) => ({
      id: a.id,
      name: a.name,
      avatarUrl: a.avatarUrl ? toAbsoluteUrl(a.avatarUrl) : null,
      description: a.description,
    }));
    if (pageNo.value === 1) {
      artists.value = mapped;
    } else {
      artists.value.push(...mapped);
    }
    total.value = data?.total ?? artists.value.length;
    hasMore.value = artists.value.length < total.value;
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

function handleArtistClick(artist) {
  router.push({ name: 'artist-detail', params: { id: artist.id } });
}

onMounted(() => fetchData());
</script>
