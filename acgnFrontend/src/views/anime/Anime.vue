<template>
  <div class="anime-page page-wrapper ">
    <div class="main-container page-container">
      <!-- 左侧容器 -->
      <div class="left-container">
        <div
            v-if="isLoggedIn"
            class="module-box section-card"
        >
          <FollowAnime :list="myFollowList" @enter="goDetail"/>
          <div v-if="totalFollow > followPageSize" class="pagination-wrap">
            <el-pagination
              v-model:current-page="followPage"
              :page-size="followPageSize"
              :total="totalFollow"
              layout="prev, pager, next"
              small
              @current-change="loadMyFollowAnime"
            />
          </div>
        </div>
        <div class="module-box section-card">

          <!-- 新番更新表模块 -->
          <section class="content-section">
            <h2 class="page-title">新番更新表</h2>
            <div class="section-header">
              <div class="filter-bar">
                <button
                    v-for="day in weekFilters"
                    :key="day"
                    :class="{ active: currentDay === day }"
                    @click="currentDay = day"
                >
                  {{ day }}
                </button>
              </div>
              <button type="button" class="more-btn" @click="goScheduleMore">▷ 更多</button>
            </div>
            <div class="card-grid grid-6">
              <div
                  v-for="item in paginatedSchedule"
                  :key="item.id"
                  class="card schedule-card"
                  @click="goDetail(item.id)"
              >
                <img :src="item.cover" class="card-cover"/>
                <div class="card-info">
                  <span class="card-type">{{ item.day }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
                <div class="episode-info">
                  <span v-if="item.latestEpNo" class="episode-text">
                    更新到第{{ item.latestEpNo }}集
                  </span>
                  <span v-else class="episode-empty">暂无剧集</span>
                </div>
              </div>
            </div>
            <div v-if="filteredSchedule.length > schedulePageSize" class="pagination-wrap">
              <el-pagination
                v-model:current-page="schedulePage"
                :page-size="schedulePageSize"
                :total="filteredSchedule.length"
                layout="prev, pager, next"
                small
              />
            </div>
          </section>
        </div>

        <div class="module-box section-card">
          <!-- 新番模块 -->
          <NewSeasonAnime
              :title="seasonTitle"
              :list="paginatedSeasonList"
              @more="goNewAnimeView"
              @enter="goDetail"
          />
          <div v-if="animeList.length > seasonPageSize" class="pagination-wrap">
            <el-pagination
              v-model:current-page="seasonPage"
              :page-size="seasonPageSize"
              :total="animeList.length"
              layout="prev, pager, next"
              small
            />
          </div>
        </div>
      </div>
      <!-- 右侧容器 -->
      <div class="right-container">
        <AnimeRankList title="新番排行榜" :items="newRank" :limit="20" @more="goNewRank" @enter="goDetail"/>
        <AnimeRankList title="热门番剧榜" :items="hotRank" :limit="20" @more="goHotRank" @enter="goDetail"/>
      </div>
    </div>

    <!-- 中间容器 -->
    <div class="center-container page-container">
      <AnimeList/>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from "vue"
import { useRouter } from "vue-router"
import FollowAnime from "@/components/anime/FollowAnime.vue"
import AnimeRankList from "@/components/anime/AnimeRankList.vue"
import NewSeasonAnime from "@/components/anime/NewSeasonAnime.vue"
import AnimeList from "@/views/anime/AnimeList.vue"
import { getAnimeList, getSeasonAnimeConfig, getAnimeEpisodes, toAbsoluteUrl } from "@/api/animeApi.js"
import { getWeeklySchedule } from "@/api/scheduleApi.js"
import { toIdString } from "@/js/id"
import { fetchMyFollowAnime } from "@/api/animeInteraction"
import { useUserStore } from "@/js/user.js"
import { isTokenValid } from "@/js/auth.js"

// ========== 路由 / 登录状态 ==========
const router = useRouter()
const userStore = useUserStore()
const isLoggedIn = computed(() => userStore.isLoggedIn || isTokenValid())
const goDetail = (id) => {
  const normalizedId = toIdString(id)
  if (normalizedId) router.push(`/anime/${normalizedId}`)
}
const goScheduleMore = () => router.push("/anime/list")
const activeSeasonKey = ref("")
const goNewAnimeView = () => router.push({ path: "/anime/new", query: activeSeasonKey.value ? { season: activeSeasonKey.value } : undefined })
const goNewRank = () => router.push("/new-rank")
const goHotRank = () => router.push("/hot-rank")
const goEpisode = (animeId, episode) => {
  if (!animeId) return
  const episodeId = episode?.id ? toIdString(episode.id) : ""
  const query = episodeId ? { episodeId } : {}
  router.push({ name: "Player", params: { id: toIdString(animeId) }, query })
}

// ========== 基础常量 ==========
const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
const WEEKDAY_LABELS = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const FALLBACK_DAY = "最新更新"

// ========== 响应式数据（统一从后端填充，初始兜底为空） ==========
const animeList = ref([])       // 十月新番卡片区
const scheduleList = ref([])    // 周更新表
const myFollowList = ref([])    // 我的追番
const newRank = ref([])         // 新番排行榜
const hotRank = ref([])         // 热门番剧榜

const isLoading = ref(false)
const loadError = ref("")

// ========== 分页：每页最多 20 条 ==========
const schedulePageSize = 20
const seasonPageSize = 20
const followPageSize = 20
const schedulePage = ref(1)
const seasonPage = ref(1)
const followPage = ref(1)
const totalFollow = ref(0)

// ========== 计算属性：周筛选 ==========
const weekFilters = [FALLBACK_DAY, "周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const currentDay = ref(FALLBACK_DAY)
const filteredSchedule = computed(() =>
    currentDay.value === FALLBACK_DAY
        ? scheduleList.value
        : scheduleList.value.filter(item => item.day === currentDay.value)
)
const paginatedSchedule = computed(() => {
  const list = filteredSchedule.value
  const totalCount = list.length
  const maxPage = Math.max(1, Math.ceil(totalCount / schedulePageSize))
  const page = Math.min(schedulePage.value, maxPage)
  const start = (page - 1) * schedulePageSize
  return list.slice(start, start + schedulePageSize)
})
const paginatedSeasonList = computed(() => {
  const list = animeList.value
  const totalCount = list.length
  const maxPage = Math.max(1, Math.ceil(totalCount / seasonPageSize))
  const page = Math.min(seasonPage.value, maxPage)
  const start = (page - 1) * seasonPageSize
  return list.slice(start, start + seasonPageSize)
})

// ========== 标题 ==========
function getSeasonTitleByMonth(d = new Date()) {
  const y = d.getFullYear()
  const m = d.getMonth() + 1
  return `${y}年${m.toString().padStart(2, "0")}月新番`
}
const seasonTitle = ref(getSeasonTitleByMonth())

// ========== 工具函数 ==========
function inferScheduleDay(item) {
  if (item?.day) return item.day
  const rawDate = item?.releaseDate || item?.date
  if (!rawDate) return FALLBACK_DAY
  const date = new Date(rawDate)
  if (!Number.isFinite(date.getTime())) return FALLBACK_DAY
  const dayIndex = date.getDay()
  return WEEK_MAP[dayIndex] ?? FALLBACK_DAY
}

const buildFollowList = (items) =>
    items.slice(0, 8).map(item => ({
      id: item.id,
      title: item.title,
      cover: item.cover,
    }))

const buildRankList = (items) =>
    items.map((item, index) => ({
      id: item.id,
      title: item.title,
      extra: item.releaseDate ? `开播：${item.releaseDate}` : `排名 ${index + 1}`,
      cover: item.cover,
    }))

const buildSeasonCards = (items) =>
    items.slice(0, 8).map(item => ({
      id: item.id,
      tag: item.tag || item.status || "新作",
      tagClass: item.tagClass || (item.statusCode === 2 ? "tag-continue" : "tag-new"),
      title: item.title,
      date: item.date || item.releaseDate || "待定",
      cover: item.cover,
      desc: item.latestEpisode
          ? `更新到第${item.latestEpisode}集`
          : item.totalEpisodes
              ? `全${item.totalEpisodes}集`
              : "敬请期待",
      region: item.region || "",
      weekday: item.weekday,
      weekdayLabel: item.weekdayLabel,
      timeOfDay: item.timeOfDay || "",
      broadcastStatus: item.broadcastStatus || "",
      broadcastStatusLabel: item.broadcastStatusLabel || "",
      broadcastStatusClass: item.broadcastStatusClass || "",
      latestEpisode: item.latestEpisode || null,
      totalEpisodes: item.totalEpisodes || null,
      episodeText: item.episodeText || "",
    }))

const fallbackSchedule = (items) =>
    items.map(item => ({
      id: item.id,
      title: item.title,
      cover: item.cover,
      day: inferScheduleDay(item),
      latestEpNo: null,
      latestPublishTime: null,
    }))

function parseTime(value) {
  if (!value) return 0
  const d = new Date(value)
  return Number.isFinite(d.getTime()) ? d.getTime() : 0
}

async function buildScheduleFromWeekly(items) {
  const tasks = items.map(async (item) => {
    const contentId = item.contentId || item.id
    let latestEpNo = null
    let latestPublishTime = null
    try {
      const episodes = await getAnimeEpisodes(contentId)
      if (Array.isArray(episodes) && episodes.length) {
        const sorted = episodes.slice().sort((a, b) => {
          const tb = parseTime(b.publishTime)
          const ta = parseTime(a.publishTime)
          if (tb !== ta) return tb - ta
          return (b.epNo || 0) - (a.epNo || 0)
        })
        const latest = sorted[0]
        latestEpNo = latest?.epNo ?? null
        latestPublishTime = latest?.publishTime || null
      }
    } catch (error) {
      console.warn("加载番剧分集失败", contentId, error)
    }
    return {
      id: contentId,
      title: item.title || "",
      cover: toAbsoluteUrl(item.coverUrl || ""),
      day: WEEKDAY_LABELS[item.weekday] ?? FALLBACK_DAY,
      timeOfDay: item.timeOfDay || "",
      latestEpNo,
      latestPublishTime,
    }
  })
  const list = await Promise.all(tasks)
  return list.sort((a, b) => parseTime(b.latestPublishTime) - parseTime(a.latestPublishTime))
}

async function buildScheduleFromAnimeList(items) {
  const tasks = items.map(async (item) => {
    let latestEpNo = null
    let latestPublishTime = null
    try {
      const episodes = await getAnimeEpisodes(item.id)
      if (Array.isArray(episodes) && episodes.length) {
        const sorted = episodes.slice().sort((a, b) => {
          const tb = parseTime(b.publishTime)
          const ta = parseTime(a.publishTime)
          if (tb !== ta) return tb - ta
          return (b.epNo || 0) - (a.epNo || 0)
        })
        const latest = sorted[0]
        latestEpNo = latest?.epNo ?? null
        latestPublishTime = latest?.publishTime || null
      }
    } catch (error) {
      console.warn("从番剧列表构建更新表失败", item.id, error)
    }
    return {
      id: item.id,
      title: item.title,
      cover: item.cover,
      day: inferScheduleDay(item),
      latestEpNo,
      latestPublishTime,
    }
  })
  const list = await Promise.all(tasks)
  return list.sort((a, b) => parseTime(b.latestPublishTime) - parseTime(a.latestPublishTime))
}
// ========== 加载数据 ==========
async function loadData() {
  isLoading.value = true
  loadError.value = ""
  try {
    const [animeRes, seasonConfig, weeklySchedule] = await Promise.all([
      getAnimeList({ page: 1, pageSize: 40 }),
      getSeasonAnimeConfig().catch((error) => {
        console.warn("加载新番配置失败", error)
        return null
      }),
      getWeeklySchedule({ type: "anime" }).catch((error) => {
        console.warn("加载番剧更新表失败", error)
        return []
      }),
    ])
    const items = animeRes.items
    const fallbackSeasonCards = buildSeasonCards(items)

    activeSeasonKey.value = seasonConfig?.activeSeasonId || ""

    if (seasonConfig?.activeTitle) {
      seasonTitle.value = seasonConfig.activeTitle
    }
    if (seasonConfig?.activeList?.length) {
      animeList.value = seasonConfig.activeList
    } else if (seasonConfig?.fallbackList?.length) {
      animeList.value = seasonConfig.fallbackList
      if (seasonConfig?.title) {
        seasonTitle.value = seasonConfig.title
      }
    } else {
      animeList.value = fallbackSeasonCards
    }

    if (!animeList.value.length) {
      animeList.value = fallbackSeasonCards
    }

    const scheduleItems = Array.isArray(weeklySchedule) ? weeklySchedule : []
    if (scheduleItems.length) {
      scheduleList.value = await buildScheduleFromWeekly(scheduleItems)
    } else {
      scheduleList.value = await buildScheduleFromAnimeList(items.slice(0, 14))
    }
    newRank.value = buildRankList(items.slice(0, 20))
    hotRank.value = buildRankList([...items].reverse().slice(0, 20))
  } catch (error) {
    console.error("加载番剧数据失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
    // 兜底为空（也可保留旧值不动）
    animeList.value = animeList.value || []
    scheduleList.value = scheduleList.value || []
    myFollowList.value = myFollowList.value || []
    newRank.value = newRank.value || []
    hotRank.value = hotRank.value || []
  } finally {
    isLoading.value = false
  }
}

async function loadMyFollowAnime() {
  try {
    const res = await fetchMyFollowAnime(followPage.value, followPageSize)
    if (res && res.code === 200 && res.data && Array.isArray(res.data.items)) {
      myFollowList.value = res.data.items
          .map(item => ({
            id: item.contentId || item.animeId,
            title: item.title,
            cover: toAbsoluteUrl(item.coverUrl || ""),
          }))
          .filter(it => it.id && it.title && it.cover)
      totalFollow.value = res.data.total ?? 0
    } else {
      myFollowList.value = []
      totalFollow.value = 0
    }
  } catch (error) {
    const status = error && error.response && error.response.status
    if (status === 401) {
      myFollowList.value = []
      totalFollow.value = 0
      return
    }
    console.warn("加载我的追番失败", error)
    myFollowList.value = []
    totalFollow.value = 0
  }
}

watch(currentDay, () => {
  schedulePage.value = 1
})

onMounted(() => {
  loadData()
  if (isLoggedIn.value) {
    loadMyFollowAnime()
  }
})

// ========== 对外暴露（若模板需要） ==========
defineExpose({
  seasonTitle,
  animeList,
  scheduleList,
  myFollowList,
  newRank,
  hotRank,
  filteredSchedule,
  isLoading,
  loadError,
  currentDay,
  weekFilters,
  isLoggedIn,
  goDetail,
  goScheduleMore,
  goNewAnimeView,
  goNewRank,
  goHotRank,
  goEpisode,
})
</script>


<style scoped>
* {
  margin: 0;
  padding: 0;
}


.anime-page {
  max-width: 100%;
  margin: 0 auto;
  padding: 0 20px;
  flex: 1 0 auto;
}

/* 主容器：左右布局 */
.main-container {
  align-items: flex-start;
  justify-content: center;
  max-width: 1600px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: minmax(0, 2.2fr) minmax(0, 1fr);
  gap: var(--two-column-gap);
  padding-block: var(--section-spacing);

}

/* 公共模块样式 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 左右容器 */

.left-container,
.right-container {
  display: flex;
  flex-direction: column;
  gap: var(--section-spacing);
}

.center-container {
  margin-top: 20px;
  margin: 0 auto;
}

.module-box {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
/* 模块 */
.content-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  font-size: clamp(1.4rem, 1.2rem + 0.3vw, 1.8rem);
  font-weight: 700;
  color: #1f2933;
}

.more-btn {
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.15);
  background: transparent;
  color: #1f2933;
  padding: 6px 16px;
  cursor: pointer;
  transition: background var(--transition-default), border-color var(--transition-default)
}

.more-btn:hover {
  background: rgba(15, 23, 42, 0.08);
  border-color: rgba(15, 23, 42, 0.3);
}

/* 筛选按钮 */
.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.filter-bar button {
  padding: 6px 12px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.18);
  background: transparent;
  cursor: pointer;
  transition: background var(--transition-default), border-color var(--transition-default), color var(--transition-default);
}

.filter-bar button:hover {
  background: rgba(15, 23, 42, 0.08);
  border-color: rgba(15, 23, 42, 0.32);
}

.filter-bar button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

/* 网格 */
.anime-list,
.card-grid {
  display: grid;
  gap: 15px;
}

.anime-list {
  grid-template-columns: repeat(4, 1fr);
}

.card-grid.grid-6 {
  grid-template-columns: repeat(6, 1fr);
}

@media (max-width: 1200px) {
  .anime-list {
    grid-template-columns: repeat(3, 1fr);
  }
  .card-grid.grid-6 {
    grid-template-columns: repeat(5, 1fr);
  }
}

@media (max-width: 1000px) {
  .anime-list {
    grid-template-columns: repeat(2, 1fr);
  }
  .card-grid.grid-6 {
    grid-template-columns: repeat(4, 1fr);
  }
}

/* 卡片样式 */
.anime-card,
.card {
  position: relative;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}

.anime-card:hover,
.card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.schedule-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.anime-cover,
.card-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  object-fit: cover;
}

