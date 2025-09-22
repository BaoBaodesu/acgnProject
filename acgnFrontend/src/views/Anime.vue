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
  </div>
</template>


<script setup>
import { ref, computed } from "vue"
import { useRouter } from "vue-router"
import { animeListData, scheduleListData, newRankData, hotRankData, myFollowData } from "@/js/testData.js"

const router = useRouter()

// 数据
const animeList = ref(animeListData)
const scheduleList = ref(scheduleListData)
const myFollowList = ref(myFollowData)

// 右侧排行榜
const newRank = ref(newRankData)
const hotRank = ref(hotRankData)

// 筛选逻辑
const weekFilters = ["最新更新", "周一", "周二", "周三", "周四", "周五", "周六", "周日"]
const currentDay = ref("最新更新")

const filteredSchedule = computed(() => {
  if (currentDay.value === "最新更新") return scheduleList.value
  return scheduleList.value.filter(item => item.day === currentDay.value)
})

const followList = ref(null)

const scrollLeft = () => {
  if (followList.value) {
    followList.value.scrollBy({ left: -600, behavior: "smooth" })
  }
}

const scrollRight = () => {
  if (followList.value) {
    followList.value.scrollBy({ left: 600, behavior: "smooth" })
  }
}

// 方法
const goDetail = (id) => router.push(`/anime/${id}`)
const goMore = () => router.push("/schedule")
const goNewRank = () => router.push("/new-rank")
const goHotRank = () => router.push("/hot-rank")
const goMyFollow = () => router.push("/my-follow")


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
  max-width: 1600px;
  min-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 主容器：左右布局 */
.main-container {
  display: flex;
  gap: 20px;
  align-items: flex-start;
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
  display: flex;
  flex-direction: column;
}
.right-container {
  flex: 1;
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

</style>

