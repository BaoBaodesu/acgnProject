<template>
  <div class="min-h-screen bg-gray-100 text-slate-900">
    <div class="mx-auto max-w-6xl space-y-6 px-4 py-6">
      <section class="rounded-2xl border border-gray-200 bg-white p-5 shadow-sm">
        <div class="flex flex-col gap-4 md:flex-row">
          <img :src="novel.coverUrl" :alt="novel.title" class="h-56 w-40 rounded-xl border border-gray-200 object-cover" />
          <div class="flex-1 space-y-3">
            <h1 class="text-2xl font-semibold">{{ novel.title }}</h1>
            <p class="text-sm text-gray-600">作者：{{ novel.author || '未知' }}</p>
            <div class="flex flex-wrap gap-2 text-xs text-gray-600">
              <span>状态：{{ novel.statusLabel || '连载中' }}</span>
              <span>字数：{{ novel.wordCountDisplay }}</span>
              <span>章节：{{ totalChapterCount }}</span>
              <span>卷数：{{ realVolumeCount }}</span>
            </div>
            <p class="text-sm text-gray-700">{{ novel.intro }}</p>
            <div class="flex flex-wrap gap-2">
              <button
                  class="rounded-full border px-4 py-2 text-sm transition disabled:opacity-60"
                  :class="shelfSubscribed
                    ? 'border-emerald-500 bg-emerald-50 text-emerald-600'
                    : 'border-gray-300 bg-white text-gray-700 hover:bg-gray-50'"
                  :disabled="shelfLoading || !isLoggedIn"
                  @click="toggleShelf"
              >
                {{ shelfLoading ? '处理中...' : shelfSubscribed ? '已加入书架' : '加入书架' }}
              </button>
              <button class="rounded-full bg-blue-500 px-4 py-2 text-sm text-white hover:bg-blue-600" @click="startReading">
                开始阅读
              </button>
            </div>
            <div v-if="relationButtons.length" class="flex flex-wrap gap-2 mt-2">
              <button
                v-for="rel in relationButtons"
                :key="rel.type"
                class="rounded-full border border-gray-300 px-4 py-2 text-sm text-gray-700 transition hover:bg-gray-50"
                @click="$router.push(rel.route)"
              >
                {{ rel.label }}
              </button>
            </div>
          </div>
        </div>
      </section>

      <section class="grid grid-cols-1 gap-6 lg:grid-cols-[2fr_1fr]">
        <div class="rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <div class="mb-2 flex items-center justify-between text-xs">
            <span class="text-gray-500">按卷展示目录</span>
            <button class="text-gray-600 hover:text-blue-500" @click="toggleOrder">
              {{ ascOrder ? '升序（1 → N）' : '倒序（N → 1）' }}
            </button>
          </div>
          <div class="max-h-[560px] overflow-y-auto rounded-xl border border-gray-200 bg-gray-50">
            <div v-if="chaptersLoading" class="p-4 text-center text-sm text-gray-500">章节加载中...</div>
            <div v-else-if="!orderedVolumes.length" class="p-4 text-center text-sm text-gray-500">暂无章节</div>
            <div v-else class="divide-y divide-gray-200">
              <div v-for="vol in orderedVolumes" :key="volumeKey(vol)">
                <button
                  class="flex w-full items-center gap-2 px-3 py-2 text-left hover:bg-gray-100"
                  @click="toggleVolume(vol)"
                >
                  <component :is="isCollapsed(vol) ? ChevronRightIcon : ChevronDownIcon" class="h-4 w-4 text-gray-500" />
                  <img v-if="vol.coverUrl" :src="vol.coverUrl" class="h-10 w-8 rounded border border-gray-200 object-cover" />
                  <div class="min-w-0 flex-1">
                    <p class="truncate text-sm font-medium text-gray-800">
                      {{ vol.title }}（{{ vol.chapters.length }}章）
                      <span v-if="vol.sourceType === 1" class="ml-1 rounded bg-emerald-100 px-1 py-0.5 text-[10px] text-emerald-700">EPUB</span>
                    </p>
                  </div>
                </button>

                <ul v-if="!isCollapsed(vol)" class="divide-y divide-gray-100 bg-white/80">
                  <li
                    v-for="chapter in orderedChapters(vol.chapters)"
                    :key="chapter.id"
                    class="flex cursor-pointer items-center gap-3 px-4 py-2 text-sm hover:bg-gray-100"
                    @click="readChapter(chapter.id)"
                  >
                    <span class="w-14 shrink-0 text-xs text-gray-500">
                      第 {{ chapter.displayIndex || chapter.chapterInVolume || chapter.chapterIndex }} 章
                    </span>
                    <span class="min-w-0 flex-1 truncate">{{ chapter.title }}</span>
                  </li>
                </ul>
              </div>
            </div>
          </div>
        </div>

        <aside class="rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <h2 class="mb-3 text-base font-semibold text-gray-900">作品信息</h2>
          <dl class="space-y-2 text-xs text-gray-700">
            <div class="flex"><dt class="w-16 text-gray-500">分类</dt><dd>{{ novel.categoryLabel }}</dd></div>
            <div class="flex"><dt class="w-16 text-gray-500">状态</dt><dd>{{ novel.statusLabel }}</dd></div>
            <div class="flex"><dt class="w-16 text-gray-500">卷数</dt><dd>{{ realVolumeCount }}</dd></div>
            <div class="flex"><dt class="w-16 text-gray-500">章节</dt><dd>{{ totalChapterCount }}</dd></div>
            <div class="flex"><dt class="w-16 text-gray-500">更新</dt><dd>{{ novel.updatedAtDisplay }}</dd></div>
          </dl>
        </aside>
      </section>


      <section v-if="relatedList.length" class="rounded-2xl border border-gray-200 bg-white p-5 shadow-sm">
        <h3 class="mb-4 text-base font-semibold text-gray-900">相关推荐</h3>
        <div class="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-6">
          <router-link
            v-for="item in relatedList"
            :key="item.contentId"
            :to="`/novel/${item.contentId}`"
            class="group"
          >
            <div class="relative aspect-[2/3] overflow-hidden rounded-lg bg-gray-100">
              <img :src="item.coverUrl || '/placeholder.png'" :alt="item.title" class="h-full w-full object-cover transition-transform duration-300 group-hover:scale-105" />
              <span v-if="item.badgeText" class="absolute right-1 top-1 rounded bg-red-500 px-1.5 py-0.5 text-xs text-white">{{ item.badgeText }}</span>
            </div>
            <p class="mt-2 truncate text-sm text-gray-700">{{ item.title }}</p>
          </router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChevronDownIcon, ChevronRightIcon } from '@heroicons/vue/24/solid'
