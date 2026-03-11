<template>
  <div class="new-anime-page page-wrapper">
    <div class="page-container">
      <header class="page-header">
        <div>
          <h1 class="page-title">{{ activeTitle }}</h1>
          <p v-if="activeDescription" class="page-desc">{{ activeDescription }}</p>
        </div>
        <button type="button" class="back-btn" @click="goBackToAnime">返回番剧首页</button>
      </header>

      <div v-if="seasonTabs.length > 1" class="season-tabs">
        <button
            v-for="season in seasonTabs"
            :key="season.id"
            type="button"
            :class="{ active: season.id === activeSeasonId }"
            @click="activeSeasonId = season.id"
        >
          {{ season.title }}
        </button>
      </div>

      <div class="filter-bar" v-if="!isLoading">
        <label>搜索</label>
        <input
            v-model="searchKeyword"
            class="search-input"
            type="text"
            placeholder="输入番剧标题"
        />
        <label>地区</label>
        <select v-model="activeRegion">
          <option v-for="region in regionOptions" :key="region" :value="region">{{ region === "all" ? "全部" : region }}</option>
        </select>
        <label>类型</label>
        <select v-model="activeType">
          <option v-for="type in typeOptions" :key="type" :value="type">{{ type === "all" ? "全部" : type }}</option>
        </select>
        <label>放送日</label>
        <div class="weekday-filter">
          <button
              v-for="day in weekdayOptions"
              :key="day.value"
              type="button"
              :class="{ active: activeWeekday === day.value }"
              @click="activeWeekday = day.value"
          >
            {{ day.label }}
          </button>
        </div>
      </div>

      <div v-if="isLoading" class="status-tip">正在加载新番数据...</div>
      <div v-else-if="loadError" class="status-tip error">{{ loadError }}</div>

      <template v-else-if="activeList.length">
        <ul class="schedule-list">
          <li
              v-for="item in paginatedActiveList"
              :key="item.id"
              class="schedule-row"
              @click="goDetail(item.id)"
          >
            <div class="row-time">
              <span class="weekday">{{ item.weekdayLabel || "放送待定" }}</span>
              <span v-if="item.timeOfDay" class="time">{{ item.timeOfDay }}</span>
            </div>
            <div class="row-cover-wrap">
              <img :src="item.cover" alt="" class="row-cover" />
              <span
                  v-if="item.broadcastStatusLabel"
                  class="status-tag"
                  :class="item.broadcastStatusClass || 'status-default'"
              >
                {{ item.broadcastStatusLabel }}
              </span>
            </div>
            <div class="row-info">
              <h3 class="row-title">{{ item.title }}</h3>
              <p class="row-meta">
                <span v-if="item.region">{{ item.region }}</span>
                <span v-if="item.region && item.episodeText" class="dot">·</span>
                <span v-if="item.episodeText">{{ item.episodeText }}</span>
                <span v-if="!item.region && !item.episodeText && item.date">{{ item.date }}</span>
              </p>
              <p v-if="item.desc" class="row-desc">{{ item.desc }}</p>
            </div>
          </li>
        </ul>
        <div v-if="activeListTotal > PAGE_SIZE" class="pagination-wrap">
          <el-pagination
            v-model:current-page="currentPage"
            :page-size="PAGE_SIZE"
            :total="activeListTotal"
            layout="prev, pager, next, jumper"
          />
        </div>
      </template>
      <div v-else class="empty-tip">暂无配置的新番，敬请期待～</div>

      <section v-if="historySeasons.length" class="history-section">
        <h2 class="history-title">历史季度</h2>
        <div v-for="season in historySeasons" :key="season.id" class="history-block">
          <h3 class="history-block-title">{{ season.title }}</h3>
          <ul class="schedule-list">
            <li
                v-for="item in getHistoryDisplayList(season)"
                :key="item.id"
                class="schedule-row"
                @click="goDetail(item.id)"
            >
              <div class="row-time">
                <span class="weekday">{{ item.weekdayLabel || "放送待定" }}</span>
                <span v-if="item.timeOfDay" class="time">{{ item.timeOfDay }}</span>
              </div>
              <div class="row-cover-wrap">
                <img :src="item.cover" alt="" class="row-cover" />
                <span
                    v-if="item.broadcastStatusLabel"
                    class="status-tag"
                    :class="item.broadcastStatusClass || 'status-default'"
                >
                  {{ item.broadcastStatusLabel }}
                </span>
              </div>
              <div class="row-info">
                <h3 class="row-title">{{ item.title }}</h3>
                <p class="row-meta">
                  <span v-if="item.region">{{ item.region }}</span>
                  <span v-if="item.region && item.episodeText" class="dot">·</span>
                  <span v-if="item.episodeText">{{ item.episodeText }}</span>
                  <span v-if="!item.region && !item.episodeText && item.date">{{ item.date }}</span>
                </p>
                <p v-if="item.desc" class="row-desc">{{ item.desc }}</p>
              </div>
            </li>
          </ul>
          <div
              v-if="getHistoryTotal(season) > HISTORY_PREVIEW_COUNT"
              class="history-footer"
          >
            <button
                type="button"
                class="more-btn history-more-btn"
                @click="toggleHistorySeason(season.id)"
            >
              {{ isHistoryExpanded(season.id) ? "收起" : "显示更多" }}
            </button>
            <div
                v-if="isHistoryExpanded(season.id) && getHistoryTotal(season) > HISTORY_PAGE_SIZE"
                class="pagination-wrap"
            >
              <el-pagination
                :current-page="(historyState[season.id] && historyState[season.id].page) || 1"
                :page-size="HISTORY_PAGE_SIZE"
                :total="getHistoryTotal(season)"
                layout="prev, pager, next, jumper"
                @current-change="page => handleHistoryPageChange(season.id, page)"
              />
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from "vue"
import { useRoute, useRouter } from "vue-router"
import { getSeasonAnimeConfig, getAnimeList } from "@/api/animeApi.js"
import { toIdString } from "@/js/id"

