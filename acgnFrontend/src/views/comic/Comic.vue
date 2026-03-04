<!-- src/views/comic.vue -->
<template>
  <div class="comic-page page-wrapper">
    <div class="main-container page-container">
      <!-- 左侧容器 -->
      <div class="left-container">
        <div
            v-if="isLoggedIn"
            class="module-box section-card"
        >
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
                  <span class="card-title" :title="item.title">{{ item.title }}</span>

                  <div class="card-meta">
                    <span class="meta-pill meta-week">{{ formatDayLabel(item.day) }}</span>

                    <button
                        v-if="item.latestChapter"
                        type="button"
                        class="meta-pill"
                        @click.stop="goChapter(item.id, item.latestChapter)"
                    >
                      第{{ item.latestChapter.chapterNo }}话
                    </button>

                    <span v-else class="meta-pill meta-muted">暂无章节</span>
                  </div>
                </div>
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
import { getComicList, getComicChapters, toAbsoluteUrl } from "@/api/comicApi.js"
import { fetchMyFollowComic } from "@/api/comicInteraction"
import { useUserStore } from "@/js/user.js"
import { isTokenValid } from "@/js/auth.js"

const router = useRouter()
const userStore = useUserStore()
const isLoggedIn = computed(() => userStore.isLoggedIn || isTokenValid())
const goDetail = (idOrItem) => {
  const id = typeof idOrItem === 'object' ? idOrItem.id : idOrItem
  const title = typeof idOrItem === 'object' ? (idOrItem.title || '') : ''
  const normalizedId = String(id ?? '').trim()
  if (normalizedId) {
    router.push({ name: 'ComicDetail', params: { id: normalizedId }, query: { title } })
  }
}
const goMore = () => router.push("/comic/list")
const goNewRank = () => router.push("/comic/list")
const goHotRank = () => router.push("/comic/list")
const goChapter = (comicId, chapter) => {
  if (!comicId) return
  const chapterId = chapter?.id
  const query = chapterId ? { chapterId } : {}
  router.push({ name: "ReaderModule", params: { id: comicId }, query })
}

const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
const FILTER_ALL = "全部"   // 筛选用
const UNKNOWN_DAY = "待定"  // 显示用（推断不出周几）

const weekFilters = [FILTER_ALL, ...WEEK_MAP]
const currentDay = ref(FILTER_ALL)
const comicList = ref([])
const scheduleList = ref([])
const myFollowList = ref([])
const newRank = ref([])
const hotRank = ref([])

const isLoading = ref(false)
const loadError = ref("")
const filteredSchedule = computed(() =>
    currentDay.value === FILTER_ALL
        ? scheduleList.value
        : scheduleList.value.filter(item => item.day === currentDay.value)
)

function formatDayLabel(day) {
  return WEEK_MAP.includes(day) ? `${day}更新` : "更新待定"
}

function getSeasonTitleByMonth(d = new Date()) {
  return "新作漫画"
}
const seasonTitle = ref(getSeasonTitleByMonth())

function inferScheduleDay(item) {
  if (item?.day) {
    const s = String(item.day).trim()
    if (!s || s === "最新更新") return UNKNOWN_DAY
    return s
  }
  const rawDate = item?.publishTime || item?.releaseDate
  if (!rawDate) return UNKNOWN_DAY
  const date = new Date(rawDate)
  if (!Number.isFinite(date.getTime())) return UNKNOWN_DAY
  return WEEK_MAP[date.getDay()] ?? UNKNOWN_DAY
}

const buildRankList = (items) =>
    items.map((i, idx) => ({
      id: i.id,
      title: i.title,
      extra: i.publishTime ? `更新：${i.publishTime}` : `排名 ${idx + 1}`,
      cover: i.cover,
    }))

const COMIC_STATUS_TEXT = {
  1: "连载中",
  2: "已完结",
}

function getComicStatusText(i) {
  // 如果后端已经给了中文字符串，优先用
  if (typeof i?.status === "string" && i.status.trim()) return i.status.trim()

  // 否则把数字/字符串数字统一转成 number
  const code = Number(i?.statusCode ?? i?.status)
  return COMIC_STATUS_TEXT[code] || "连载中"
}

