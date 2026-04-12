<template>
  <div class="page-wrap">
    <ContentState
      :loading="isLoading"
      :error="loadError"
      :empty="!detail"
      empty-description="未找到番剧详情"
      @retry="loadDetail"
    >
      <div class="page" v-if="detail">
        <div class="top module-box">
          <img class="cover" :src="detail.cover" :alt="detail.title" />
          <div class="info">
            <h1>{{ detail.title }}</h1>
            <div class="sub">
              {{ detail.originalTitle }} · {{ detail.seasonYear }} {{ detail.seasonQuarter }} · {{ detail.region }}
            </div>

            <div class="chips">
              <span class="chip" v-for="t in detailTags" :key="t">{{ t }}</span>
              <span v-if="detail.status" class="chip type">{{ detail.status }}</span>
              <span v-if="detail.score" class="chip score">评分 {{ detail.score }}</span>
            </div>

            <div class="mt-4 flex flex-wrap items-center gap-3 text-sm">
              <button
                class="inline-flex items-center gap-1 rounded-full border px-3 py-1 transition hover:bg-slate-100 disabled:opacity-60"
                :class="interaction.followed ? 'border-emerald-500 text-emerald-600 bg-emerald-50' : 'border-slate-300 text-slate-700'"
                @click="onToggleFollow"
                :disabled="interactionLoading"
              >
                <component :is="interaction.followed ? BellIcon : BellOutline" class="h-5 w-5" />
                <span>{{ interaction.followed ? '已追番' : '追番' }}</span>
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
              <button class="btn primary" @click="goPlay">播放</button>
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

      <div class="module-box" v-if="Array.isArray(episodes) && episodes.length">
        <EpisodeList :episodes="episodes" :content-id="detail?.id" />
      </div>
      <div class="module-box" v-else>
        <div class="coming-soon">敬请期待</div>
      </div>

      <div class="module-box" v-if="Array.isArray(detail?.staff) && detail.staff.length">
        <h3 class="module-title">制作/主创</h3>
        <ul class="staff">
          <li v-for="s in detail.staff" :key="(s.role || '') + (s.name || '')">
            {{ s.role }}：{{ s.name }}
          </li>
        </ul>
      </div>

      <div class="module-box" v-if="Array.isArray(related) && related.length">
        <h3 class="module-title">相关作品</h3>
        <div class="grid">
          <AnimeCard
            v-for="a in related"
            :key="a.id"
            :cover="a.cover"
            :title="a.title"
            :date="`${a.seasonYear} ${a.seasonQuarter}`"
            :desc="a.summary"
            :tag="a.tag"
            :score="a.score"
            :score-label="a.scoreLabel"
            @click="goDetail(a.id)"
          />
        </div>
      </div>
    </ContentState>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BellIcon } from '@heroicons/vue/24/solid'
import { BellIcon as BellOutline, LinkIcon } from '@heroicons/vue/24/outline'
import { ElMessage } from 'element-plus'
import { getAnimeDetail, getAnimeEpisodes, toAbsoluteUrl } from '@/api/animeApi.js'
import { getRelatedAnime } from '@/api/portal/recommendApi'
import { fetchAnimeInteraction, toggleAnimeFollow } from '@/api/animeInteraction'
import EpisodeList from '@/components/anime/EpisodeList.vue'
import AnimeCard from '@/components/anime/AnimeCard.vue'
import ContentState from '@/components/ContentState.vue'
import { toIdString } from '@/js/id'
import { useBreadcrumbTitlesStore } from '@/stores/breadcrumbTitles'
import { getContentRelations, CONTENT_TYPE_LABEL, CONTENT_TYPE_ROUTE } from '@/api/contentRelationApi'

const route = useRoute()
const router = useRouter()
const breadcrumbTitles = useBreadcrumbTitlesStore()
let detailRequestSeq = 0

const normalizeAnimeId = (value) => {
  const text = String(value ?? '').trim()
  return /^\d+$/.test(text) && text !== '0' ? text : ''
}

const id = ref(normalizeAnimeId(route.params.id))
const contentId = computed(() => normalizeAnimeId(route.params.id))

const detail = ref(null)
const episodes = ref([])
const related = ref([])
const clipSummary = ref(true)
const isLoading = ref(true)
const loadError = ref(null)
const interactionLoading = ref(false)
const interaction = ref({
  followed: false,
  watchedEpNo: 0,
  watchedEpisodeId: null,
})
const relations = ref([])

const relationButtons = computed(() =>
  relations.value.map((r) => ({
    type: r.target_type,
    label: '相关' + (CONTENT_TYPE_LABEL[r.target_type] || ''),
    route: (CONTENT_TYPE_ROUTE[r.target_type] || '/') + String(r.target_id ?? ''),
  }))
)

const firstEpId = computed(() =>
  Array.isArray(episodes.value) && episodes.value.length ? episodes.value[0].id : null
)

const preferredPlayEpisodeId = computed(() => {
  const watchedId = toIdString(interaction.value?.watchedEpisodeId)
  if (!watchedId) return firstEpId.value ? toIdString(firstEpId.value) : null
  const exists = episodes.value.some((item) => toIdString(item.id) === watchedId)
  return exists ? watchedId : (firstEpId.value ? toIdString(firstEpId.value) : null)
})

const detailTags = computed(() => {
  const raw = detail.value?.tags
  let tags = []

  if (Array.isArray(raw)) {
    tags = raw
  } else if (typeof raw === 'string') {
    tags = raw.split(/[\s,，、]+/)
  }

  const normalized = []
  const seen = new Set()

  for (const tag of tags) {
    const text = String(tag ?? '').trim()
    if (text && !seen.has(text)) {
      seen.add(text)
      normalized.push(text)
    }
  }

  return normalized
})

