<template>
  <div class="mx-auto max-w-5xl space-y-4 p-4">
    <div class="flex items-center justify-between">
      <h1 class="text-xl font-semibold text-slate-900">我的追番</h1>
    </div>

    <div v-if="loading" class="rounded-xl bg-white/80 p-4 text-center text-slate-500 shadow-sm">
      加载中...
    </div>

    <div v-else class="space-y-3">
      <div
        v-for="item in list"
        :key="item.contentId"
        class="flex cursor-pointer gap-4 rounded-xl bg-white/80 p-3 shadow-sm transition hover:shadow-md"
        @click="goToAnimeDetail(item.contentId)"
      >
        <img
          :src="item.coverUrl"
          alt="cover"
          class="h-24 w-[72px] flex-shrink-0 rounded-md object-cover"
        />
        <div class="min-w-0 flex-1">
          <div class="flex items-center gap-2">
            <p class="truncate font-semibold text-slate-900">{{ item.title }}</p>
            <span
              v-if="item.hasUpdate"
              class="rounded-full bg-rose-500/10 px-2 py-0.5 text-xs text-rose-600"
            >
              有新剧集
            </span>
          </div>
          <p class="mt-1 text-xs text-slate-500">
            更新到 第 {{ item.latestEpNo }} 话 · 已看到 第 {{ item.watchedEpNo }} 话
          </p>
          <p v-if="item.lastUpdateTime" class="mt-1 text-xs text-slate-400">
            最近更新：{{ formatDate(item.lastUpdateTime) }}
          </p>
        </div>
      </div>

      <div v-if="!list.length" class="rounded-xl bg-white/80 p-6 text-center text-slate-500 shadow-sm">
        还没有追番，去看看感兴趣的番剧吧～
      </div>

      <div v-if="total > pageSize" class="mt-4 flex justify-center">
        <el-pagination
          v-model:current-page="pageNo"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next, jumper"
          @current-change="loadMyFollow"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchMyFollowAnime } from '@/api/animeInteraction'

const list = ref([])
const pageNo = ref(1)
const pageSize = ref(20)
const total = ref(0)
const loading = ref(false)
const router = useRouter()

async function loadMyFollow() {
  loading.value = true
  try {
    const res = await fetchMyFollowAnime(pageNo.value, pageSize.value)
    if (res?.code === 200 && res?.data) {
      list.value = res.data.items || []
      total.value = res.data.total ?? 0
    } else {
      list.value = []
      total.value = 0
    }
  } catch (err) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function goToAnimeDetail(contentId) {
  if (!contentId) return
  router.push(`/anime/${contentId}`)
}

function formatDate(dateStr) {
  const date = new Date(dateStr)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleString()
}

onMounted(loadMyFollow)
</script>