.anime-info,
.card-info {
  padding: 10px;
  font-size: 12px;
}

.card-title,
.anime-title {
  font-weight: bold;
  display: block;
}

.anime-date {
  font-size: 13px;
  color: #666;
  margin: 5px 0;
}

.anime-desc {
  font-size: 14px;
  color: #333;
}

.anime-tag {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 6px;
  font-size: 12px;
  color: #fff;
  border-radius: 4px;
}

.tag-new {
  background: #e74c3c;
}

.tag-continue {
  background: #3498db;
}

/* 右侧侧边栏 */
.right-container h3 {
  font-size: 16px;
  margin-bottom: 10px;
}

.latest-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.latest-list li {
  display: flex;
  margin-bottom: 10px;
}

.latest-cover {
  width: 80px;
  height: 45px;
  object-fit: cover;
  margin-right: 8px;
  border-radius: 4px;
}

.latest-title {
  font-size: 13px;
  font-weight: bold;
}

.latest-time {
  font-size: 12px;
  color: #888;
}

/* 排行榜 */
.rank-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.rank-item {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
  transition: all 0.2s ease;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
}

.rank-item:hover {
  transform: scale(1.02);
}

.rank-num {
  font-weight: bold;
  font-size: 14px;
  width: 20px;
  text-align: center;
  color: #ff4d4f;
}