const router = useRouter()
const route = useRoute()
const seasons = ref([])
const fallbackTitle = ref("本季新番")
const activeSeasonId = ref("")
const isLoading = ref(false)
const loadError = ref("")
const searchKeyword = ref("")

const filteredSeasons = computed(() =>
    seasons.value.filter((season) => Array.isArray(season.list) && season.list.length)
)
const activeSeason = computed(() =>
    filteredSeasons.value.find((season) => season.id === activeSeasonId.value)
        || filteredSeasons.value[0]
        || null
)
const activeTitle = computed(() => activeSeason.value?.title || fallbackTitle.value)
const activeDescription = computed(() => activeSeason.value?.description || "")
const activeRegion = ref("all")
const activeType = ref("all")
const activeWeekday = ref("all")
const weekdayOptions = [
  { value: "all", label: "全部" },
  { value: 0, label: "周一" },
  { value: 1, label: "周二" },
  { value: 2, label: "周三" },
  { value: 3, label: "周四" },
  { value: 4, label: "周五" },
  { value: 5, label: "周六" },
  { value: 6, label: "周日" },
]

const regionOptions = computed(() => {
  const set = new Set(["all"])
  filteredSeasons.value.forEach((season) => {
    season.list.forEach((item) => {
      if (item?.raw?.region) set.add(item.raw.region)
    })
  })
  return Array.from(set)
})

const typeOptions = computed(() => {
  const set = new Set(["all"])
  filteredSeasons.value.forEach((season) => {
    season.list.forEach((item) => {
      if (item?.raw?.type) set.add(item.raw.type)
    })
  })
  return Array.from(set)
})

const HISTORY_PREVIEW_COUNT = 5
const HISTORY_PAGE_SIZE = 10

const historyState = ref({})

function matchFilters(item) {
  const region = item.region || item?.raw?.region || ""
  const type = item.type || item?.raw?.type || ""
  const weekday = item.weekday ?? item?.raw?.weekday
  const title = (item.title || item?.raw?.title || "").toString()
  const kw = searchKeyword.value.trim()

  const regionMatch = activeRegion.value === "all" || region === activeRegion.value
  const typeMatch = activeType.value === "all" || type === activeType.value
  const weekdayMatch =
      activeWeekday.value === "all"
      || weekday === activeWeekday.value

  const keywordMatch = !kw || title.toLowerCase().includes(kw.toLowerCase())
  return regionMatch && typeMatch && weekdayMatch && keywordMatch
}

function filterSeasonItems(list) {
  return (list || []).filter(matchFilters)
}

const activeList = computed(() => {
  const list = activeSeason.value?.list ?? []
  return filterSeasonItems(list)
})

const PAGE_SIZE = 10
const currentPage = ref(1)
const activeListTotal = computed(() => activeList.value.length)
const paginatedActiveList = computed(() => {
  const list = activeList.value
  const totalCount = list.length
  const maxPage = Math.max(1, Math.ceil(totalCount / PAGE_SIZE))
  const page = Math.min(currentPage.value, maxPage)
  const start = (page - 1) * PAGE_SIZE
  return list.slice(start, start + PAGE_SIZE)
})