import { getNovelDetail, getNovelVolumes, resolveCoverUrl } from '@/api/novelApi'
import { getRelatedNovel } from '@/api/portal/recommendApi'
import { getContentRelations, CONTENT_TYPE_LABEL, CONTENT_TYPE_ROUTE } from '@/api/contentRelationApi'
import { fetchNovelInteraction, toggleNovelSubscribe } from '@/api/novelInteraction'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'
import { toIdString } from '@/js/id'
import { isTokenValid } from '@/js/auth'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

const novelId = ref(toIdString(route.params.id))
const novel = ref({
  id: novelId.value,
  title: '',
  author: '',
  coverUrl: '',
  intro: '暂无简介',
  statusLabel: '连载中',
  wordCountDisplay: '0',
  categoryLabel: '-',
  updatedAtDisplay: '-',
})

const ascOrder = ref(true)
const volumes = ref([])
const collapsedVolumes = ref(new Set())
const chaptersLoading = ref(false)
const shelfSubscribed = ref(false)
const shelfLoading = ref(false)
const relatedList = ref([])
const relations = ref([])
const relationButtons = computed(() =>
  relations.value.map(r => ({
    type: r.target_type,
    label: '相关' + (CONTENT_TYPE_LABEL[r.target_type] || ''),
    route: (CONTENT_TYPE_ROUTE[r.target_type] || '/') + String(r.target_id ?? ''),
  }))
)

const isLoggedIn = computed(() => isTokenValid())

const totalChapterCount = computed(() => volumes.value.reduce((sum, vol) => sum + vol.chapters.length, 0))
const realVolumeCount = computed(() => volumes.value.filter(v => v.id !== null && v.id !== undefined).length)
const orderedVolumes = computed(() => {
  const arr = [...volumes.value]
  return ascOrder.value ? arr : arr.slice().reverse()
})

const orderedChapters = (chapterList) => {
  const arr = [...chapterList].sort((a, b) =>
    (a.chapterInVolume ?? a.chapterIndex ?? 0) - (b.chapterInVolume ?? b.chapterIndex ?? 0),
  )
  return ascOrder.value ? arr : arr.reverse()
}

