<template>
  <div class="anime-page">
    <div class="main-container">
      <!-- 左侧容器 -->
      <div class="left-container">
        <div class="module-box">
          <!-- 我的追番模块 -->
          <section class="content-section">
            <div class="section-header">
              <h2 class="page-title">我的追番</h2>
            </div>

            <div class="follow-wrapper">
              <!-- 左箭头 -->
              <button class="arrow left" @click="scrollLeft">‹</button>

              <!-- 横向滚动区 -->
              <div class="follow-list" ref="followList">
                <div
                    class="follow-card"
                    v-for="item in myFollowList"
                    :key="item.id"
                    @click="goDetail(item.id)"
                >
                  <img :src="item.cover" class="follow-cover" />
                  <div class="card-info">
                    <span class="card-title">{{ item.title }}</span>
                  </div>
                </div>
              </div>

              <!-- 右箭头 -->
              <button class="arrow right" @click="scrollRight">›</button>
            </div>
          </section>
        </div>
        <div class="module-box">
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
              <button class="more-btn" @click="goMore">▷ 更多</button>
            </div>
            <div class="card-grid grid-6">
              <div
                  v-for="item in filteredSchedule.slice(0, 6)"
                  :key="item.id"
                  class="card"
              >
                <img :src="item.cover" class="card-cover" />
                <div class="card-info">
                  <span class="card-type">{{ item.day }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
              </div>
            </div>
          </section>
        </div>
        <div class="module-box">
          <!-- 十月新番模块 -->
          <section class="content-section">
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
                <img :src="anime.cover" alt="cover" class="anime-cover" />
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
        <!-- 新番排行榜 -->
        <div class="module-box">
          <div class="section-header">
            <h3>新番排行榜</h3>
            <button class="more-btn" @click="goNewRank">▷ 更多</button>
          </div>
          <ul class="rank-list">
            <li v-for="item in newRank.slice(0, 5)"
                :key="item.id"
                class="rank-item"
                @click="goDetail(item.id)">
              <span class="rank-num">{{ item.id }}</span>
              <img :src="item.cover" class="rank-cover" />
              <div class="rank-info">
                <p class="rank-title">{{ item.title }}</p>
                <p class="rank-extra">{{ item.extra }}</p>
              </div>
            </li>
          </ul>
        </div>

        <!-- 热门番剧榜 -->
        <div class="module-box">
          <div class="section-header">
            <h3>热门番剧榜</h3>
            <button class="more-btn" @click="goHotRank">▷ 更多</button>
          </div>
          <ul class="rank-list">
            <li v-for="item in hotRank.slice(0, 5)"
                :key="item.id"
                class="rank-item"
                @click="goDetail(item.id)">
              <span class="rank-num">{{ item.id }}</span>
              <img :src="item.cover" class="rank-cover" />
              <div class="rank-info">
                <p class="rank-title">{{ item.title }}</p>
                <p class="rank-extra">{{ item.extra }}</p>
              </div>
            </li>
          </ul>
        </div>
      </div>

    </div>

    <!-- 中间容器 -->
    <div class="center-container">
      <div class="module-box">
        <!-- 所有番剧模块 -->
        <section class="content-section">
          <div class="section-header">
            <h3 class="page-title">所有番剧</h3>
          </div>

          <!-- 筛选区 -->
          <div class="filter-section">
            <!-- 第一层：搜索框 -->
            <div class="search-row">
              <input
                  type="text"
                  v-model="keyword"
                  class="search-input"
                  placeholder="请输入关键词搜索..."
              />
            </div>

            <!-- 第二层：筛选与排序 -->
            <div class="filter-row">
              <!-- 标签选择 -->
              <div class="tag-selector">
                <div class="selected-tags">
                  <button class="add-tag-btn" @click="toggleTagMenu">标签 ▾</button>
                  <span class="tag" v-for="tag in selectedTags" :key="tag">
                    {{ tag }}
                    <span class="remove-tag" @click="removeTag(tag)">×</span>
                  </span>
                </div>
              </div>

              <!-- 类型选择 -->
              <div class="type-selector">
                <div class="selected-types">
                  <button class="add-type-btn" @click="toggleTypeMenu">类型 ▾</button>
                  <span class="tag" v-for="type in selectedTypes" :key="type">
                    {{ type }}
                    <span class="remove-tag" @click="removeType(type)">×</span>
                  </span>
                </div>
              </div>

              <!-- 排序 -->
              <div class="sort-buttons">
                <span>排序：</span>
                <!-- 其他字段 -->
                <button
                    v-for="field in sortFields"
                    :key="field.value"
                    :class="{ active: sortBy === field.value }"
                    @click="sortBy = field.value"
                >
                  {{ field.label }}
                </button>
                <button :class="{ active: sortOrder === 'asc' }" @click="sortOrder = 'asc'">升序</button>
                <button :class="{ active: sortOrder === 'desc' }" @click="sortOrder = 'desc'">降序</button>
                <!-- 重置 -->
                <button class="reset-btn" @click="resetFilters">重置</button>
              </div>
            </div>

            <!-- 展开区域 -->
            <div v-if="showTagMenu || showTypeMenu" class="expand-panel">
              <!-- 标签选择 -->
              <div v-if="showTagMenu" class="expand-section">
                <h4>选择标签</h4>
                <div class="options">
                  <button v-for="tag in tags" :key="tag"
                          :class="{ active: tempSelectedTags.includes(tag) }"
                          @click="toggleTempTag(tag)">
                    {{ tag }}
                  </button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" @click="confirmTags">确认</button>
                  <button class="cancel-btn" @click="cancelTags">取消</button>
                </div>
              </div>

              <!-- 类型选择 -->
              <div v-if="showTypeMenu" class="expand-section">
                <h4>选择类型</h4>
                <div class="options">
                  <button v-for="type in types" :key="type"
                          :class="{ active: tempSelectedTypes.includes(type) }"
                          @click="toggleTempType(type)">
                    {{ type }}
                  </button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" @click="confirmTypes">确认</button>
                  <button class="cancel-btn" @click="cancelTypes">取消</button>
                </div>
              </div>
            </div>
          </div>

          <!-- 卡片区 -->
          <div class="anime-list">
            <div
                class="anime-card"
                v-for="anime in filteredAllAnime"
                :key="anime.id"
                @click="goDetail(anime.id)"
            >
              <img :src="anime.cover" alt="cover" class="anime-cover" />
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
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from "vue"
import { useRouter } from "vue-router"
import {
  animeListData,
  scheduleListData,
  newRankData,
  hotRankData,
  myFollowData,
  allAnimeData
} from "@/js/testData.js"

const router = useRouter()

// ===== 数据源 =====
const animeList = ref(animeListData)
const scheduleList = ref(scheduleListData)
const myFollowList = ref(myFollowData)
const newRank = ref(newRankData)
const hotRank = ref(hotRankData)
const allAnimeList = ref(allAnimeData)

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
const scrollLeft = () => followList.value?.scrollBy({ left: -600, behavior: "smooth" })
const scrollRight = () => followList.value?.scrollBy({ left: 600, behavior: "smooth" })

// ===== 搜索 + 排序 =====
const keyword = ref("")
const sortFields = [
  { label: "默认排序", value: "default" },
  { label: "热度", value: "hot" },
  { label: "播放量", value: "views" },
  { label: "首播时间", value: "date" }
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

onMounted(() => {
  document.addEventListener("click", handleClickOutside)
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
    result = result.filter(item => selectedTags.value.includes(item.tag))
  }

  // 类型
  if (selectedTypes.value.length > 0) {
    result = result.filter(item => selectedTypes.value.includes(item.type))
  }

  // 排序
  result.sort((a, b) => {
    let valA, valB
    if (sortBy.value === "hot") {
      valA = a.hot; valB = b.hot
    } else if (sortBy.value === "views") {
      valA = a.views; valB = b.views
    } else {
      valA = new Date(a.date); valB = new Date(b.date)
    }
    return sortOrder.value === "asc" ? valA - valB : valB - valA
  })

  return result
})

// ===== 路由跳转 =====
const goDetail = (id) => router.push(`/anime/${id}`)
const goMore = () => router.push("/schedule")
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
*{
  margin: 0;
  padding: 0;
}

h2{
  margin: 5px 0;
  color: #333;
}


.anime-page {
  max-width: 100%;
  margin: 0 auto;
  padding: 0 20px;
}

/* 主容器：左右布局 */
.main-container {
  display: flex;
  gap: 20px;
  align-items: flex-start;
  justify-content: center;
  max-width: 1600px;
  margin: 0 auto;
}

@media (max-width: 1000px) {
  .main-container {
    flex-direction: column;
  }
  .right-container {
    width: 100%;
  }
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

.left-container {
  flex: 3;
  min-width: 0;
}
.right-container {
  flex: 1;
  flex-shrink: 0;
  min-width: 280px;
}


/* 中等屏幕：1200px 布局 */
@media (max-width: 1400px) {
  .main-container {
    max-width: 1200px; /* 中屏收缩为 1200px */
  }
}

/* 小屏：上下排列 */
@media (max-width: 1000px) {
  .main-container {
    flex-direction: column;
    align-items: center;
    max-width: 100%; /* 撑满 */
  }
  .left-container,
  .right-container {
    width: 100%;
    max-width: 900px;
  }
}

/* 模块 */
.content-section {
  margin-bottom: 20px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.page-title {
  font-size: 22px;
  font-weight: bold;
}
.more-btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.more-btn:hover {
  background: #f0f0f0;
  border-color: #999;
  transform: scale(1.05);
}

/* 筛选按钮 */
.filter-bar {
  display: flex;
  gap: 8px;
}
.filter-bar button {
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  transition: transform 0.3s ease;
}
.filter-bar button:hover{
  transform: scale(1.05);
  background: #f0f0f0;
}
.filter-bar button.active {
  background: #ffcc00;
  border-color: #ffcc00;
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
@media (max-width: 1300px) {
  .anime-list {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 1000px) {
  .anime-list {
    grid-template-columns: repeat(2, 1fr);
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
  transition: all 0.2s ease;
}
.anime-card:hover,
.card:hover {
  transform: translateY(-5px);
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
.rank-item:hover{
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
  background: rgba(255,255,255,0.9);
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
  max-width: 1600px;
  min-width: 1200px;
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
  transition: transform 0.3s ease;
}
.sort-buttons button:hover {
  transform: scale(1.05);
  background: #f0f0f0;
}
.sort-buttons button.active {
  background: #ffcc00;
  border-color: #ffcc00;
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
  transition: transform 0.3s ease;
}
.options button:hover{
  transform: scale(1.05);
  background: #f0f0f0;
}
.options button.active {
  background: #ffcc00;
  border-color: #ffcc00;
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
  background: #ffcc00;
  border-color: #ffcc00;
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
@media (max-width: 1000px) {
  .anime-list {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 820px) {
  .anime-list {
    grid-template-columns: repeat(2, 1fr);
  }
}


</style>

