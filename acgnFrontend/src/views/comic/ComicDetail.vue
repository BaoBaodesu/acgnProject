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
          <img class="cover" :src="detail.cover" :alt="detail.title" />
          <div class="info">
            <h1>{{ detail.title }}</h1>
            <div class="sub">
              {{ detail.author }} · {{ detail.publishDate }} · {{ detail.region }}
            </div>

            <div class="chips">
              <span class="chip" v-for="t in (detail.tags || [])" :key="t">{{ t }}</span>
              <span v-if="detail.status" class="chip type">{{ detail.status }}</span>
              <span v-if="detail.score" class="chip score">评分 {{ detail.score }}</span>
            </div>

            <div class="mt-3 flex flex-wrap items-center gap-2 text-xs">
              <span
                  v-if="accessInfo.vipOnly"
                  class="inline-flex items-center rounded-full bg-amber-100 px-2 py-1 font-semibold text-amber-700"
              >会员专享</span>
              <span
                  v-if="pricePoints > 0"
                  class="inline-flex items-center rounded-full bg-indigo-100 px-2 py-1 font-semibold text-indigo-700"
              >点数 {{ pricePoints }}</span>
              <span
                  v-if="accessInfo.unlocked"
                  class="inline-flex items-center rounded-full bg-emerald-100 px-2 py-1 font-semibold text-emerald-700"
              >已解锁</span>
            </div>

            <div
                v-if="needUnlock"
                class="mt-3 flex flex-wrap items-center gap-3 text-sm"
            >
              <button
                  class="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-3 py-2 font-medium text-white shadow-sm transition hover:bg-indigo-700 disabled:opacity-60"
                  :disabled="unlockLoading"
                  @click="unlockWithPoints"
              >
                使用 {{ pricePoints }} 点数解锁
              </button>
              <span class="text-xs text-slate-500">
                点数余额：{{ accessInfo.pointsBalance != null ? accessInfo.pointsBalance : 0 }} 点
              </span>
            </div>

            <div class="mt-4 flex flex-wrap items-center gap-3 text-sm">
              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                  :class="interaction.liked ? 'border-blue-500 text-blue-600 bg-blue-50' : 'border-slate-300 text-slate-700'"
                  @click="onToggleLike"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.liked ? HandThumbUpIcon : HandThumbUpOutline" class="h-5 w-5" />
                <span>点赞</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                  :class="interaction.disliked ? 'border-slate-500 text-slate-700 bg-slate-100' : 'border-slate-300 text-slate-700'"
                  @click="onToggleDislike"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.disliked ? HandThumbDownIcon : HandThumbDownOutline" class="h-5 w-5" />
                <span>不喜欢</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                  :class="interaction.favorited ? 'border-pink-500 text-pink-600 bg-pink-50' : 'border-slate-300 text-slate-700'"
                  @click="onToggleFavorite"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.favorited ? HeartIcon : HeartOutline" class="h-5 w-5" />
                <span>收藏</span>
              </button>

              <button
                  class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                  :class="interaction.followed ? 'border-emerald-500 text-emerald-600 bg-emerald-50' : 'border-slate-300 text-slate-700'"
                  @click="onToggleFollow"
                  :disabled="interactionLoading"
              >
                <component :is="interaction.followed ? BookmarkIcon : BookmarkOutline" class="h-5 w-5" />
                <span>{{ interaction.followed ? '已追漫' : '追漫' }}</span>
              </button>
            </div>

            <div class="ops">
              <button class="btn primary" @click="goRead">阅读漫画</button>
            </div>

            <div class="sum">
              <p :class="{ clip: clipSummary }">{{ detail.summary }}</p>
              <button class="link" @click="clipSummary = !clipSummary">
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
        <div class="grid">
          <ComicCard
              v-for="c in related"
              :key="c.id"
              :cover="c.cover"
              :title="c.title"
              :date="c.publishDate"
              :desc="c.summary"
              :tag="c.tag"
              :score="c.score"
              @click="goDetail(c.id)"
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
} from '@heroicons/vue/24/outline'
import { getComicDetail, getComicChapters, getRelatedComics } from '@/api/comicApi.js'
import {
  fetchComicInteraction,
  toggleComicDislike,
  toggleComicFavorite,
  toggleComicFollow,
  toggleComicLike,
} from '@/api/comicInteraction'
import { fetchContentAccess, unlockContent } from '@/api/contentAccess'
import { ElMessage } from 'element-plus'
import ChapterList from '@/components/comic/ChapterList.vue'
import ComicCard from '@/components/comic/ComicCard.vue'
import ContentState from '@/components/ContentState.vue'