.rank-cover {
  width: 80px;
  height: 50px;
  object-fit: cover;
  margin: 0 8px;
  border-radius: 4px;
}

.rank-info {
  flex: 1;
}

.rank-title {
  font-size: 13px;
  font-weight: bold;
}

.rank-extra {
  font-size: 12px;
  color: #888;
}

/* 我的追番容器 */
.follow-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.follow-list {
  display: flex;
  gap: 15px;
  overflow-x: auto;
  scroll-behavior: smooth;
  padding: 10px 0;
  margin-left: 25px;
  margin-right: 25px;
  max-width: 1200px;
}

.follow-list::-webkit-scrollbar {
  height: 8px;
}

.follow-list::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 4px;
}

/* 单个卡片 */
.follow-card {
  flex: 0 0 auto;
  width: 160px;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
  background: #fff;
  transition: transform 0.2s ease;
}

.follow-card:hover {
  transform: translateY(-5px);
}

.follow-cover {
  width: 100%;
  height: 90px;
  object-fit: cover;
}

.card-info {
  padding: 8px;
}

.card-title {
  font-size: 14px;
  font-weight: bold;
}

/* 左右箭头 */
.arrow {
  position: absolute;
  top: 40%;
  transform: translateY(-50%);
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid #ddd;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  cursor: pointer;
  font-size: 18px;
  line-height: 26px;
  text-align: center;
  z-index: 10;
  transition: transform 0.2s ease;
}