const volumeKey = (vol) => vol.id ?? 'orphan'
const isCollapsed = (vol) => collapsedVolumes.value.has(volumeKey(vol))
const toggleVolume = (vol) => {
  const key = volumeKey(vol)
  if (collapsedVolumes.value.has(key)) {
    collapsedVolumes.value.delete(key)
  } else {
    collapsedVolumes.value.add(key)
  }
  collapsedVolumes.value = new Set(collapsedVolumes.value)
}

const toggleOrder = () => {
  ascOrder.value = !ascOrder.value
}

const breadcrumbTitles = useBreadcrumbTitlesStore()
const loadNovelDetail = async () => {
  const detail = await getNovelDetail(novelId.value)
  if (!detail) return
  breadcrumbTitles.setNovelTitle(novelId.value, detail.title)
  novel.value = {
    ...novel.value,
    ...detail,
    coverUrl: resolveCoverUrl(detail.coverUrl),
    intro: detail.intro || detail.description || '暂无简介',
    statusLabel: detail.status === 1 ? '已完结' : '连载中',
    wordCountDisplay: `${Number(detail.wordCount || 0).toLocaleString()} 字`,
    categoryLabel: detail.category || '-',
    updatedAtDisplay: detail.latestUpdateTime || '-',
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

const loadInteraction = async () => {
  if (!novelId.value || !isLoggedIn.value) return
  try {
    const res = await fetchNovelInteraction(novelId.value)
    if (res?.code === 200 && res?.data) {
      shelfSubscribed.value = Boolean(res.data.subscribed)
    }
  } catch {
    shelfSubscribed.value = false
  }
}

const toggleShelf = async () => {
  if (!novelId.value || shelfLoading.value || !isLoggedIn.value) {
    if (!isLoggedIn.value) ElMessage.info('登录后才能加入书架')
    return
  }
  shelfLoading.value = true
  try {
    const res = await toggleNovelSubscribe(novelId.value)
    if (res?.code === 200 && res.data !== undefined) {
      shelfSubscribed.value = Boolean(res.data)
      ElMessage.success(res.data ? '已加入书架' : '已移出书架')
    }
  } catch (err) {
    ElMessage.error(err?.message || '操作失败')
  } finally {
    shelfLoading.value = false
  }
}

const readChapter = (chapterId) => {
  router.push({ path: `/novel/${novelId.value}/read`, query: { chapterId } })
}

const loadRelated = async () => {
  try {
    const res = await getRelatedNovel(novelId.value, 6)
    const list = res?.data || res || []
    relatedList.value = Array.isArray(list)
      ? list
        .map((item) => ({
          contentId: item?.contentId ?? item?.id ?? item?.novelId ?? null,
          title: item?.title ?? '',
          coverUrl: resolveCoverUrl(item?.coverUrl ?? item?.cover ?? item?.cover_url ?? ''),
          badgeText: item?.badgeText ?? '',
        }))
        .filter((item) => item.contentId != null)
      : []
  } catch (e) {
    relatedList.value = []
  }
}

const loadRelations = async () => {
  if (!novelId.value) return
  try {
    const res = await getContentRelations(novelId.value)
    relations.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : [])
  } catch (e) {
    relations.value = []
  }
}

const startReading = () => {
  const volumeSorted = [...volumes.value].sort((a, b) => (a.volumeIndex ?? 0) - (b.volumeIndex ?? 0))
  const firstVolume = volumeSorted.find(v => Array.isArray(v.chapters) && v.chapters.length > 0)
  if (!firstVolume) return
  const firstChapter = [...firstVolume.chapters]
    .sort((a, b) => (a.chapterInVolume ?? a.chapterIndex ?? 0) - (b.chapterInVolume ?? b.chapterIndex ?? 0))[0]
  if (firstChapter?.id) {
    readChapter(firstChapter.id)
  }
}

onMounted(async () => {
  await loadNovelDetail()
  await Promise.all([loadVolumes(), loadInteraction(), loadRelated(), loadRelations()])
})

watch(
  () => route.params.id,
  async (id) => {
    novelId.value = toIdString(id)
    await loadNovelDetail()
    await Promise.all([loadVolumes(), loadInteraction(), loadRelated(), loadRelations()])
  },
)
</script>