const historySeasons = computed(() =>
    filteredSeasons.value
        .filter((season) => season.id !== (activeSeason.value?.id))
        .map((season) => ({
          ...season,
          filteredList: filterSeasonItems(season.list || []),
        }))
)
const seasonTabs = computed(() => filteredSeasons.value.map((season) => ({
  id: season.id,
  title: season.title,
})))

const goDetail = (id) => {
  const normalizedId = toIdString(id)
  if (normalizedId) router.push(`/anime/${normalizedId}`)
}
const goBackToAnime = () => router.push("/anime")

watch(() => route.query.season, (seasonId) => {
  if (!seasonId) return
  const target = String(seasonId)
  if (filteredSeasons.value.some((season) => season.id === target)) {
    activeSeasonId.value = target
  }
})

watch([activeSeasonId, activeRegion, activeType, activeWeekday], () => {
  currentPage.value = 1
})

function isHistoryExpanded(id) {
  const state = historyState.value[id]
  return !!(state && state.expanded)
}

function toggleHistorySeason(id) {
  const prev = historyState.value[id] || { expanded: false, page: 1 }
  historyState.value = {
    ...historyState.value,
    [id]: { expanded: !prev.expanded, page: 1 },
  }
}

function handleHistoryPageChange(id, page) {
  const prev = historyState.value[id] || { expanded: true, page: 1 }
  historyState.value = {
    ...historyState.value,
    [id]: { ...prev, page },
  }
}

function getHistoryTotal(season) {
  return (season.filteredList || []).length
}

function getHistoryDisplayList(season) {
  const list = season.filteredList || []
  if (!list.length) return []
  const state = historyState.value[season.id]
  if (!state || !state.expanded) {
    return list.slice(0, HISTORY_PREVIEW_COUNT)
  }
  const page = state.page || 1
  const start = (page - 1) * HISTORY_PAGE_SIZE
  return list.slice(start, start + HISTORY_PAGE_SIZE)
}

async function loadSeasonConfig() {
  isLoading.value = true
  loadError.value = ""
  try {
    const config = await getSeasonAnimeConfig()
    const validSeasons = (config?.seasons || [])
        .filter((season) => Array.isArray(season.list) && season.list.length)
        .map((season) => ({
          id: season.id,
          title: season.title,
          description: season.description,
          list: season.list,
        }))

    if (!validSeasons.length && config?.activeList?.length) {
      validSeasons.push({
        id: config.activeSeasonId ?? "active-season",
        title: config.activeTitle || config.title || fallbackTitle.value,
        description: "",
        list: config.activeList,
      })
    }

    if (!validSeasons.length && config?.fallbackList?.length) {
      validSeasons.push({
        id: "fallback-season",
        title: config.title || fallbackTitle.value,
        description: "",
        list: config.fallbackList,
      })
    }

    if (!validSeasons.length) {
      try {
        const animeRes = await getAnimeList({ page: 1, pageSize: 40 })
        const items = animeRes?.items ?? []
        const list = items.map((item) => {
          const code = item.statusCode ?? item.status
          let broadcastStatusClass = "status-default"
          if (code === 1) broadcastStatusClass = "status-airing"
          else if (code === 2) broadcastStatusClass = "status-completed"
          else if (code === 0 || code === "upcoming") broadcastStatusClass = "status-upcoming"
          return {
            id: item.id,
            title: item.title,
            cover: item.cover,
            tag: item.status || "新作",
            tagClass: item.statusCode === 2 ? "tag-continue" : "tag-new",
            region: item.region || "",
            date: item.releaseDate || item.date || "",
            desc: item.totalEpisodes ? `全${item.totalEpisodes}集` : "敬请期待",
            episodeText: item.totalEpisodes ? `全 ${item.totalEpisodes} 话` : "",
            broadcastStatusLabel: item.status || "",
            broadcastStatusClass,
            weekdayLabel: "",
            timeOfDay: "",
            raw: item,
          }
        })
        if (list.length) {
          validSeasons.push({
            id: "fallback-list",
            title: config?.title || config?.activeTitle || fallbackTitle.value,
            description: "",
            list,
          })
        }
      } catch (e) {
        console.warn("兜底加载番剧列表失败", e)
      }
    }

    seasons.value = validSeasons
    fallbackTitle.value = config?.activeTitle || config?.title || fallbackTitle.value

    const querySeasonId = route.query.season ? String(route.query.season) : ""
    const presetId = config?.activeSeasonId
    if (querySeasonId && validSeasons.some((season) => season.id === querySeasonId)) {
      activeSeasonId.value = querySeasonId
    } else if (presetId && validSeasons.some((season) => season.id === presetId)) {
      activeSeasonId.value = presetId
    } else {
      activeSeasonId.value = validSeasons[0]?.id || ""
    }
  } catch (error) {
    console.error("加载新番配置失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
  } finally {
    isLoading.value = false
  }
}

onMounted(loadSeasonConfig)
</script>

<style scoped>
.new-anime-page {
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
  color: #111;
}

.page-desc {
  margin-top: 6px;
  color: #555;
}

.back-btn {
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.15);
  padding: 8px 18px;
  background: transparent;
  cursor: pointer;
}

