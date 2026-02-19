<template>
  <div class="min-h-screen bg-gray-100 text-slate-900">
    <div class="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <section class="flex flex-col gap-4 md:flex-row rounded-2xl bg-white p-4 border border-gray-200 shadow-sm">
        <img :src="novel.coverUrl" :alt="novel.title" class="w-44 h-64 object-cover rounded-lg border border-gray-200 bg-gray-100" />
        <div class="flex-1 space-y-3">
          <h1 class="text-2xl font-semibold">{{ novel.title }}</h1>
          <p class="text-sm text-gray-600">作者：{{ novel.author || '-' }}</p>
          <p class="text-sm text-gray-600">{{ novel.intro }}</p>
          <div class="flex gap-3 text-xs text-gray-600">
            <span>状态：{{ novel.statusLabel }}</span>
            <span>字数：{{ novel.wordCountDisplay }}</span>
            <span>章节：{{ totalChapterCount }}</span>
          </div>
          <button class="px-4 py-2 rounded-full bg-blue-600 text-white text-sm" @click="startReading">开始阅读</button>
        </div>
      </section>

      <section class="grid gap-4 lg:grid-cols-[minmax(0,_2fr)_minmax(0,_1.1fr)]">
        <div class="rounded-2xl bg-white p-4 border border-gray-200 shadow-sm space-y-3">
          <div class="flex items-center justify-between">
            <h2 class="text-base font-semibold">章节目录</h2>
            <button class="text-xs text-blue-600" @click="toggleOrder">{{ ascOrder ? '升序（1 → N）' : '倒序（N → 1）' }}</button>
          </div>

          <div v-if="chaptersLoading" class="text-xs text-gray-500 py-10 text-center">加载中...</div>
          <div v-else class="space-y-2">
            <div v-for="vol in orderedVolumes" :key="vol.id ?? 'orphan'" class="border border-gray-200 rounded-lg overflow-hidden">
              <button class="w-full px-3 py-2 bg-gray-50 flex items-center justify-between" @click="toggleVolume(vol.id)">
                <div class="flex items-center gap-2 min-w-0">
                  <component :is="isCollapsed(vol.id) ? ChevronRightIcon : ChevronDownIcon" class="w-4 h-4 text-gray-500" />
                  <img v-if="vol.coverUrl" :src="vol.coverUrl" class="w-8 h-8 rounded object-cover border border-gray-200" alt="cover" />
                  <span class="text-sm font-medium truncate">{{ vol.title }}</span>
                  <span class="text-xs text-gray-500">{{ vol.chapters.length }}章</span>
                  <span v-if="vol.sourceType === 1" class="text-[10px] px-1.5 py-0.5 rounded bg-emerald-100 text-emerald-700">EPUB</span>
                </div>
              </button>
              <ul v-if="!isCollapsed(vol.id)" class="divide-y divide-gray-200">
                <li v-for="ch in orderedChapters(vol.chapters)" :key="ch.chapterId" class="px-3 py-2 text-sm hover:bg-gray-50 cursor-pointer flex justify-between" @click="readChapter(ch.chapterId)">
                  <span class="truncate">第{{ ch.chapterInVolume ?? ch.chapterIndex }}章 {{ ch.title }}</span>
                  <span class="text-xs text-gray-500">{{ ch.wordCount || 0 }}字</span>
                </li>
              </ul>
            </div>
          </div>
        </div>

        <aside class="rounded-2xl bg-white p-4 border border-gray-200 shadow-sm">
          <h2 class="text-base font-semibold mb-3">作品信息</h2>
          <div class="space-y-2 text-xs text-gray-700">
            <div>类型：{{ novel.categoryLabel }}</div>
            <div>状态：{{ novel.statusLabel }}</div>
            <div>总字数：{{ novel.wordCountDisplay }}</div>
            <div>卷数：{{ volumeCount }}</div>
            <div>总章节：{{ totalChapterCount }}</div>
          </div>
        </aside>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ChevronDownIcon, ChevronRightIcon } from '@heroicons/vue/24/solid'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getNovelDetail, getNovelVolumes } from '@/api/novelApi'

const route = useRoute()
const router = useRouter()
const novelId = computed(() => Number(route.params.id || route.query.id))

const novel = ref({ title: '', coverUrl: '', author: '', intro: '', statusLabel: '-', wordCountDisplay: '0', categoryLabel: '-' })
const volumes = ref([])
const collapsedVolumes = ref(new Set())
const chaptersLoading = ref(false)
const ascOrder = ref(true)

const totalChapterCount = computed(() => volumes.value.reduce((sum, vol) => sum + vol.chapters.length, 0))
const volumeCount = computed(() => volumes.value.filter(v => v.id !== null).length)
const orderedVolumes = computed(() => {
  const arr = [...volumes.value]
  return ascOrder.value ? arr : arr.slice().reverse()
})

const orderedChapters = (chapterList) => {
  const arr = [...chapterList].sort((a, b) => (a.chapterInVolume ?? a.chapterIndex ?? 0) - (b.chapterInVolume ?? b.chapterIndex ?? 0))
  return ascOrder.value ? arr : arr.reverse()
}

const isCollapsed = (id) => collapsedVolumes.value.has(id ?? 'orphan')
const toggleVolume = (id) => {
  const key = id ?? 'orphan'
  const next = new Set(collapsedVolumes.value)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsedVolumes.value = next
}

const toggleOrder = () => {
  ascOrder.value = !ascOrder.value
}

const loadNovel = async () => {
  const detail = await getNovelDetail(novelId.value)
  novel.value = {
    ...novel.value,
    ...detail,
    intro: detail?.description || '暂无简介',
    statusLabel: detail?.status === 1 ? '连载中' : detail?.status === 2 ? '已完结' : '未知',
    wordCountDisplay: `${detail?.wordCount || 0}`,
    categoryLabel: detail?.category || '-',
  }
}

const loadVolumes = async () => {
  chaptersLoading.value = true
  try {
    volumes.value = await getNovelVolumes(novelId.value)
  } finally {
    chaptersLoading.value = false
  }
}

const readChapter = (chapterId) => {
  if (!chapterId) return
  router.push({ name: 'NovelReader', params: { id: novelId.value }, query: { chapterId } })
}

const startReading = () => {
  const first = volumes.value.find(v => Array.isArray(v.chapters) && v.chapters.length > 0)
  if (!first) return
  readChapter(first.chapters[0].chapterId)
}

onMounted(async () => {
  await Promise.all([loadNovel(), loadVolumes()])
})

watch(() => route.fullPath, async () => {
  await Promise.all([loadNovel(), loadVolumes()])
})
</script>
