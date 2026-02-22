<template>
  <div class="mx-auto max-w-5xl px-4 py-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="text-xl font-semibold">游戏资讯</h1>
      <div class="flex items-center gap-2">
        <input
          v-model="keyword"
          class="w-64 rounded-md border px-3 py-2 text-sm"
          placeholder="搜索标题"
          @keyup.enter="onSearch"
        />
        <button class="rounded-md border px-3 py-2 text-sm" @click="onSearch">搜索</button>
        <button class="rounded-md border px-3 py-2 text-sm" @click="onReset">重置</button>
      </div>
    </div>

    <div v-if="store.loading" class="mt-5 text-sm text-gray-500">加载中...</div>

    <div v-else class="mt-5 grid grid-cols-1 gap-3 md:grid-cols-2">
      <button
        v-for="item in store.records"
        :key="item.id"
        class="rounded-lg border p-4 text-left hover:bg-gray-50"
        @click="goDetail(item.id)"
      >
        <div class="flex gap-3">
          <div v-if="item.coverUrl" class="h-16 w-16 shrink-0 overflow-hidden rounded bg-gray-100">
            <img :src="item.coverUrl" class="h-full w-full object-cover" alt="" />
          </div>
          <div class="min-w-0 flex-1">
            <div class="truncate text-sm font-medium">{{ item.title }}</div>
            <div class="mt-1 line-clamp-2 text-xs text-gray-600">{{ item.summary || '' }}</div>
            <div class="mt-2 text-xs text-gray-500">{{ formatTime(item.publishTime) }}</div>
          </div>
        </div>
      </button>

      <div
        v-if="!store.loading && store.records.length === 0"
        class="col-span-2 py-12 text-center text-sm text-gray-400"
      >
        暂无资讯
      </div>
    </div>

    <div class="mt-6 flex items-center justify-between">
      <div class="text-xs text-gray-600">共 {{ store.total }} 条</div>
      <div class="flex items-center gap-2">
        <button class="rounded-md border px-3 py-2 text-sm" :disabled="store.page <= 1" @click="changePage(store.page - 1)">
          上一页
        </button>
        <div class="text-sm">第 {{ store.page }} 页</div>
        <button
          class="rounded-md border px-3 py-2 text-sm"
          :disabled="store.page * store.size >= store.total"
          @click="changePage(store.page + 1)"
        >
          下一页
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useGameNewsStore } from '@/stores/gameNews'

const router = useRouter()
const store = useGameNewsStore()
const keyword = ref(store.keyword)

onMounted(() => {
  store.loadPage(1)
})

function onSearch() {
  store.keyword = keyword.value
  store.loadPage(1)
}

function onReset() {
  keyword.value = ''
  store.keyword = ''
  store.loadPage(1)
}

function changePage(p) {
  store.loadPage(p)
}

function goDetail(id) {
  router.push({ name: 'GameNewsDetail', params: { id } })
}

function formatTime(t) {
  return t ? new Date(t).toLocaleString('zh-CN') : ''
}
</script>
