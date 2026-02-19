<template>
  <div class="mx-auto max-w-4xl px-4 py-6">
    <div class="flex items-center justify-between">
      <button class="rounded-md border px-3 py-2 text-sm" @click="goBack">返回</button>
    </div>

    <div v-if="store.loading" class="mt-4 text-sm text-gray-500">加载中...</div>

    <div v-else-if="store.detail" class="mt-4">
      <h1 class="text-2xl font-semibold">{{ store.detail.title }}</h1>
      <div class="mt-2 text-xs text-gray-500">
        <span>{{ formatTime(store.detail.publishTime) }}</span>
        <span v-if="store.detail.author"> · {{ store.detail.author }}</span>
        <a
          v-if="store.detail.sourceUrl"
          class="ml-2 underline"
          :href="store.detail.sourceUrl"
          target="_blank"
          rel="noreferrer"
        >
          来源
        </a>
      </div>

      <div v-if="store.detail.coverUrl" class="mt-4 overflow-hidden rounded-lg bg-gray-100">
        <img :src="store.detail.coverUrl" class="w-full object-cover" alt="" />
      </div>

      <div v-if="store.detail.summary" class="mt-4 rounded-lg border p-4 text-sm text-gray-700">
        {{ store.detail.summary }}
      </div>

      <div class="mt-4 rounded-lg border p-4">
        <pre class="whitespace-pre-wrap text-sm leading-6 text-gray-800">{{ store.detail.contentText }}</pre>
      </div>
    </div>

    <div v-else class="mt-4 text-sm text-gray-500">未找到资讯内容</div>
  </div>
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useGameNewsStore } from '@/stores/gameNews'

const route = useRoute()
const router = useRouter()
const store = useGameNewsStore()

function load() {
  const id = route.params.id
  if (!id) return
  store.loadDetail(id)
}

onMounted(load)
watch(() => route.params.id, load)

function goBack() {
  router.back()
}

function formatTime(t) {
  return t ? new Date(t).toLocaleString() : ''
}
</script>
