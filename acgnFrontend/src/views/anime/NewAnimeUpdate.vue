<template>
  <div class="new-anime-update-page page-wrapper">
    <div class="page-container">
      <header class="page-header">
        <h1 class="page-title">新番更新表</h1>
        <button type="button" class="back-btn" @click="goBack">返回番剧首页</button>
      </header>

      <div class="filter-bar">
        <button
            v-for="day in weekFilters"
            :key="day"
            type="button"
            :class="{ active: currentDay === day }"
            @click="currentDay = day"
        >
          {{ day }}
        </button>
      </div>

      <div v-if="isLoading" class="status-tip">正在加载更新表...</div>
      <div v-else-if="loadError" class="status-tip error">{{ loadError }}</div>

      <template v-else>
        <div v-if="filteredSchedule.length" class="card-grid grid-6">
          <div
              v-for="item in paginatedSchedule"
              :key="item.id"
              class="card schedule-card"
              @click="goDetail(item.id)"
          >
            <img :src="item.cover" class="card-cover" alt="" />
            <div class="card-info">
              <span class="card-type">{{ item.day }}</span>
              <span class="card-title">{{ item.title }}</span>
            </div>
            <div class="episode-info">
              <span v-if="item.latestEpNo" class="episode-text">更新到第{{ item.latestEpNo }}集</span>
              <span v-else class="episode-empty">暂无剧集</span>
            </div>
          </div>
        </div>
        <div v-if="!filteredSchedule.length" class="empty-tip">{{ currentDay === ALL_DAY ? "暂无更新" : "该日暂无更新" }}</div>
        <div v-else-if="filteredSchedule.length > pageSize" class="pagination-wrap">
          <el-pagination
              v-model:current-page="currentPage"
              :page-size="pageSize"
              :total="filteredSchedule.length"
              layout="prev, pager, next, jumper"
              small
          />
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from "vue"
import { useRouter } from "vue-router"
import { getAnimeList, getAnimeEpisodes, toAbsoluteUrl } from "@/api/animeApi.js"
import { getWeeklySchedule } from "@/api/scheduleApi.js"
import { toIdString } from "@/js/id"

const router = useRouter()
const WEEKDAY_LABELS = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]

const scheduleList = ref([])
const isLoading = ref(false)
const loadError = ref("")
const ALL_DAY = "全部"
const currentDay = ref(ALL_DAY)
const weekFilters = [ALL_DAY, ...WEEKDAY_LABELS]
const pageSize = 20
const currentPage = ref(1)

const filteredSchedule = computed(() =>
    currentDay.value === ALL_DAY
        ? scheduleList.value
        : scheduleList.value.filter((item) => item.day === currentDay.value)
)
const paginatedSchedule = computed(() => {
  const list = filteredSchedule.value
  const total = list.length
  const maxPage = Math.max(1, Math.ceil(total / pageSize))
  const page = Math.min(currentPage.value, maxPage)
  const start = (page - 1) * pageSize
  return list.slice(start, start + pageSize)
})

function inferScheduleDay(item) {
  if (item?.day) return item.day
  const rawDate = item?.releaseDate || item?.date
  if (!rawDate) return "周一"
  const date = new Date(rawDate)
  if (!Number.isFinite(date.getTime())) return "周一"
  const dayIndex = date.getDay()
  return WEEK_MAP[dayIndex] ?? "周一"
}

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
      day: WEEKDAY_LABELS[item.weekday] ?? "周一",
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

async function loadData() {
  isLoading.value = true
  loadError.value = ""
  try {
    const [weeklySchedule, animeRes] = await Promise.all([
      getWeeklySchedule({ type: "anime" }).catch((error) => {
        console.warn("加载番剧更新表失败", error)
        return []
      }),
      getAnimeList({ page: 1, pageSize: 40 }).catch(() => ({ items: [] })),
    ])
    const scheduleItems = Array.isArray(weeklySchedule) ? weeklySchedule : []
    const items = animeRes?.items ?? []
    if (scheduleItems.length) {
      scheduleList.value = await buildScheduleFromWeekly(scheduleItems)
    } else {
      scheduleList.value = await buildScheduleFromAnimeList(items.slice(0, 50))
    }
  } catch (error) {
    console.error("加载新番更新表失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
    scheduleList.value = []
  } finally {
    isLoading.value = false
  }
}

const goDetail = (id) => {
  const normalizedId = toIdString(id)
  if (normalizedId) router.push(`/anime/${normalizedId}`)
}
const goBack = () => router.push("/anime")

watch(currentDay, () => {
  currentPage.value = 1
})

onMounted(loadData)
</script>

<style scoped>
.new-anime-update-page {
  padding-block: var(--section-spacing);
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.page-title {
  font-size: clamp(1.6rem, 1.4rem + 0.8vw, 2.2rem);
  font-weight: 700;
  color: #1f2933;
  margin: 0;
}

.back-btn {
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.15);
  padding: 8px 18px;
  background: transparent;
  cursor: pointer;
  color: #1f2933;
}
.back-btn:hover {
  background: rgba(15, 23, 42, 0.08);
}

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
.filter-bar button {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.18);
  background: transparent;
  cursor: pointer;
  color: #334155;
}
.filter-bar button:hover {
  background: rgba(15, 23, 42, 0.08);
}
.filter-bar button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

.card-grid {
  display: grid;
  gap: 15px;
}
.card-grid.grid-6 {
  grid-template-columns: repeat(6, 1fr);
}
@media (max-width: 1200px) {
  .card-grid.grid-6 { grid-template-columns: repeat(5, 1fr); }
}
@media (max-width: 1000px) {
  .card-grid.grid-6 { grid-template-columns: repeat(4, 1fr); }
}
@media (max-width: 720px) {
  .card-grid.grid-6 { grid-template-columns: repeat(2, 1fr); }
}

.card {
  position: relative;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default, 0.2s), box-shadow var(--transition-default, 0.2s);
}
.card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}
.schedule-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.card-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  object-fit: cover;
}
.card-info {
  padding: 10px;
  font-size: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.card-type {
  font-size: 11px;
  color: #64748b;
}
.card-title {
  font-weight: 700;
  color: #111827;
  line-height: 1.25;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.episode-info {
  padding: 0 10px 10px;
  font-size: 12px;
  color: #64748b;
}
.episode-empty {
  color: #94a3b8;
}

.status-tip {
  padding: 20px;
  text-align: center;
  color: #4b5563;
}
.status-tip.error {
  color: #dc2626;
}
.empty-tip {
  padding: 40px;
  text-align: center;
  color: #6b7280;
}
.pagination-wrap {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}
</style>
