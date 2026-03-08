<!-- src/views/ComicDetail.vue -->
<template>
  <div class="page-wrap">
    <ContentState
        :loading="isLoading"
        :error="loadError"
        :empty="!detail"
        empty-description="未找到漫画详情"
        @retry="loadDetail"
    >
      <!-- 顶部信息 -->
      <div class="page" v-if="detail">
        <div class="top module-box">
          <div class="cover-wrap">
            <img
                class="cover-img"
                :src="detail.cover"
                :alt="detail.title"
                loading="lazy"
                decoding="async"
            />
          </div>
          <div class="info">
            <h1>{{ detail.title }}</h1>
            <div class="sub" v-if="detailMeta">{{ detailMeta }}</div>

            <div class="chips">
              <span class="chip" v-for="t in detailTags" :key="t">{{ t }}</span>
              <span v-if="detail.statusText || detail.status" class="chip type">{{ detail.statusText || detail.status }}</span>
              <span v-if="detail.score" class="chip score">评分 {{ detail.score }}</span>
            </div>

            <div class="mt-4 flex flex-wrap items-center gap-3 text-sm">
              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                  :class="interaction.followed ? 'border-emerald-500 text-emerald-600 bg-emerald-50' : 'border-slate-300 text-slate-700'"
                  @click="onToggleFollow"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.followed ? BookmarkIcon : BookmarkOutline" class="h-5 w-5" />
                <span>{{ interaction.followed ? '已追漫' : '追漫' }}</span>
              </button>

              <button
                v-for="rel in relationButtons"
                :key="rel.type"
                class="inline-flex items-center gap-1 rounded-full border border-slate-300 px-3 py-1 text-slate-700 transition hover:bg-slate-100"
                @click="$router.push(rel.route)"
              >
                <LinkIcon class="h-4 w-4" />
                <span>{{ rel.label }}</span>
              </button>
            </div>

            <div class="ops">
              <button class="btn primary" @click="goRead">阅读漫画</button>
            </div>

            <div class="sum">
              <p :class="{ clip: clipSummary }">{{ summaryText }}</p>
              <button class="link" @click="toggleSummary">
                {{ clipSummary ? '展开' : '收起' }}
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 章节列表 -->
      <div class="module-box" v-if="Array.isArray(chapters) && chapters.length">
        <ChapterList :chapters="chapters" :content-id="detail?.id" />
      </div>
      <!-- 无媒资占位 -->
      <div class="module-box" v-else>
        <div class="coming-soon">敬请期待</div>
      </div>

      <!-- 作者/主创信息 -->
      <div class="module-box" v-if="Array.isArray(detail?.staff) && detail.staff.length">
        <h3 class="module-title">作者 / 主创</h3>
        <ul class="staff">
          <li v-for="s in detail.staff" :key="(s.role || '') + (s.name || '')">
            {{ s.role }}：{{ s.name }}
          </li>
        </ul>
      </div>

      <!-- 相关漫画 -->
      <div class="module-box" v-if="Array.isArray(related) && related.length">
        <h3 class="module-title">相关漫画</h3>
        <div class="related-grid">
          <ComicCard
              v-for="c in related"
              :key="c.id"
              class="related-card"
              :cover="c.cover"
              :title="c.title"
              :date="c.publishDate"
              :desc="c.summary"
              :tag="c.tag"
              :score="c.score"
              :score-label="c.scoreLabel"
              @click="goDetail(c)"
          />
        </div>
      </div>
    </ContentState>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  HandThumbUpIcon,
  HandThumbDownIcon,
  HeartIcon,
  BookmarkIcon,
} from '@heroicons/vue/24/solid'
import {
  HandThumbUpIcon as HandThumbUpOutline,
  HandThumbDownIcon as HandThumbDownOutline,
  HeartIcon as HeartOutline,
  BookmarkIcon as BookmarkOutline,
  LinkIcon,
} from '@heroicons/vue/24/outline'
import { getComicDetail, getComicChapters, toAbsoluteUrl } from '@/api/comicApi.js'
import { getRelatedComic } from '@/api/portal/recommendApi'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'
import {
  fetchComicInteraction,
  toggleComicDislike,
  toggleComicFavorite,
  toggleComicFollow,
  toggleComicLike,
} from '@/api/comicInteraction'
import ChapterList from '@/components/comic/ChapterList.vue'
import ComicCard from '@/components/comic/ComicCard.vue'
import ContentState from '@/components/ContentState.vue'
import { toIdString } from '@/js/id'
import { getContentRelations, CONTENT_TYPE_LABEL, CONTENT_TYPE_ROUTE } from '@/api/contentRelationApi'

const route = useRoute()
const router = useRouter()

