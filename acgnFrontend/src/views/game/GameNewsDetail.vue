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
        <img :src="detailCoverUrl" class="w-full object-cover" alt="" />
      </div>

      <div v-if="store.detail.summary" class="mt-4 rounded-lg border p-4 text-sm text-gray-700">
        {{ store.detail.summary }}
      </div>

      <div class="mt-4 rounded-lg border p-4">
        <div
          v-if="sanitizedHtml"
          class="prose prose-sm max-w-none text-gray-800"
          v-html="sanitizedHtml"
        ></div>
        <pre
          v-else
          class="whitespace-pre-wrap text-sm leading-6 text-gray-800"
        >{{ store.detail.contentText }}</pre>
      </div>
    </div>

    <div v-else class="mt-4 text-sm text-gray-500">未找到资讯内容</div>
  </div>
</template>

<script setup>
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useGameNewsStore } from '@/stores/gameNews'
import { toAbsoluteUrl } from '@/api/animeApi'

const route = useRoute()
const router = useRouter()
const store = useGameNewsStore()

const detailCoverUrl = computed(() =>
  store.detail?.coverUrl ? toAbsoluteUrl(store.detail.coverUrl) : ''
)

const sanitizedHtml = computed(() => {
  const html = store.detail?.contentHtml
  if (!html) return ''
  const withoutScripts = String(html)
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
    .replace(/<style[\s\S]*?>[\s\S]*?<\/style>/gi, '')
  const withoutOnEvents = withoutScripts.replace(/\son\w+="[^"]*"/gi, '')
  return withoutOnEvents
})

function load() {
  const id = route.params.id
  if (!id) return
  store.loadDetail(id)
}

onMounted(load)
watch(() => route.params.id, load)

function goBack() {
  const fromPage = route.query.fromPage
  const kw = route.query.keyword
  router.push({
    name: 'GameNewsHome',
    query: {
      ...(fromPage != null && { page: fromPage }),
      ...(kw != null && kw !== '' && { keyword: kw }),
    },
  })
}

function formatTime(t) {
  return t ? new Date(t).toLocaleString() : ''
}
</script>
