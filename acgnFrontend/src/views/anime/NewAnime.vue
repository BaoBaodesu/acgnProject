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
        <NewSeasonAnime
            :title="activeTitle"
            :list="paginatedActiveList"
            :show-more-button="false"
            @enter="goDetail"
        />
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
        <h2>历史季度</h2>
        <div class="history-list">
          <NewSeasonAnime
              v-for="season in historySeasons"
              :key="season.id"
              :title="season.title"
              :list="season.list"
              :show-more-button="false"
              @enter="goDetail"
          />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from "vue"
import { useRoute, useRouter } from "vue-router"
import NewSeasonAnime from "@/components/anime/NewSeasonAnime.vue"
import { getSeasonAnimeConfig } from "@/api/animeApi.js"

const router = useRouter()
const route = useRoute()
const seasons = ref([])
const fallbackTitle = ref("本季新番")
const activeSeasonId = ref("")
const isLoading = ref(false)
const loadError = ref("")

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

const activeList = computed(() => {
  const list = activeSeason.value?.list ?? []
  return list.filter((item) => {
    const regionMatch = activeRegion.value === "all" || item.region === activeRegion.value || item?.raw?.region === activeRegion.value
    const typeMatch = activeType.value === "all" || item.type === activeType.value || item?.raw?.type === activeType.value
    const weekdayMatch =
        activeWeekday.value === "all"
        || item.weekday === activeWeekday.value
        || item?.raw?.weekday === activeWeekday.value
    return regionMatch && typeMatch && weekdayMatch
  })
})

const PAGE_SIZE = 20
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
    filteredSeasons.value.filter((season) => season.id !== (activeSeason.value?.id))
)
const seasonTabs = computed(() => filteredSeasons.value.map((season) => ({
  id: season.id,
  title: season.title,
})))

const goDetail = (id) => router.push(`/anime/${id}`)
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
  gap: 8px;
  margin-bottom: 16px;
}

.filter-bar label {
  font-size: 13px;
  color: #6b7280;
}

.filter-bar select {
  border: 1px solid rgba(15, 23, 42, 0.18);
  border-radius: 8px;
  height: 32px;
  padding: 0 10px;
  background: #fff;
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

.history-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

@media (max-width: 640px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .back-btn {
    width: 100%;
  }
}
</style>