const id = ref(toIdString(route.params.id))
const contentId = computed(() => toIdString(route.params.id))
const detail = ref(null)
const chapters = ref([])
const related = ref([])
const clipSummary = ref(true)
const isLoading = ref(true)
const loadError = ref(null)
const interactionLoading = ref(false)
const interaction = ref({
  liked: false,
  disliked: false,
  favorited: false,
  followed: false,
  lastReadChapterIndex: 0,
})
const relations = ref([])
const relationButtons = computed(() =>
  relations.value.map(r => ({
    type: r.target_type,
    label: '相关' + (CONTENT_TYPE_LABEL[r.target_type] || ''),
    route: (CONTENT_TYPE_ROUTE[r.target_type] || '/') + String(r.target_id ?? ''),
  }))
)

const detailTags = computed(() => {
  // 后端返回的 tags 字段可能是字符串（逗号分隔）或 tagList 数组
  const sources = [
    detail.value?.tags,
    detail.value?.tagList,
    detail.value?.raw?.tagList,
    detail.value?.raw?.tagObjects,
    detail.value?.raw?.tags,
  ]
  const normalized = []
  const seen = new Set()
  const push = (value) => {
    const text = String(value ?? '').trim()
    if (!text || seen.has(text)) return
    seen.add(text)
    normalized.push(text)
  }
  const handle = (input) => {
    if (!input) return
    if (Array.isArray(input)) {
      input.forEach(item => {
        if (item == null) return
        if (typeof item === 'object') {
          push(item.name ?? item.tagName ?? item.label ?? item.id ?? item.tagId)
          return
        }
        push(item)
      })
      return
    }
    if (typeof input === 'string') {
      input.split(/[,，]/).forEach(piece => push(piece))
      return
    }
    if (typeof input === 'object') {
      push(input.name ?? input.tagName ?? input.label ?? input.id ?? input.tagId)
      return
    }
    push(input)
  }
  sources.forEach(handle)
  return normalized
})

const detailMeta = computed(() => {
  const parts = []
  const current = detail.value ?? {}
  if (current.author) parts.push(current.author)
  if (current.publishDate) parts.push(current.publishDate)
  if (current.region) parts.push(current.region)
  if (current.totalChapters) parts.push(`共${current.totalChapters}话`)
  if (current.updateTime) parts.push(`更新 ${current.updateTime}`)
  return parts.filter(Boolean).join(' · ')
})

const summaryText = computed(() => detail.value?.summary || '暂无简介')

const formatHotValue = (value) => {
  const num = Number(value)
  if (!Number.isFinite(num)) return ''
  return String(Math.round(num))
}

// 计算第一章节ID（用于阅读按钮）
const firstChapterId = computed(() =>
    Array.isArray(chapters.value) && chapters.value.length ? chapters.value[0].id : null
)

const toggleSummary = () => {
  clipSummary.value = !clipSummary.value
}

// 阅读逻辑
function goRead() {
  if (!detail.value?.id) return
  const query = firstChapterId.value ? { chapterId: toIdString(firstChapterId.value) } : {}
  router.push({ name: 'ReaderModule', params: { id: detail.value.id }, query })
}

// 跳转到详情（相关漫画点击）
function goDetail(comic) {
  const normalizedId = toIdString(comic.id)
  const title = comic.title || ''
  if (normalizedId) {
    router.push({ name: 'ComicDetail', params: { id: normalizedId }, query: { title } })
  }
}

async function loadRelations() {
  if (!contentId.value) return
  try {
    const res = await getContentRelations(contentId.value)
    relations.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : [])
  } catch (e) {
    relations.value = []
  }
}

async function loadInteraction() {
  if (!contentId.value) return
  try {
    const res = await fetchComicInteraction(toIdString(contentId.value))
    if (res.code === 200 && res.data) {
      interaction.value = res.data
    }
  } catch (error) {
    // 未登录时后端会返回 401，这里忽略错误即可，让未登录用户正常浏览详情页
    console.warn('加载漫画互动状态失败（可能未登录）', error)
  }
}

async function onToggleLike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleComicLike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.liked = res.data
      if (res.data) interaction.value.disliked = false
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleDislike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleComicDislike(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.disliked = res.data
      if (res.data) interaction.value.liked = false
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleFavorite() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleComicFavorite(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.favorited = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

async function onToggleFollow() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleComicFollow(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.followed = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

// 加载漫画详情
async function loadDetail() {
  isLoading.value = true
  loadError.value = null
  try {
    const [detailData, chaptersData, relatedData] = await Promise.all([
      getComicDetail(id.value),
      getComicChapters(id.value),
      getRelatedComic(id.value, 5)
    ])
    detail.value = detailData || null
    const titlesStore = useBreadcrumbTitlesStore()
    if (detail.value?.id != null && detail.value?.title != null) {
      titlesStore.setComicTitle(detail.value.id, detail.value.title)
    }
    chapters.value = Array.isArray(chaptersData?.items) ? chaptersData.items : []
    const relatedItems = Array.isArray(relatedData?.data) ? relatedData.data : []
    related.value = relatedItems.slice(0, 5).map(item => ({
      id: item.contentId ?? item.id,
      cover: toAbsoluteUrl(item.coverUrl || item.cover || ''),
      title: item.title || '',
      publishDate: '',
      summary: item.reasonText ?? item.summary ?? '',
      tag: item.badgeText || item.tag || '',
      score: item.hotScore != null ? formatHotValue(item.hotScore) : (item.score ?? ''),
      scoreLabel: item.hotScore != null ? '热度' : '评分'
    }))
  } catch (error) {
    console.error('加载漫画详情失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    detail.value = null
    chapters.value = []
    related.value = []
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  loadDetail()
  loadInteraction()
  loadRelations()
})

watch(() => route.params.id, (next) => {
  if (next != null) {
    id.value = toIdString(next)
    loadDetail()
    loadInteraction()
    loadRelations()
  }
})
</script>

<style scoped>
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 220px);
}

.page-wrap :deep(.content-state) {
  min-height: inherit;
}

.page {
  max-width: 1600px;
  padding: 16px;
}
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .06);
  border: 1px solid #eaeaea;
}

