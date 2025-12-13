<template>
  <div class="page-wrap">
    <ContentState
        :loading="isLoading"
        :error="loadError"
        :empty="!detail"
        empty-description="未找到番剧详情"
        @retry="loadDetail"
    >
      <!-- 顶部信息 -->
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

            <div class="ops">
              <button class="btn primary" @click="goPlay">播放</button>
            </div>

            <div class="mt-4">
              <InteractionBar
                  v-model:liked="interaction.liked"
                  v-model:disliked="interaction.disliked"
                  v-model:collected="interaction.collected"
                  v-model:subscribed="interaction.subscribed"
                  @like="toggleLike"
                  @dislike="toggleDislike"
                  @collect="toggleCollect"
                  @subscribe="toggleSubscribe"
              />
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

      <!-- 分集列表 -->
      <div class="module-box" v-if="Array.isArray(episodes) && episodes.length">
        <EpisodeList :episodes="episodes" :content-id="detail?.id" />
      </div>

      <!-- 制作/主创 -->
      <div class="module-box" v-if="Array.isArray(detail?.staff) && detail.staff.length">
        <h3 class="module-title">制作/主创</h3>
        <ul class="staff">
          <li v-for="s in detail.staff" :key="(s.role || '') + (s.name || '')">
            {{ s.role }}：{{ s.name }}
          </li>
        </ul>
      </div>

      <!-- 相关作品 -->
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
import { getAnimeDetail, getAnimeEpisodes, getRelatedAnimes } from '@/api/animeApi.js'
import EpisodeList from '@/components/anime/EpisodeList.vue'
import AnimeCard from '@/components/anime/AnimeCard.vue'
import ContentState from '@/components/ContentState.vue'
import InteractionBar from '@/components/anime/InteractionBar.vue'
import {
  fetchAnimeInteraction,
  toggleAnimeDislike,
  toggleAnimeFavorite,
  toggleAnimeFollow,
  toggleAnimeLike
} from '@/api/animeInteraction'

const route = useRoute()
const router = useRouter()

// 1) 从路由获取 id，并做健壮性处理
const id = ref(route.params.id ? String(route.params.id) : "")
const contentNumericId = computed(() => Number(id.value || 0))
const unwrap = (res) => (res && typeof res === 'object' && 'data' in res ? res.data : res)


// 2) 页面状态
const detail = ref(null)     // { cover,title,originalTitle,seasonYear,seasonQuarter,region,tags,status,score,summary,staff:[] }
const episodes = ref([])     // [{ id, epNo, ... }]
const related = ref([])      // [{ id, title, cover, ... }]
const interaction = ref({ liked:false, disliked:false, collected:false, subscribed:false })
const clipSummary = ref(true)
const isLoading = ref(true)
const loadError = ref(null)

// 3) 计算首集 id（用于“播放”按钮）
const firstEpId = computed(() =>
    Array.isArray(episodes.value) && episodes.value.length ? episodes.value[0].id : null
)