function getComicStatusClass(i) {
  const code = Number(i?.statusCode ?? i?.status)
  // 已完结用灰色，其余按连载中处理
  return code === 2 ? "tag-finished" : "tag-continue"
}

function parseTime(value) {
  if (!value) return 0
  const d = new Date(value)
  return Number.isFinite(d.getTime()) ? d.getTime() : 0
}

const buildSeasonCards = (items) => {
  const cards = items.map(i => {
    const publishTime = i.publishTime || ""
    let desc = ""
    const latestChapterNo = Number(i.latestChapterIndex ?? i.latestChapterNo ?? 0)
    if (latestChapterNo > 0) {
      desc = `更新到第${latestChapterNo}话`
    } else {
      desc = "敬请期待"
    }
    return {
      id: i.id,
      tag: getComicStatusText(i),
      tagClass: getComicStatusClass(i),
      title: i.title,
      date: publishTime || "待定",
      cover: i.cover,
      desc,
      publishTime,
    }
  })
  return cards
      .sort((a, b) => parseTime(b.publishTime) - parseTime(a.publishTime))
      .slice(0, 8)
}

// 首屏快速渲染用的简化更新表：只依赖列表本身，不额外发章节请求
function buildQuickSchedule(items) {
  return items.slice(0, 14).map(item => ({
    id: item.id,
    title: item.title,
    cover: item.cover,
    day: inferScheduleDay(item),
    latestChapter: null,
    chapters: [],
  }))
}

// 细化更新表：异步补充每部漫画的章节信息，用于展示 “第X话” 等详情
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
    const latest = sorted[0] ?? null
    return {
      id: item.id,
      title: item.title,
      cover: item.cover,
      day: inferScheduleDay(item),
      latestChapter: latest,
      chapters: sorted.slice(0, 6).map(ch => ({
        id: ch.id,
        chapterNo: ch.chapterNo,
        title: ch.title,
      })),
    }
  })
  const list = await Promise.all(tasks)
  return list.sort((a, b) => {
    const tb = parseTime(b.latestChapter?.publishTime)
    const ta = parseTime(a.latestChapter?.publishTime)
    if (tb !== ta) return tb - ta
    return (b.latestChapter?.chapterNo ?? 0) - (a.latestChapter?.chapterNo ?? 0)
  })
}

async function loadData() {
  isLoading.value = true
  try {
    const { items } = await getComicList({ page: 1, pageSize: 40 })
    comicList.value = buildSeasonCards(items)

    // 1）先用列表数据快速生成一版更新表，让封面和标题尽快渲染出来
    scheduleList.value = buildQuickSchedule(items)
    newRank.value = buildRankList(items.slice(0, 10))
    hotRank.value = buildRankList([...items].reverse().slice(0, 10))

    // 2）在后台异步补全章节信息，更新 latestChapter / chapters
    buildSchedule(items.slice(0, 14))
        .then(full => {
          scheduleList.value = full
        })
        .catch(error => {
          console.warn("构建漫画更新表章节信息失败", error)
        })
  } catch (error) {
    console.error("加载漫画数据失败", error)
    loadError.value = error?.message || "加载失败，请稍后重试"
  } finally {
    isLoading.value = false
  }
}

async function loadMyFollowComic() {
  try {
    const res = await fetchMyFollowComic(1, 20)
    if (res && res.code === 200 && res.data && Array.isArray(res.data.items)) {
      myFollowList.value = res.data.items
          .map(item => ({
            id: item.contentId || item.comicId,
            title: item.title || "",
            cover: toAbsoluteUrl(item.coverUrl || ""),
          }))
          .filter(it => it.id && it.title && it.cover)
    } else {
      myFollowList.value = []
    }
  } catch (error) {
    const status = error && error.response && error.response.status
    if (status === 401) {
      myFollowList.value = []
      return
    }
    console.warn("加载我的追漫失败", error)
    myFollowList.value = []
  }
}

onMounted(() => {
  loadData()
  loadMyFollowComic()
})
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
.tag-finished {
  background: #64748b; /* 灰色：已完结 */
}
</style>