/* 顶部信息 */
.top {
  display: flex;
  align-items: center;
  gap: 14px;
}
/* 顶部信息 */
.top {
  display: flex;
  align-items: flex-start; /* 原来是 center，改为顶对齐更像详情页 */
  gap: 14px;
}

/* 封面容器：控制“占比”和“比例” */
.cover-wrap {
  flex: 0 0 clamp(210px, 22vw, 320px); /* 封面不要再占到 450px 那么大 */
  width: clamp(210px, 22vw, 320px);
  aspect-ratio: 3 / 4; /* 更常见的封面比例（比 7/10 更耐看） */
  border-radius: 12px;
  border: 1px solid #eaeaea;
  overflow: hidden;
  background: #f3f4f6;
}

/* 图片填充容器 */
.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

/* 信息区：避免 flex 下文字被挤压溢出 */
.info {
  width: 100%;
  max-width: 1100px;
  min-width: 0; /* 关键：允许文字换行，不会把布局顶坏 */
}
/* 相关漫画：一行 5 个卡片 */
.related-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
  align-items: start;
  justify-content: start;
}


/* 让卡片别被拉得太宽，统一上限 */
.related-grid :deep(.related-card) {
  width: 100%;
  max-width: 320px;
}


/* 统一封面图视觉：比例、圆角、边框、裁切 */
.related-grid :deep(.related-card img) {
  width: 100%;
  aspect-ratio: 3 / 4; /* 和顶部封面一致 */
  object-fit: cover;
  display: block;
  border-radius: 12px;
  border: 1px solid #eaeaea;
  background: #f3f4f6;
}

h1 {
  margin: .2em 0 .1em;
  font-size: clamp(22px, 2.4vw, 34px);
  line-height: 1.2;
  font-weight: 800;
}
.sub {
  color: #666;
  font-size: clamp(13px, 1.2vw, 15px);
}

/* 芯片 */
.chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin: 10px 0 6px;
  justify-content: left;
}
.chip {
  background: #f7f7f7;
  border: 1px solid #ddd;
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 12px;
  line-height: 1.2;
}
.chip.type { background: #e6f0ff; border-color: #99b9ff; color: #2b4ca1; }
.chip.score { background: #ffe08a; border-color: #ffd36a; color: #3b2f00; }

/* 操作与简介 */
.ops {
  margin: 6px 0 4px;
  padding-top: 10px;
}
.btn.primary {
  background: #2ee59d;
  color: #111;
  border: none;
  border-radius: 999px;
  padding: 10px 18px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 6px 14px rgba(46, 229, 157, .25);
}
.btn.primary:hover { transform: scale(1.05); }
.btn.primary:active { transform: translateY(1px); }

.sum { margin-top: 6px; }
.sum p {
  color: #444;
  line-height: 1.8;
  font-size: clamp(14px, 1.3vw, 16px);
}
.clip {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  line-clamp: 1;
  overflow: hidden;
}
.link {
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 999px;
  padding: 5px 10px;
  cursor: pointer;
  margin-top: 6px;
  font-size: 12px;
  transition: all 0.2s ease;
}
.link:hover { transform: scale(1.05); }

/* 主创与相关漫画 */
.module-title { margin: 4px 0 12px; font-weight: 700; }
.staff { color: #333; line-height: 1.8; padding-left: 18px; }

/* 无媒资占位 */
.coming-soon {
  color: #999;
  font-size: 16px;
  text-align: center;
  padding: 32px 0;
}

/* 相关作品网格 */
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
@media (max-width: 1024px) {
  .top { flex-direction: column; }

  .cover-wrap {
    width: min(100%, 380px);  /* 小屏封面别太大 */
    flex-basis: auto;
    margin: 0 auto;          /* 居中 */
  }
  .related-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .related-grid :deep(.related-card) {
    max-width: none;
  }
  .info { max-width: 100%; }
}

/* 响应式优化 */
@media (max-width: 1200px) {
  .cover { max-width: 400px; }
  .info { max-width: 700px; }
}
@media (max-width: 1000px) {
  .page-wrap { padding: 12px; }
  h1 { font-size: clamp(20px, 5.2vw, 26px); }
}
</style>
