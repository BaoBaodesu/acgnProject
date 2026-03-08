<template>
  <div class="admin-dashboard">
    <section class="welcome-card">
      <div>
        <h2>欢迎回来，{{ adminName }}</h2>
        <p class="welcome-line">当前时间：{{ nowDisplay }}</p>
        <p class="welcome-line">上次登录：{{ lastLoginDisplay }}</p>
      </div>
      <div class="welcome-tag">数据总览</div>
    </section>

    <section class="stats-grid">
      <article v-for="card in statCards" :key="card.key" class="stat-card">
        <div class="stat-value">{{ card.value }}</div>
        <div class="stat-label">{{ card.label }}</div>
      </article>
    </section>

    <section class="panel">
      <h3 class="panel-title">快捷入口</h3>
      <div class="quick-grid">
        <el-button
          v-for="action in quickActions"
          :key="action.path"
          type="primary"
          plain
          @click="router.push(action.path)"
        >
          {{ action.label }}
        </el-button>
      </div>
    </section>

    <section class="panel">
      <h3 class="panel-title">内容概览图表</h3>
      <div class="chart-list">
        <div v-for="item in chartData" :key="item.key" class="chart-row">
          <span class="chart-label">{{ item.label }}</span>
          <div class="chart-track">
            <div class="chart-fill" :style="{ width: `${item.percent}%`, backgroundColor: item.color }" />
          </div>
          <span class="chart-value">{{ item.value }}</span>
        </div>
      </div>
    </section>

    <section class="panel">
      <h3 class="panel-title">近期动态</h3>
      <ul class="recent-list">
        <li v-for="item in recentUpdates" :key="item.id" class="recent-item">
          <span class="recent-title">[{{ item.module }}] {{ item.title }}</span>
          <span class="recent-time">{{ item.time }}</span>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue"
import { useRouter } from "vue-router"
import request from "@/api/request"
import { adminRequest } from "@/api/adminRequest"
import { getAnimeList, getVideoList } from "@/api/animeApi"
import { getComicList } from "@/api/comicApi"
import { getNovelPageAdmin } from "@/api/novelApi"
import { fetchAdminAlbums } from "@/api/adminMusicApi"

const router = useRouter()

const adminName = ref("管理员")
const now = ref(new Date())
const lastLoginDisplay = ref("暂无记录")

const counters = ref({
  userTotal: 0,
  animeTotal: 0,
  comicTotal: 0,
  novelTotal: 0,
  gameTotal: 0,
  albumTotal: 0,
  videoTotal: 0,
})

const recentUpdates = ref([
  { id: "placeholder-1", module: "系统", title: "近期动态接口暂未接入，当前展示占位数据", time: "-" },
])

const nowDisplay = computed(() =>
  now.value.toLocaleString("zh-CN", {
    hour12: false,
  }),
)

const statCards = computed(() => [
  { key: "user", label: "用户总数", value: counters.value.userTotal },
  { key: "anime", label: "番剧总数", value: counters.value.animeTotal },
  { key: "comic", label: "漫画总数", value: counters.value.comicTotal },
  { key: "novel", label: "小说总数", value: counters.value.novelTotal },
  { key: "game", label: "游戏总数", value: counters.value.gameTotal },
  { key: "album", label: "音乐专辑总数", value: counters.value.albumTotal },
  { key: "video", label: "视频总数", value: counters.value.videoTotal },
])

const quickActions = [
  { label: "上传视频", path: "/admin/videos" },
  { label: "新增番剧", path: "/admin/anime" },
  { label: "新增漫画", path: "/admin/comics" },
  { label: "新增游戏", path: "/admin/games" },
  { label: "新增游戏新闻", path: "/admin/games/news" },
  { label: "轮播图管理", path: "/admin/home/carousel" },
  { label: "用户管理", path: "/admin/users" },
  { label: "专辑管理", path: "/admin/music/albums" },
]

const chartData = computed(() => {
  const raw = [
    { key: "anime", label: "番剧", value: counters.value.animeTotal, color: "#2563eb" },
    { key: "comic", label: "漫画", value: counters.value.comicTotal, color: "#db2777" },
    { key: "novel", label: "小说", value: counters.value.novelTotal, color: "#ea580c" },
    { key: "game", label: "游戏", value: counters.value.gameTotal, color: "#16a34a" },
    { key: "album", label: "专辑", value: counters.value.albumTotal, color: "#7c3aed" },
    { key: "video", label: "视频", value: counters.value.videoTotal, color: "#0891b2" },
  ]
  const max = Math.max(...raw.map((item) => Number(item.value) || 0), 1)
  return raw.map((item) => ({
    ...item,
    percent: Math.max(6, Math.round(((Number(item.value) || 0) / max) * 100)),
  }))
})