.arrow:hover {
  transform: translateY(-50%) scale(1.05);
}


.arrow.left {
  left: -10px;
}

.arrow.right {
  right: -10px;
}


/* 中间模块容器 */
.center-container {
  margin-top: 20px;
  margin: 0 auto;
}

/* 筛选区整体 */
.filter-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 10px;
}

/* 第一层：搜索框 */
.search-row {
  display: flex;
}

.search-input {
  flex: 1;
  padding: 6px 10px;
  border: 1px solid #ccc;
  border-radius: 4px;
  max-width: 200px;
  min-width: 100px;
}

/* 第二层：筛选行 */
.filter-row {
  display: flex;
  justify-content: space-between; /* 左右分布 */
  align-items: center;
  gap: 15px;
}

/* 排序按钮 */
.sort-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sort-buttons span {
  font-size: 14px;
  margin-right: 6px;
}

.sort-buttons button {
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}

.sort-buttons button:hover {
  background: #f0f0f0;
}

.sort-buttons button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

/* 连载漫画更新表：卡片信息区更整齐（只作用于 schedule-card） */
.schedule-card .card-info {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 62px;
}

.schedule-card .card-title {
  font-size: 14px;
  font-weight: 700;
  color: #111827;
  line-height: 1.25;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.schedule-card .card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.schedule-card .meta-pill {
  font-size: 12px;
  line-height: 1;
  padding: 6px 10px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.12);
  background: rgba(15, 23, 42, 0.04);
  color: #334155;
}

