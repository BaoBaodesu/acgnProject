<template>
  <div class="anime-page page-wrapper">
    <div class="main-container page-container">
      <!-- 左侧容器 -->
      <div class="left-container">
        <div class="module-box section-card">
          <FollowCarousel :list="myFollowList" @enter="goDetail"/>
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
              <button type="button" class="more-btn" @click="goMore">▷ 更多</button>
            </div>
            <div class="card-grid grid-6">
              <div
                  v-for="item in filteredSchedule.slice(0, 6)"
                  :key="item.id"
                  class="card schedule-card"
                  @click="goDetail(item.id)"
              >
                <img :src="item.cover" class="card-cover"/>
                <div class="card-info">
                  <span class="card-type">{{ item.day }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
                <div
                    v-if="item.episodes && item.episodes.length"
                    class="episode-chips"
                >
                  <button
                      v-for="ep in item.episodes"
                      :key="ep.id ?? ep.epNo"
                      type="button"
                      class="episode-chip"
                      @click.stop="goEpisode(item.id, ep)"
                  >
                    第{{ ep.epNo }}集
                  </button>
                </div>
                <div v-else class="episode-empty">暂无剧集</div>
              </div>
            </div>
          </section>
        </div>

        <div class="module-box section-card">
          <!-- 十月新番模块 -->
          <section class="content-section anime-section">
            <div class="section-header">
              <h2 class="page-title">2025十月新番</h2>
              <button class="more-btn" @click="goMore">▷ 更多</button>
            </div>

            <div class="anime-list">
              <div
                  class="anime-card"
                  v-for="anime in animeList"
                  :key="anime.id"
                  @click="goDetail(anime.id)"
              >
                <div class="anime-tag" :class="anime.tagClass">{{ anime.tag }}</div>
                <img :src="anime.cover" alt="cover" class="anime-cover"/>
                <div class="anime-info">
                  <h3 class="anime-title">{{ anime.title }}</h3>
                  <p class="anime-date">{{ anime.date }}</p>
                  <p class="anime-desc">{{ anime.desc }}</p>
                </div>
              </div>
            </div>
          </section>

        </div>
      </div>
      <!-- 右侧容器 -->
      <div class="right-container">
        <RankList title="新番排行榜" :items="newRank" @more="goNewRank" @enter="goDetail"/>
        <RankList title="热门番剧榜" :items="hotRank" @more="goHotRank" @enter="goDetail"/>
      </div>
    </div>

    <!-- 中间容器 -->
    <div class="center-container page-container">
      <AnimeList/>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue"
import { useRouter } from "vue-router"
import FollowCarousel from "@/components/anime/FollowCarousel.vue"
import RankList from "@/components/anime/RankList.vue"
import AnimeList from "@/views/AnimeList.vue"
import {
  getAnimeList,
  getAnimeEpisodes,
  animeListData,
  scheduleListData,
  newRankData,
  hotRankData,
  myFollowData,
} from "@/js/animeApi.js"


const router = useRouter()

// ===== 数据源（先置空，运行时填充） =====
// const animeList = ref(animeListData)        // 十月新番区块的数据源
// const scheduleList = ref(scheduleListData)     // 周更新表（你可另行填充）
// const myFollowList = ref(myFollowData)     // 我的追番（你可另行填充）
// const newRank = ref(newRankData)          // 新番排行榜（你可另行填充）
// const hotRank = ref(hotRankData)          // 热门番剧榜（你可另行填充）
// const allAnimeList = ref([])     // 所有番剧（用于筛选区）

const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
const FALLBACK_DAY = "最新更新"

const animeList = ref(animeListData)
const scheduleList = ref(scheduleListData.map(item => ({
  id: item.id,
  title: item.title,
  cover: item.cover,
  day: inferScheduleDay(item),
  episodes: Array.isArray(item.episodes) ? item.episodes : [],
})))
const myFollowList = ref(myFollowData)
const newRank = ref(newRankData)
const hotRank = ref(hotRankData)

const isLoading = ref(false)
const loadError = ref("")

// ===== 周更新筛选 =====
const weekFilters = [FALLBACK_DAY, "周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const currentDay = ref(FALLBACK_DAY)

const filteredSchedule = computed(() =>
    currentDay.value === FALLBACK_DAY
        ? scheduleList.value
        : scheduleList.value.filter(item => item.day === currentDay.value)
)

// ===== 路由跳转 =====
const goDetail = (id) => router.push(`/anime/${id}`)
const goMore = () => router.push("/anime-list")
const goNewRank = () => router.push("/new-rank")
const goHotRank = () => router.push("/hot-rank")


const goEpisode = (animeId, episode) => {
  if (!animeId) return
  const episodeId = episode?.id
  const query = episodeId ? { episodeId } : {}
  router.push({ name: "Player", params: { id: animeId }, query })
}


function inferScheduleDay(item) {
  if (item?.day) return item.day
  const rawDate = item?.releaseDate || item?.date
  if (!rawDate) return FALLBACK_DAY
  const date = new Date(rawDate)
  if (!Number.isFinite(date.getTime())) return FALLBACK_DAY
  const dayIndex = date.getDay()
  return WEEK_MAP[dayIndex] ?? FALLBACK_DAY
}


const buildFollowList = (items) => items.slice(0, 8).map(item => ({
  id: item.id,
  title: item.title,
  cover: item.cover,
}))

const buildRankList = (items) => items.map((item, index) => ({
  id: item.id,
  title: item.title,
  extra: item.releaseDate ? `开播：${item.releaseDate}` : `排名 ${index + 1}`,
  cover: item.cover,
}))

const buildSeasonCards = (items) => items.slice(0, 8).map(item => ({
  id: item.id,
  tag: item.status || "新作",
  tagClass: item.statusCode === 2 ? "tag-continue" : "tag-new",
  title: item.title,
  date: item.releaseDate || "待定",
  cover: item.cover,
  desc: item.summary || "暂无简介",
}))

const fallbackSchedule = (items) => items.map(item => ({
  id: item.id,
  title: item.title,
  cover: item.cover,
  day: inferScheduleDay(item),
  episodes: Array.isArray(item.episodes) ? item.episodes : [],
}))

async function buildSchedule(items) {
  const tasks = items.map(async (item) => {
    let episodes = []
    try {
      const list = await getAnimeEpisodes(item.id)
      episodes = Array.isArray(list) ? list : []
    } catch (error) {
      console.warn(`获取番剧 ${item.id} 分集失败`, error)
      episodes = []
    }
    const sorted = episodes.slice().sort((a, b) => (b.epNo ?? 0) - (a.epNo ?? 0))
    return {
      id: item.id,
      title: item.title,
      cover: item.cover,
      day: inferScheduleDay(item),
      episodes: sorted.slice(0, 6).map(ep => ({
        id: ep.id,
        epNo: ep.epNo,
        title: ep.title,
      })),
    }
  })
  return Promise.all(tasks)
}


async function loadData() {
  isLoading.value = true
  loadError.value = ""
  try {
    const { items } = await getAnimeList({ page: 1, pageSize: 40 })
    animeList.value = buildSeasonCards(items)
    scheduleList.value = await buildSchedule(items.slice(0, 14))
    myFollowList.value = buildFollowList(items)
    newRank.value = buildRankList(items.slice(0, 10))
    hotRank.value = buildRankList([...items].reverse().slice(0, 10))
  } catch (error) {
    console.error("加载番剧数据失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
    animeList.value = buildSeasonCards(animeListData)
    scheduleList.value = fallbackSchedule(scheduleListData)
    myFollowList.value = buildFollowList(myFollowData)
    newRank.value = buildRankList(newRankData)
    hotRank.value = buildRankList(hotRankData)
  } finally {
    isLoading.value = false
  }
}

onMounted(loadData)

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

@media (max-width: 720px) {
  .filter-bar {
    width: 100%;
  }
}
</style>