const toNumber = (value) => {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

const parseTime = (value) => {
  if (!value) return null
  const ts = Date.parse(value)
  return Number.isNaN(ts) ? null : ts
}

const formatTime = (value) => {
  if (!value) return "-"
  const ts = parseTime(value)
  if (ts == null) return "-"
  return new Date(ts).toLocaleString("zh-CN", { hour12: false })
}

const pickTitle = (item) =>
  item?.title ||
  item?.name ||
  item?.raw?.title ||
  item?.raw?.name ||
  "未命名内容"

const pickTime = (item) =>
  item?.updateTime ||
  item?.latestUpdateTime ||
  item?.uploadTime ||
  item?.createTime ||
  item?.publishTime ||
  item?.raw?.updateTime ||
  item?.raw?.latestUpdateTime ||
  item?.raw?.uploadTime ||
  item?.raw?.createTime ||
  item?.raw?.publishTime ||
  ""

const toRecentItems = (module, items = []) =>
  (Array.isArray(items) ? items : [])
    .slice(0, 5)
    .map((item, index) => {
      const timeValue = pickTime(item)
      return {
        id: `${module}-${item?.id ?? item?.contentId ?? index}`,
        module,
        title: pickTitle(item),
        time: formatTime(timeValue),
        ts: parseTime(timeValue) ?? -1,
      }
    })

const loadAdminProfile = async () => {
  const uid = localStorage.getItem("uid")
  if (!uid) return
  try {
    const res = await request.get("/user/info", { params: { uid } })
    if (res?.code === 200 && res?.data) {
      adminName.value = res.data.nickname || res.data.username || adminName.value
      lastLoginDisplay.value = formatTime(res.data.lastLoginTime)
    }
  } catch (error) {
    console.warn("loadAdminProfile failed", error)
  }
}

const loadDashboardData = async () => {
  const results = await Promise.allSettled([
    adminRequest.get("/user/list", { params: { page: 1, size: 5 } }),
    getAnimeList({ page: 1, pageSize: 5 }),
    getComicList({ page: 1, pageSize: 5 }),
    getNovelPageAdmin({ page: 1, pageSize: 5 }),
    adminRequest.get("/game/list", { params: { page: 1, size: 5 } }),
    fetchAdminAlbums({ pageNo: 1, pageSize: 5 }),
    getVideoList({ page: 1, pageSize: 5 }),
  ])

  const [userRes, animeRes, comicRes, novelRes, gameRes, albumRes, videoRes] = results
  const nextCounters = { ...counters.value }
  const dynamicRecent = []

  if (userRes.status === "fulfilled") {
    nextCounters.userTotal = toNumber(userRes.value?.data?.total ?? userRes.value?.total)
  }

  if (animeRes.status === "fulfilled") {
    nextCounters.animeTotal = toNumber(animeRes.value?.total)
    dynamicRecent.push(...toRecentItems("番剧", animeRes.value?.items))
  }

  if (comicRes.status === "fulfilled") {
    nextCounters.comicTotal = toNumber(comicRes.value?.total)
    dynamicRecent.push(...toRecentItems("漫画", comicRes.value?.items))
  }

  if (novelRes.status === "fulfilled") {
    nextCounters.novelTotal = toNumber(novelRes.value?.total)
    dynamicRecent.push(...toRecentItems("小说", novelRes.value?.items))
  }

  if (gameRes.status === "fulfilled") {
    const total = gameRes.value?.data?.total ?? gameRes.value?.total
    const records = gameRes.value?.data?.records ?? gameRes.value?.records ?? []
    nextCounters.gameTotal = toNumber(total)
    dynamicRecent.push(...toRecentItems("游戏", records))
  }

  if (albumRes.status === "fulfilled") {
    nextCounters.albumTotal = toNumber(albumRes.value?.total)
    dynamicRecent.push(...toRecentItems("专辑", albumRes.value?.items))
  }

  if (videoRes.status === "fulfilled") {
    nextCounters.videoTotal = toNumber(videoRes.value?.total)
    dynamicRecent.push(...toRecentItems("视频", videoRes.value?.items))
  }

  counters.value = nextCounters

  if (dynamicRecent.length > 0) {
    recentUpdates.value = dynamicRecent
      .sort((a, b) => b.ts - a.ts)
      .slice(0, 8)
      .map(({ ts, ...rest }) => rest)
  }
}

let timer = null
onMounted(async () => {
  timer = window.setInterval(() => {
    now.value = new Date()
  }, 1000)
  await loadAdminProfile()
  await loadDashboardData()
})

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer)
    timer = null
  }
})
</script>

<style scoped>
.admin-dashboard {
  display: grid;
  gap: 16px;
}

.welcome-card {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 20px;
  border-radius: 12px;
  background: linear-gradient(135deg, #e0f2fe 0%, #f8fafc 100%);
  border: 1px solid #dbeafe;
}

.welcome-card h2 {
  margin: 0 0 8px;
  font-size: 24px;
  color: #1e293b;
}

.welcome-line {
  margin: 2px 0;
  color: #334155;
}

.welcome-tag {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #dbeafe;
  color: #1d4ed8;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(120px, 1fr));
  gap: 12px;
}

.stat-card {
  padding: 14px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: #fff;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
}

.stat-label {
  margin-top: 6px;
  font-size: 13px;
  color: #475569;
}

.panel {
  padding: 16px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  background: #fff;
}

.panel-title {
  margin: 0 0 14px;
  font-size: 16px;
  color: #0f172a;
}

.quick-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.chart-list {
  display: grid;
  gap: 10px;
}

.chart-row {
  display: grid;
  grid-template-columns: 52px 1fr 52px;
  align-items: center;
  gap: 10px;
}

.chart-label {
  color: #334155;
  font-size: 13px;
}

.chart-track {
  height: 14px;
  border-radius: 999px;
  background: #f1f5f9;
  overflow: hidden;
}

.chart-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.3s ease;
}

.chart-value {
  text-align: right;
  color: #0f172a;
  font-weight: 600;
  font-size: 13px;
}

.recent-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 10px;
}

.recent-item {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px dashed #e2e8f0;
  padding-bottom: 10px;
}

.recent-title {
  color: #1e293b;
}

.recent-time {
  color: #64748b;
  white-space: nowrap;
}

@media (max-width: 1600px) {
  .stats-grid {
    grid-template-columns: repeat(4, minmax(120px, 1fr));
  }
}

@media (max-width: 980px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }

  .welcome-card {
    flex-direction: column;
    gap: 10px;
  }
}
</style>