.schedule-card .meta-week {
  background: rgba(16, 185, 129, 0.08);
  border-color: rgba(16, 185, 129, 0.18);
  color: #047857;
}

.schedule-card .meta-muted {
  color: #64748b;
}

/* 标签 / 类型选择器 */
.tag-selector,
.type-selector {
  flex: 1;
}

.selected-tags,
.selected-types {
  display: flex;
  align-items: center;
  gap: 8px;
}

.add-tag-btn,
.add-type-btn {
  padding: 4px 10px;
  border: 1px solid #333;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.add-tag-btn:hover,
.add-type-btn:hover {
  transform: scale(1.05);
  background: #f0f0f0;
}

.tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 8px;
  border: 1px solid #333;
  border-radius: 6px;
  background: #fff;
  font-size: 13px;
}

.remove-tag {
  margin-left: 4px;
  cursor: pointer;
}

/* 展开区域 */
.expand-panel {
  margin: 15px 0;
  padding: 15px;
  background: #f5f5f5;
  border-radius: 6px;
}

.expand-section {
  margin-bottom: 15px;
}

.expand-section h4 {
  font-size: 14px;
  margin-bottom: 8px;
}

.options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}

.options button {
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}

.options button:hover {
  transform: scale(1.05);
  background: #f0f0f0;
}

.options button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

.actions {
  display: flex;
  gap: 10px;
}

/* 确认/取消按钮 */
.confirm-btn,
.cancel-btn,
.reset-btn {
  padding: 4px 12px;
  border: 1px solid #999;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}

.confirm-btn:hover {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

.cancel-btn:hover,
.reset-btn:hover {
  background: #f0f0f0;
}


/* 所有番剧卡片区 */
.anime-list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}

@media (max-width: 1200px) {
  .anime-list {
    grid-template-columns: repeat(3, 1fr);
    }
}

@media (max-width: 820px) {
  .anime-list {
    grid-template-columns: repeat(2, 1fr);
  }
}

.pagination-wrap {
  margin-top: 12px;
  display: flex;
  justify-content: center;
}

@media (max-width: 720px) {
  .filter-bar {
    width: 100%;
  }
}
</style>