.season-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 20px;
}

.season-tabs button {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.18);
  background: transparent;
  cursor: pointer;
}

.season-tabs button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

.filter-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
}

.filter-bar label {
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  margin-right: 4px;
}

.filter-bar select {
  border: 1px solid rgba(15, 23, 42, 0.18);
  border-radius: 999px;
  height: 34px;
  padding: 0 14px;
  background: #fff;
  font-size: 13px;
  color: #334155;
  cursor: pointer;
  min-width: 80px;
}

.filter-bar select:hover {
  border-color: rgba(15, 23, 42, 0.3);
}

.filter-bar .search-input {
  border: 1px solid rgba(15, 23, 42, 0.18);
  border-radius: 999px;
  height: 34px;
  padding: 0 12px;
  font-size: 13px;
  min-width: 160px;
}

.weekday-filter {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.weekday-filter button {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.18);
  background: #fff;
  font-size: 13px;
  color: #334155;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s, color 0.15s;
}

.weekday-filter button:hover {
  background: rgba(15, 23, 42, 0.06);
  border-color: rgba(15, 23, 42, 0.28);
}

.weekday-filter button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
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

.history-section {
  margin-top: 40px;
}

.history-section h2 {
  font-size: 1.25rem;
  margin-bottom: 16px;
}

/* 横向列表布局（参考 niconico） */
.schedule-list {
  list-style: none;
  padding: 0;
  margin: 0;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  overflow: hidden;
}
.schedule-row {
  display: flex;
  align-items: stretch;
  gap: 0;
  min-height: 100px;
  border-bottom: 1px solid #e5e7eb;
  cursor: pointer;
  transition: background 0.15s ease;
}
.schedule-row:last-child {
  border-bottom: none;
}
.schedule-row:hover {
  background: #f8fafc;
}
.row-time {
  flex: 0 0 100px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 12px 14px;
  font-size: 13px;
  color: #64748b;
  border-right: 1px solid #e5e7eb;
}
.row-time .weekday {
  font-weight: 600;
  color: #334155;
}
.row-time .time {
  margin-top: 2px;
  font-size: 12px;
}
.row-cover-wrap {
  position: relative;
  flex: 0 0 160px;
  background: #f1f5f9;
}
.row-cover {
  width: 100%;
  height: 100%;
  min-height: 100px;
  object-fit: cover;
  display: block;
}
.status-tag {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  border-radius: 4px;
}
.status-upcoming {
  background: #2563eb;
}
.status-airing {
  background: #059669;
}
.status-completed {
  background: #6b7280;
}
.status-default {
  background: rgba(15, 23, 42, 0.85);
}
.row-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 12px 16px;
  border-left: 1px solid #e5e7eb;
}
.row-title {
  font-size: 15px;
  font-weight: 700;
  color: #111827;
  margin: 0 0 6px 0;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.row-meta {
  font-size: 12px;
  color: #64748b;
  margin: 0 0 4px 0;
}
.row-meta .dot {
  margin: 0 4px;
}
.row-desc {
  font-size: 13px;
  color: #475569;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.history-title {
  font-size: 1.25rem;
  font-weight: 700;
  color: #1f2933;
  margin: 24px 0 16px 0;
}
.history-block {
  margin-bottom: 28px;
}
.history-block-title {
  font-size: 1.05rem;
  font-weight: 600;
  color: #475569;
  margin: 0 0 12px 0;
}

.history-footer {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-end;
}

.history-more-btn {
  padding-inline: 16px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

@media (max-width: 640px) {
  .schedule-row {
    flex-wrap: wrap;
    min-height: auto;
  }
  .row-time {
    flex: 0 0 auto;
    width: 100%;
    flex-direction: row;
    gap: 8px;
    border-right: none;
    border-bottom: 1px solid #e5e7eb;
  }
  .row-cover-wrap {
    flex: 0 0 100px;
    min-height: 70px;
  }
  .row-cover {
    min-height: 70px;
  }
  .row-info {
    flex: 1;
    border-left: none;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .back-btn {
    width: 100%;
  }
}
</style>
