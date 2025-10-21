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
                  class="card"
              >
                <img :src="item.cover" class="card-cover"/>
                <div class="card-info">
                  <span class="card-type">{{ item.day }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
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
import {ref, computed, onMounted, onBeforeUnmount} from "vue"
import {useRouter} from "vue-router"
import FollowCarousel from "@/components/anime/FollowCarousel.vue";
import RankList from "@/components/anime/RankList.vue";
import AnimeCard from '@/components/anime/AnimeCard.vue'
import AnimeList from "@/views/AnimeList.vue";
import {animeListData, scheduleListData, newRankData, hotRankData, myFollowData} from "@/js/animeApi.js";

// import {
//   animeListData,
//   scheduleListData,
//   newRankData,
//   hotRankData,
//   myFollowData,
//   allAnimeData
// } from "@/js/testData.js"


const router = useRouter()

// ===== 数据源（先置空，运行时填充） =====
const animeList = ref(animeListData)        // 十月新番区块的数据源
const scheduleList = ref(scheduleListData)     // 周更新表（你可另行填充）
const myFollowList = ref(myFollowData)     // 我的追番（你可另行填充）
const newRank = ref(newRankData)          // 新番排行榜（你可另行填充）
const hotRank = ref(hotRankData)          // 热门番剧榜（你可另行填充）
const allAnimeList = ref([])     // 所有番剧（用于筛选区）

// ===== 周更新筛选 =====
const weekFilters = ["最新更新", "周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const currentDay = ref("最新更新")

const filteredSchedule = computed(() =>
    currentDay.value === "最新更新"
        ? scheduleList.value
        : scheduleList.value.filter(item => item.day === currentDay.value)
)

// ===== 我的追番横向滚动 =====
const followList = ref(null)
const scrollLeft = () => followList.value?.scrollBy({left: -600, behavior: "smooth"})
const scrollRight = () => followList.value?.scrollBy({left: 600, behavior: "smooth"})

// ===== 搜索 + 排序 =====
const keyword = ref("")
const sortFields = [
  {label: "默认排序", value: "default"},
  {label: "热度", value: "hot"},
  {label: "播放量", value: "views"},
  {label: "首播时间", value: "date"}
]
const sortBy = ref("default")
const sortOrder = ref("desc")

// ===== 筛选：标签 / 类型 =====
const tags = ["冒险", "校园", "奇幻", "恋爱", "战斗", "治愈"]
const types = ["TV", "OVA", "剧场版", "短篇"]

const selectedTags = ref([])
const tempSelectedTags = ref([])
const selectedTypes = ref([])
const tempSelectedTypes = ref([])

const showTagMenu = ref(false)
const showTypeMenu = ref(false)

// 切换标签选择
const toggleTagMenu = () => {
  showTagMenu.value = !showTagMenu.value
  if (showTagMenu.value) {
    showTypeMenu.value = false
    tempSelectedTags.value = [...selectedTags.value]
  }
}

// 切换类型选择
const toggleTypeMenu = () => {
  showTypeMenu.value = !showTypeMenu.value
  if (showTypeMenu.value) {
    showTagMenu.value = false
    tempSelectedTypes.value = [...selectedTypes.value]
  }
}

// 标签选择操作
const toggleTempTag = (tag) => {
  tempSelectedTags.value = tempSelectedTags.value.includes(tag)
      ? tempSelectedTags.value.filter(t => t !== tag)
      : [...tempSelectedTags.value, tag]
}
const confirmTags = () => {
  selectedTags.value = [...tempSelectedTags.value]
  showTagMenu.value = false
}
const cancelTags = () => {
  tempSelectedTags.value = []
  showTagMenu.value = false
}
const removeTag = (tag) => {
  selectedTags.value = selectedTags.value.filter(t => t !== tag)
}

// 类型选择操作
const toggleTempType = (type) => {
  tempSelectedTypes.value = tempSelectedTypes.value.includes(type)
      ? tempSelectedTypes.value.filter(t => t !== type)
      : [...tempSelectedTypes.value, type]
}
const confirmTypes = () => {
  selectedTypes.value = [...tempSelectedTypes.value]
  showTypeMenu.value = false
}
const cancelTypes = () => {
  tempSelectedTypes.value = []
  showTypeMenu.value = false
}
const removeType = (type) => {
  selectedTypes.value = selectedTypes.value.filter(t => t !== type)
}

// ===== 点击空白关闭展开菜单 =====
const handleClickOutside = (e) => {
  const tagBtn = document.querySelector(".add-tag-btn")
  const typeBtn = document.querySelector(".add-type-btn")
  const expandPanel = document.querySelector(".expand-panel")

  if (
      !expandPanel?.contains(e.target) &&
      !tagBtn?.contains(e.target) &&
      !typeBtn?.contains(e.target)
  ) {
    showTagMenu.value = false
    showTypeMenu.value = false
  }
}

async function loadAllAnime() {
  const {items} = await getAnimeList({page: 1, pageSize: 48, order: 'trending'})

  const mapped = items.map(it => ({
    ...it,
    date: `${it.seasonYear}-${it.seasonQuarter}`,
    tag: Array.isArray(it.tags) && it.tags.length ? it.tags[0] : '',
    type: ['TV', 'OVA', '剧场版', '短篇'][it.id % 4]
  }))

  allAnimeList.value = mapped
  // 十月新番（示例按 2025-Q4 过滤，否则回退前 8 条）
  const q4 = mapped.filter(it => it.seasonYear === 2025 && it.seasonQuarter === 'Q4')
  animeList.value = q4.length ? q4 : mapped.slice(0, 8)
}


onMounted(() => {
  document.addEventListener("click", handleClickOutside)
  loadAllAnime()
})
onBeforeUnmount(() => {
  document.removeEventListener("click", handleClickOutside)
})

// ===== 所有番剧过滤逻辑 =====
const filteredAllAnime = computed(() => {
  let result = [...allAnimeList.value]

  // 搜索
  if (keyword.value) {
    result = result.filter(item =>
        item.title.includes(keyword.value) || item.desc.includes(keyword.value)
    )
  }

  // 标签
  if (selectedTags.value.length > 0) {
    result = result.filter(item =>
        (item.tags && item.tags.some(t => selectedTags.value.includes(t))) ||
        (item.tag && selectedTags.value.includes(item.tag))
    )
  }

  // 类型
  if (selectedTypes.value.length > 0) {
    result = result.filter(item => selectedTypes.value.includes(item.type))
  }

  // 排序
  result.sort((a, b) => {
    let valA, valB
    if (sortBy.value === "hot") {
      valA = a.hot;
      valB = b.hot
    } else if (sortBy.value === "views") {
      valA = a.views;
      valB = b.views
    } else {
      valA = new Date(a.date);
      valB = new Date(b.date)
    }
    return sortOrder.value === "asc" ? valA - valB : valB - valA
  })

  return result
})

// ===== 路由跳转 =====
const goDetail = (id) => router.push(`/anime/${id}`)
const goMore = () => router.push("/anime-list")
const goNewRank = () => router.push("/new-rank")
const goHotRank = () => router.push("/hot-rank")

// ===== 重置 =====
const resetFilters = () => {
  keyword.value = ""
  sortBy.value = "default"
  sortOrder.value = "desc"
  selectedTags.value = []
  selectedTypes.value = []
  showTagMenu.value = false
  showTypeMenu.value = false
}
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
  align-items: start;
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
  box-shadow: 0 22px 48px rgba(15, 23, 42, 0.18);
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

