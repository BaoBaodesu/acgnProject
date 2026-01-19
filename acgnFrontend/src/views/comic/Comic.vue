<!-- src/views/comic.vue -->
<template>
  <div class="comic-page page-wrapper">
    <div class="main-container page-container">
      <!-- 左侧容器 -->
      <div class="left-container">
        <div class="module-box section-card">
          <FollowComic :list="myFollowList" @enter="goDetail" />
        </div>

        <!-- 连载漫画更新模块 -->
        <div class="module-box section-card">
          <section class="content-section">
            <h2 class="page-title">连载漫画更新表</h2>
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

            <div class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-4">
              <div
                  v-for="item in filteredSchedule.slice(0, 6)"
                  :key="item.id"
                  class="card schedule-card"
                  @click="goDetail(item.id)"
              >
                <img
                    :src="item.cover"
                    :alt="item.title"
                    class="w-full aspect-[3/4] object-cover bg-slate-100"
                    loading="lazy"
                    decoding="async"
                />
                <div class="card-info">
                  <span class="card-type">{{ item.day }}</span>
                  <span class="card-title">{{ item.title }}</span>
                </div>
                <div
                    v-if="item.chapters && item.chapters.length"
                    class="episode-chips"
                >
                  <button
                      v-for="ch in item.chapters"
                      :key="ch.id ?? ch.chapterNo"
                      type="button"
                      class="episode-chip"
                      @click.stop="goChapter(item.id, ch)"
                  >
                    第{{ ch.chapterNo }}话
                  </button>
                </div>
                <div v-else class="episode-empty">暂无章节</div>
              </div>
            </div>
          </section>
        </div>

        <!-- 新作漫画区 -->
        <div class="module-box section-card">
          <NewComicStrip
              :title="seasonTitle"
              :list="comicList"
              @more="goMore"
              @enter="goDetail"
          />
        </div>
      </div>

      <!-- 右侧容器 -->
      <div class="right-container">
        <ComicRankList title="新作漫画榜" :items="newRank" @more="goNewRank" @enter="goDetail" />
        <ComicRankList title="热门漫画榜" :items="hotRank" @more="goHotRank" @enter="goDetail" />
      </div>
    </div>

    <!-- 中间容器 -->
    <div class="center-container page-container">
      <ComicList />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue"
import { useRouter } from "vue-router"
import FollowComic from "@/components/comic/FollowComic.vue"
import ComicRankList from "@/components/comic/ComicRankList.vue"
import NewComicStrip from "@/components/comic/NewComicStrip.vue"
import ComicList from "@/views/comic/ComicList.vue"
import { getComicList, getComicChapters } from "@/api/comicApi.js"

const router = useRouter()
const goDetail = (id) => router.push(`/comic/${id}`)
const goMore = () => router.push("/comic-list")
const goNewRank = () => router.push("/comic-new-rank")
const goHotRank = () => router.push("/comic-hot-rank")
const goChapter = (comicId, chapter) => {
  if (!comicId) return
  const chapterId = chapter?.id
  const query = chapterId ? { chapterId } : {}
  router.push({ name: "ReaderModule", params: { id: comicId }, query })
}

const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
const FALLBACK_DAY = "最新更新"

const comicList = ref([])
const scheduleList = ref([])
const myFollowList = ref([])
const newRank = ref([])
const hotRank = ref([])

const isLoading = ref(false)
const loadError = ref("")

const weekFilters = [FALLBACK_DAY, ...WEEK_MAP]
const currentDay = ref(FALLBACK_DAY)
const filteredSchedule = computed(() =>
    currentDay.value === FALLBACK_DAY
        ? scheduleList.value
        : scheduleList.value.filter(item => item.day === currentDay.value)
)

function getSeasonTitleByMonth(d = new Date()) {
  const y = d.getFullYear()
  const m = d.getMonth() + 1
  return `${y}年${m.toString().padStart(2, "0")}月新作漫画`
}
const seasonTitle = ref(getSeasonTitleByMonth())

function inferScheduleDay(item) {
  if (item?.day) return item.day
  const rawDate = item?.publishTime || item?.releaseDate
  if (!rawDate) return FALLBACK_DAY
  const date = new Date(rawDate)
  if (!Number.isFinite(date.getTime())) return FALLBACK_DAY
  return WEEK_MAP[date.getDay()] ?? FALLBACK_DAY
}

const buildFollowList = (items) =>
    items.slice(0, 8).map(i => ({ id: i.id, title: i.title, cover: i.cover }))

const buildRankList = (items) =>
    items.map((i, idx) => ({
      id: i.id,
      title: i.title,
      extra: i.publishTime ? `更新：${i.publishTime}` : `排名 ${idx + 1}`,
      cover: i.cover,
    }))

const buildSeasonCards = (items) =>
    items.slice(0, 8).map(i => ({
      id: i.id,
      tag: i.status || "连载中",
      tagClass: i.statusCode === 2 ? "tag-continue" : "tag-new",
      title: i.title,
      date: i.publishTime || "待定",
      cover: i.cover,
      desc: i.summary || "暂无简介",
    }))

async function buildSchedule(items) {
  const tasks = items.map(async (item) => {
    let chapters = []
    try {
      const { items: list } = await getComicChapters(item.id)
      chapters = Array.isArray(list) ? list : []
    } catch (error) {
      console.warn(`获取漫画 ${item.id} 章节失败`, error)
    }
    const sorted = chapters.slice().sort((a, b) => (b.chapterNo ?? 0) - (a.chapterNo ?? 0))
    return {
      id: item.id,
      title: item.title,
      cover: item.cover,
      day: inferScheduleDay(item),
      chapters: sorted.slice(0, 6).map(ch => ({
        id: ch.id,
        chapterNo: ch.chapterNo,
        title: ch.title,
      })),
    }
  })
  return Promise.all(tasks)
}

async function loadData() {
  isLoading.value = true
  try {
    const { items } = await getComicList({ page: 1, pageSize: 40 })
    comicList.value = buildSeasonCards(items)
    scheduleList.value = await buildSchedule(items.slice(0, 14))
    myFollowList.value = buildFollowList(items)
    newRank.value = buildRankList(items.slice(0, 10))
    hotRank.value = buildRankList([...items].reverse().slice(0, 10))
  } catch (error) {
    console.error("加载漫画数据失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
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

.comic-page {
  max-width: 100%;
  margin: 0 auto;
  padding: 0 20px;
  flex: 1 0 auto;
}

/* 主容器布局 */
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

/* 模块样式 */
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
  margin: 20px auto 0;
}

/* 内容模块 */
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
  transition: background var(--transition-default), border-color var(--transition-default);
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
  transition: all var(--transition-default);
}

.filter-bar button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}

/* 卡片布局 */
.card-grid {
  display: grid;
  gap: 15px;
}

.card-grid.grid-6 {
  grid-template-columns: repeat(6, 1fr);
}

@media (max-width: 1200px) {
  .card-grid.grid-6 {
    grid-template-columns: repeat(5, 1fr);
  }
}

@media (max-width: 1000px) {
  .card-grid.grid-6 {
    grid-template-columns: repeat(4, 1fr);
  }
}

/* 卡片样式 */
.card {
  position: relative;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}

.card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.card-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  object-fit: cover;
}

.card-info {
  padding: 10px;
  font-size: 12px;
}

.card-title {
  font-weight: bold;
  display: block;
}

/* 标签样式 */
.tag-new {
  background: #e74c3c;
}

.tag-continue {
  background: #3498db;
}
</style>