const route = useRoute()
const router = useRouter()

const id = ref(route.params.id ? String(route.params.id) : "")
const contentId = computed(() => Number(route.params.id || 0))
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

const accessInfo = ref({
  vipOnly: false,
  pricePoints: 0,
  unlocked: false,
  vip: false,
  pointsBalance: 0,
  accessible: true,
})
const accessLoading = ref(false)
const unlockLoading = ref(false)

const pricePoints = computed(() => accessInfo.value?.pricePoints || 0)
const needUnlock = computed(() => pricePoints.value > 0 && !accessInfo.value?.unlocked)

// 计算第一章节ID（用于阅读按钮）
const firstChapterId = computed(() =>
    Array.isArray(chapters.value) && chapters.value.length ? chapters.value[0].id : null
)

// 阅读逻辑
function goRead() {
  if (!detail.value?.id) return
  const query = firstChapterId.value ? { chapterId: firstChapterId.value } : {}
  router.push({ name: 'ReaderModule', params: { id: detail.value.id }, query })
}

// 跳转到详情（相关漫画点击）
function goDetail(comicId) {
  if (comicId != null) router.push(`/comic/${comicId}`)
}

async function loadInteraction() {
  if (!contentId.value) return
  const res = await fetchComicInteraction(contentId.value)
  if (res.code === 200 && res.data) {
    interaction.value = res.data
  }
}

async function loadAccess() {
  if (!contentId.value) return
  accessLoading.value = true
  try {
    const res = await fetchContentAccess(contentId.value)
    if (res.code === 200) {
      accessInfo.value = res.data || {}
    }
  } finally {
    accessLoading.value = false
  }
}

async function unlockWithPoints() {
  if (!contentId.value || unlockLoading.value) return
  unlockLoading.value = true
  try {
    const res = await unlockContent(contentId.value)
    if (res.code === 200) {
      accessInfo.value = res.data || accessInfo.value
      ElMessage.success('解锁成功')
    } else {
      ElMessage.error(res.message || '解锁失败')
    }
  } catch (error) {
    ElMessage.error(error?.message || '解锁失败')
  } finally {
    unlockLoading.value = false
  }
}

async function onToggleLike() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleComicLike(contentId.value)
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
    const res = await toggleComicDislike(contentId.value)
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
    const res = await toggleComicFavorite(contentId.value)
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
    const res = await toggleComicFollow(contentId.value)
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
      getRelatedComics(id.value)
    ])
    detail.value = detailData || null
    chapters.value = Array.isArray(chaptersData?.items) ? chaptersData.items : []
    related.value = Array.isArray(relatedData) ? relatedData : []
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
  loadAccess()
})

watch(() => route.params.id, (next) => {
  if (next != null) {
    id.value = String(next)
    loadDetail()
    loadInteraction()
    loadAccess()
  }
})
</script>

<style scoped>
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
  display: block;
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
.cover {
  width: 100%;
  max-width: 450px;
  aspect-ratio: 7 / 10; /* B5竖版比例 */
  object-fit: cover;
  display: block;
  border-radius: 12px;
  border: 1px solid #eaeaea;
  overflow: hidden;
}
.info {
  width: 100%;
  max-width: 1100px;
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
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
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

/* 相关作品网格 */
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
@media (max-width: 1024px) {
  .top { flex-direction: column; }
  .grid { grid-template-columns: repeat(2, 1fr); }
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