const detailTags = computed(() => {
  const raw = detail.value?.tags

  let tags = []
  if (Array.isArray(raw)) {
    tags = raw
  } else if (typeof raw === 'string') {
    tags = raw.split(/[,，]/)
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


// 4) 方法：播放、进入详情
function goPlay() {
  if (!detail.value?.id) return
  const query = firstEpId.value ? { episodeId: firstEpId.value } : {}
  router.push({ name: 'Player', params: { id: detail.value.id }, query })
}
function goDetail(animeId) {
  if (animeId != null) router.push(`/anime/${animeId}`)
}

async function loadInteractionState() {
  if (!contentNumericId.value) return
  try {
    const res = await fetchAnimeInteraction(contentNumericId.value)
    const data = unwrap(res) || {}
    interaction.value.liked = !!data.liked
    interaction.value.disliked = !!data.disliked
    interaction.value.collected = !!data.favorited
    interaction.value.subscribed = !!data.followed
  } catch (error) {
    console.warn('加载互动状态失败', error)
  }
}

async function toggleLike(next) {
  const prev = interaction.value.liked
  interaction.value.liked = next
  try {
    const res = await toggleAnimeLike(contentNumericId.value)
    const liked = !!unwrap(res)
    interaction.value.liked = liked
    if (liked) interaction.value.disliked = false
  } catch (error) {
    interaction.value.liked = prev
  }
}

async function toggleDislike(next) {
  const prev = interaction.value.disliked
  interaction.value.disliked = next
  try {
    const res = await toggleAnimeDislike(contentNumericId.value)
    const disliked = !!unwrap(res)
    interaction.value.disliked = disliked
    if (disliked) interaction.value.liked = false
  } catch (error) {
    interaction.value.disliked = prev
  }
}

async function toggleCollect(next) {
  const prev = interaction.value.collected
  interaction.value.collected = next
  try {
    const res = await toggleAnimeFavorite(contentNumericId.value)
    interaction.value.collected = !!unwrap(res)
  } catch (error) {
    interaction.value.collected = prev
  }
}

async function toggleSubscribe(next) {
  const prev = interaction.value.subscribed
  interaction.value.subscribed = next
  try {
    const res = await toggleAnimeFollow(contentNumericId.value)
    interaction.value.subscribed = !!unwrap(res)
  } catch (error) {
    interaction.value.subscribed = prev
  }
}

// 5) 加载逻辑（并行请求 + 兜底）
async function loadDetail() {
  isLoading.value = true
  loadError.value = null

  try {
    const [detailData, episodesData, relatedData] = await Promise.all([
      getAnimeDetail(id.value),
      getAnimeEpisodes(id.value),
      getRelatedAnimes(id.value),
    ])

    detail.value = detailData || null
    const nextTitle = detail.value?.title ? String(detail.value.title) : ""
    const currentTitle = typeof route.query?.title === 'string' ? route.query.title : ''
    if (nextTitle && nextTitle !== currentTitle) {
      const nextQuery = { ...route.query, title: nextTitle }
      router.replace({ name: 'AnimeDetail', params: { ...route.params }, query: nextQuery })
    } else if (!nextTitle && currentTitle) {
      const nextQuery = { ...route.query }
      delete nextQuery.title
      router.replace({ name: 'AnimeDetail', params: { ...route.params }, query: nextQuery })
    }
    episodes.value = Array.isArray(episodesData) ? episodesData : []
    related.value = Array.isArray(relatedData) ? relatedData : []
    await loadInteractionState()
  } catch (error) {
    console.error('加载番剧详情失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    detail.value = null
    episodes.value = []
    related.value = []
  } finally {
    isLoading.value = false
  }
}

onMounted(loadDetail)

// 6) 若该组件会在同一路由复用（仅 params 变化），监听 id 变化重新拉取
watch(() => route.params.id, (next) => {
  if (next != null) {
      id.value = String(next)
          loadDetail()
        }
})
</script>


<style scoped>
/* 主容器 */
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
  display: block;
}

/* 页面与模块 */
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
  max-width: 600px;
  aspect-ratio: 16 / 9;
  object-fit: cover;
  display: block;
  border-radius: 12px;
  border: 1px solid #eaeaea;
  overflow: hidden;
}
/* 文字信息 */
.info { width: 100%; max-width: 1100px; }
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
.btn.primary:hover{ transform: scale(1.05); }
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
.link:hover{
  transform: scale(1.05);
}

/* 标题、主创、相关 */
.module-title { margin: 4px 0 12px; font-weight: 700; }
.staff { color: #333; line-height: 1.8; padding-left: 18px; }

/* 相关作品栅格*/
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
@media (max-width: 1024px) {
  .top { flex-direction: column; }
  .grid { grid-template-columns: repeat(2, 1fr); }
}

/* —— 响应式 —— */
@media (max-width: 1600px) {
  .page-wrap {
    max-width: 1400px;
    padding: 16px 20px;
  }
}
/* <= 1200px：封面和摘要收紧，网格降到 4 列 */
@media (max-width: 1200px) {
  .cover { max-width: 500px; }
  .info { max-width: 700px; }
  .grid { grid-template-columns: repeat(4, 1fr); }
}

/* <= 1000px：边距缩小，标题略小，网格降到 2 列 */
@media (max-width: 1000px) {
  .main-container { padding: 14px; }
  .module-box { padding: 14px; }
  h1 { font-size: clamp(20px, 5.2vw, 26px); }
  .grid { grid-template-columns: repeat(2, 1fr); }
}
</style>