const summaryText = computed(() => detail.value?.summary || '暂无简介')

const formatHotValue = (value) => {
  const num = Number(value)
  if (!Number.isFinite(num)) return ''
  return String(Math.round(num))
}

const toggleSummary = () => {
  clipSummary.value = !clipSummary.value
}

function goPlay() {
  if (!detail.value?.id) return
  const query = preferredPlayEpisodeId.value ? { episodeId: toIdString(preferredPlayEpisodeId.value) } : {}
  if (detail.value?.title) {
    query.title = detail.value.title
  }
  router.push({ name: 'Player', params: { id: detail.value.id }, query })
}

function goDetail(animeId) {
  const normalizedId = normalizeAnimeId(animeId)
  if (!normalizedId) {
    ElMessage.warning('番剧ID无效，无法跳转')
    return
  }
  router.push(`/anime/${normalizedId}`)
}

async function loadRelations() {
  if (!contentId.value) {
    relations.value = []
    return
  }
  try {
    const res = await getContentRelations(contentId.value)
    relations.value = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : [])
  } catch (e) {
    relations.value = []
  }
}

async function loadInteraction() {
  if (!contentId.value) {
    interaction.value = {
      followed: false,
      watchedEpNo: 0,
      watchedEpisodeId: null,
    }
    return
  }
  try {
    const res = await fetchAnimeInteraction(contentId.value)
    if (res.code === 200 && res.data) {
      interaction.value = res.data
    }
  } catch (error) {
    console.warn('加载番剧互动状态失败（可能未登录）', error)
  }
}

async function onToggleFollow() {
  if (!contentId.value || interactionLoading.value) return
  interactionLoading.value = true
  try {
    const res = await toggleAnimeFollow(toIdString(contentId.value))
    if (res.code === 200) {
      interaction.value.followed = res.data
    }
  } finally {
    interactionLoading.value = false
  }
}

async function loadDetail() {
  const currentId = id.value
  const requestSeq = ++detailRequestSeq
  if (!currentId) {
    loadError.value = '番剧ID无效'
    detail.value = null
    episodes.value = []
    related.value = []
    isLoading.value = false
    return
  }

  isLoading.value = true
  loadError.value = null

  try {
    const [detailData, episodesData, relatedData] = await Promise.all([
      getAnimeDetail(currentId),
      getAnimeEpisodes(currentId),
      getRelatedAnime(currentId, 4),
    ])
    if (requestSeq !== detailRequestSeq) return

    detail.value = detailData || null
    if (detail.value?.id != null && detail.value?.title != null) {
      breadcrumbTitles.setAnimeTitle(detail.value.id, detail.value.title)
    }

    episodes.value = Array.isArray(episodesData) ? episodesData : []
    const relatedItems = Array.isArray(relatedData?.data) ? relatedData.data : []
    related.value = relatedItems
      .slice(0, 4)
      .map((item) => ({
        id: normalizeAnimeId(item.contentId ?? item.id),
        cover: toAbsoluteUrl(item.coverUrl || item.cover || item.image || item.pic || ''),
        title: item.title || item.name || '',
        summary: item.reasonText ?? item.summary ?? '',
        score: item.hotScore != null ? formatHotValue(item.hotScore) : (item.score ?? ''),
        scoreLabel: item.hotScore != null ? '热度' : '评分',
        seasonYear: '',
        seasonQuarter: '',
        tag: item.badgeText || item.tag || '',
      }))
      .filter((item) => item.id)
  } catch (error) {
    if (requestSeq !== detailRequestSeq) return
    console.error('加载番剧详情失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    detail.value = null
    episodes.value = []
    related.value = []
  } finally {
    if (requestSeq !== detailRequestSeq) return
    isLoading.value = false
  }
}

onMounted(() => {
  loadDetail()
  loadInteraction()
  loadRelations()
})

watch(
  () => route.params.id,
  (next) => {
    id.value = normalizeAnimeId(next)
    loadDetail()
    loadInteraction()
    loadRelations()
  }
)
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

.top {
  display: flex;
  align-items: center;
  gap: 14px;
}

.cover {
  width: 100%;
  max-width: 600px;
  aspect-ratio: 16 / 9;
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

.chip.type {
  background: #e6f0ff;
  border-color: #99b9ff;
  color: #2b4ca1;
}

.chip.score {
  background: #ffe08a;
  border-color: #ffd36a;
  color: #3b2f00;
}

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

.btn.primary:hover {
  transform: scale(1.05);
}

.btn.primary:active {
  transform: translateY(1px);
}

.sum {
  margin-top: 6px;
}

.sum p {
  color: #444;
  line-height: 1.8;
  font-size: clamp(14px, 1.3vw, 16px);
}

.clip {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 1;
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

.link:hover {
  transform: scale(1.05);
}

.module-title {
  margin: 4px 0 12px;
  font-weight: 700;
}

.staff {
  color: #333;
  line-height: 1.8;
  padding-left: 18px;
}

.coming-soon {
  color: #999;
  font-size: 16px;
  text-align: center;
  padding: 32px 0;
}

.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

@media (max-width: 1024px) {
  .top {
    flex-direction: column;
  }

  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 1600px) {
  .page-wrap {
    max-width: 1400px;
    padding: 16px 20px;
  }
}

@media (max-width: 1200px) {
  .cover {
    max-width: 500px;
  }

  .info {
    max-width: 700px;
  }

  .grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 1000px) {
  .main-container {
    padding: 14px;
  }

  .module-box {
    padding: 14px;
  }

  h1 {
    font-size: clamp(20px, 5.2vw, 26px);
  }

  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
