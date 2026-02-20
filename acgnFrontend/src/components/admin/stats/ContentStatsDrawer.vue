<template>
  <el-drawer
    :model-value="visible"
    size="52%"
    destroy-on-close
    direction="rtl"
    :title="`数据统计 - ${contentTitle || stats.title || '-'}`"
    @close="emit('update:visible', false)"
  >
    <div class="stats-drawer" v-loading="loading">
      <div class="head-card" v-if="stats">
        <el-image :src="statsCoverUrl" fit="cover" class="head-cover">
          <template #error><div class="cover-ph">无封面</div></template>
        </el-image>
        <div class="head-main">
          <div class="head-title">{{ stats.title || contentTitle || '-' }}</div>
          <div class="head-meta">
            <el-tag size="small" :type="statusType(stats.status)">{{ statusLabel(stats.status) }}</el-tag>
            <el-tag size="small" effect="plain">{{ typeMeta.label }}</el-tag>
            <span>创建时间：{{ stats.createTime || '-' }}</span>
          </div>
        </div>
      </div>

      <el-alert
        v-for="(warning, idx) in warnings"
        :key="idx"
        :title="warning.title"
        :type="warning.type"
        :closable="false"
        class="warn-item"
      />

      <el-tabs v-model="activeTab" class="stats-tabs">
        <el-tab-pane label="互动概览" name="overview">
          <div class="metric-grid">
            <div v-for="item in metricCards" :key="item.key" class="metric-card" :style="{ '--tone': item.color }">
              <div class="metric-icon" v-html="item.icon"></div>
              <div>
                <div class="metric-val">{{ fmtNum(item.value) }}</div>
                <div class="metric-label">{{ item.label }}</div>
              </div>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title">好差评对比</div>
            <div class="compare-track">
              <div class="like-seg" :style="{ width: `${likeRate}%` }"></div>
              <div class="dislike-seg" :style="{ width: `${dislikeRate}%` }"></div>
            </div>
            <div class="compare-meta">
              <span>点赞：{{ fmtNum(stats.likeCount) }}（{{ likeRate.toFixed(2) }}%）</span>
              <span>点踩：{{ fmtNum(stats.dislikeCount) }}（{{ dislikeRate.toFixed(2) }}%）</span>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title">互动率</div>
            <div class="rate-row" v-for="item in rateList" :key="item.label">
              <span class="rate-name">{{ item.label }}</span>
              <div class="rate-bar">
                <div class="rate-bar-fill" :style="{ width: `${item.rate}%` }"></div>
              </div>
              <span class="rate-val">{{ item.rate.toFixed(2) }}%</span>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane v-if="typeMeta.hasSubItems" label="子项统计" name="subItems">
          <div class="trend-toolbar">
            <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
              <el-radio-button :label="7">近7天</el-radio-button>
              <el-radio-button :label="30">近30天</el-radio-button>
            </el-radio-group>
            <el-radio-group v-model="trendMetric" size="small">
              <el-radio-button label="view">阅读/播放</el-radio-button>
              <el-radio-button label="favorite">收藏</el-radio-button>
            </el-radio-group>
          </div>
          <div class="panel trend-panel" v-loading="trendLoading">
            <div class="panel-title">子项时间趋势</div>
            <div v-if="trendHasData">
              <v-chart :option="trendOption" style="height: 280px" autoresize />
            </div>
            <el-empty v-else description="暂无趋势数据" />
          </div>

          <el-table :data="subItems" border stripe v-loading="subLoading" size="small">
            <el-table-column prop="no" label="序号" width="90" />
            <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" width="140">
              <template #default="{ row }">{{ String(row.publishTime || '-').slice(0, 10) }}</template>
            </el-table-column>
            <el-table-column :label="typeMeta.viewLabel" width="130">
              <template #default="{ row }"><span class="num-primary">{{ fmtNum(row.viewCount) }}</span></template>
            </el-table-column>
            <el-table-column label="收藏量" width="130">
              <template #default="{ row }"><span class="num-warm">{{ fmtNum(row.favoriteCount) }}</span></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getContentStats, getSubItemStats, getSubItemTrend } from '@/api/adminStats.js'
import { toAbsoluteUrl } from '@/api/novelApi.js'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent, LegendComponent])

const props = defineProps({
  visible: { type: Boolean, default: false },
  contentId: { type: [Number, String], default: null },
  contentType: { type: Number, required: true },
  contentTitle: { type: String, default: '' },
})

const emit = defineEmits(['update:visible'])

const TYPE_META = {
  1: { label: '番剧', hasSubItems: true, viewLabel: '播放量' },
  2: { label: '视频', hasSubItems: true, viewLabel: '播放量' },
  3: { label: '漫画', hasSubItems: true, viewLabel: '阅读量' },
  4: { label: '轻小说', hasSubItems: true, viewLabel: '阅读量' },
  6: { label: '音乐', hasSubItems: false, viewLabel: '播放量' },
}

const HERO_ICONS = {
  play: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M5.25 5.65a1 1 0 0 1 1.5-.87l11.25 6.35a1 1 0 0 1 0 1.74L6.75 19.22a1 1 0 0 1-1.5-.87V5.65Z"/></svg>',
  like: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M14.25 9V5.25A2.25 2.25 0 0 0 12 3l-1.66 5.82a2.25 2.25 0 0 1-2.16 1.63H5.25v8.25h10.12a2.25 2.25 0 0 0 2.2-1.75l1.01-4.5A2.25 2.25 0 0 0 16.4 9h-2.15Z"/><path stroke-linecap="round" stroke-linejoin="round" d="M5.25 10.5H3v8.25h2.25"/></svg>',
  dislike: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M9.75 15v3.75A2.25 2.25 0 0 0 12 21l1.66-5.82a2.25 2.25 0 0 1 2.16-1.63h2.93V5.3H8.63a2.25 2.25 0 0 0-2.2 1.75l-1.01 4.5A2.25 2.25 0 0 0 7.6 15h2.15Z"/><path stroke-linecap="round" stroke-linejoin="round" d="M18.75 13.5H21V5.25h-2.25"/></svg>',
  star: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="m11.48 3.5-2.25 4.56-5.03.73 3.64 3.55-.86 5.01 4.5-2.37 4.5 2.37-.86-5.01 3.64-3.55-5.03-.73-2.25-4.56Z"/></svg>',
  heart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M12 20.25s-7.5-4.35-7.5-10.13a4.12 4.12 0 0 1 7.5-2.42 4.12 4.12 0 0 1 7.5 2.42C19.5 15.9 12 20.25 12 20.25Z"/></svg>',
  chat: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M7.5 8.25h9m-9 3h5.25m7.5-1.5a8.25 8.25 0 1 1-3.25-6.56L21 3.75l-.56 3.81a8.2 8.2 0 0 1 .81 2.19Z"/></svg>',
}

const typeMeta = computed(() => TYPE_META[props.contentType] || TYPE_META[2])
const loading = ref(false)
const subLoading = ref(false)
const activeTab = ref('overview')
const stats = ref({})
const subItems = ref([])
const subLoaded = ref(false)
const statsCoverUrl = computed(() => toAbsoluteUrl(stats.value?.coverUrl || ''))
const trendDays = ref(7)
const trendMetric = ref('view')
const trendLoading = ref(false)
const trendDates = ref([])
const trendSeries = ref([])
const trendHasData = computed(() => trendDates.value.length > 0 && trendSeries.value.length > 0)

const metricCards = computed(() => [
  { key: 'view', label: typeMeta.value.viewLabel, value: stats.value.viewCount || 0, color: '#2563eb', icon: HERO_ICONS.play },
  { key: 'like', label: '点赞', value: stats.value.likeCount || 0, color: '#10b981', icon: HERO_ICONS.like },
  { key: 'dislike', label: '点踩', value: stats.value.dislikeCount || 0, color: '#ef4444', icon: HERO_ICONS.dislike },
  { key: 'collect', label: '收藏', value: stats.value.collectCount || 0, color: '#f59e0b', icon: HERO_ICONS.star },
  { key: 'follow', label: typeMeta.value.hasSubItems ? '追更' : '关注', value: stats.value.followCount || 0, color: '#ec4899', icon: HERO_ICONS.heart },
  { key: 'comment', label: '评论', value: stats.value.commentCount || 0, color: '#14b8a6', icon: HERO_ICONS.chat },
])

const likeRate = computed(() => {
  const base = Number(stats.value.likeCount || 0) + Number(stats.value.dislikeCount || 0)
  return base ? toRate(stats.value.likeCount || 0, base) : 0
})

const dislikeRate = computed(() => {
  const base = Number(stats.value.likeCount || 0) + Number(stats.value.dislikeCount || 0)
  return base ? toRate(stats.value.dislikeCount || 0, base) : 0
})

const rateList = computed(() => {
  const base = Number(stats.value.viewCount || 0)
  const list = [
    { label: '点赞率', rate: toRate(stats.value.likeCount || 0, base) },
    { label: '收藏率', rate: toRate(stats.value.collectCount || 0, base) },
    { label: '评论率', rate: toRate(stats.value.commentCount || 0, base) },
  ]
  if (typeMeta.value.hasSubItems) {
    list.push({ label: '追更率', rate: toRate(stats.value.followCount || 0, base) })
  }
  return list
})

const warnings = computed(() => {
  const rows = []
  const base = Number(stats.value.likeCount || 0) + Number(stats.value.dislikeCount || 0)
  if (base > 0 && Number(stats.value.dislikeCount || 0) / base > 0.3) {
    rows.push({ title: '内容点踩占比超过 30%，建议排查内容质量或标签匹配。', type: 'warning' })
  }
  if (Number(stats.value.status) === 1 && Number(stats.value.viewCount || 0) === 0) {
    rows.push({ title: '内容已发布但播放/阅读为 0，请检查推荐位、可见性或资源可用性。', type: 'error' })
  }
  return rows
})

const trendOption = computed(() => {
  const key = trendMetric.value === 'favorite' ? 'favoriteCounts' : 'viewCounts'
  const suffix = trendMetric.value === 'favorite' ? '收藏' : (typeMeta.value.viewLabel || '阅读/播放')
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, type: 'scroll' },
    grid: { left: 36, right: 16, top: 36, bottom: 24 },
    xAxis: { type: 'category', data: trendDates.value },
    yAxis: { type: 'value', minInterval: 1 },
    series: trendSeries.value.map(item => ({
      type: 'line',
      smooth: true,
      name: `#${item.no || '-'} ${item.title || item.id} ${suffix}`,
      data: Array.isArray(item[key]) ? item[key] : [],
    })),
  }
})

watch(() => props.visible, async visible => {
  if (!visible) return
  activeTab.value = 'overview'
  stats.value = {}
  subItems.value = []
  subLoaded.value = false
  trendDates.value = []
  trendSeries.value = []
  trendDays.value = 7
  trendMetric.value = 'view'
  await loadStats()
}, { immediate: true })

watch(activeTab, async tab => {
  if (tab !== 'subItems' || !typeMeta.value.hasSubItems || subLoaded.value) return
  await Promise.all([loadSubItems(), loadTrend()])
})

async function loadStats() {
  if (!props.contentId) return
  loading.value = true
  try {
    const res = await getContentStats(props.contentId)
    const body = res?.data && res?.code === undefined ? res.data : res
    if (body?.code === 200) {
      stats.value = body.data || {}
      return
    }
    ElMessage.error(body?.message || '加载统计失败')
  } catch (error) {
    console.error(error)
    ElMessage.error('加载统计失败')
  } finally {
    loading.value = false
  }
}

async function loadSubItems() {
  if (!props.contentId) return
  subLoading.value = true
  try {
    const res = await getSubItemStats(props.contentId, props.contentType)
    const body = res?.data && res?.code === undefined ? res.data : res
    if (body?.code === 200) {
      subItems.value = Array.isArray(body.data) ? body.data : []
      subLoaded.value = true
      return
    }
    ElMessage.error(body?.message || '加载子项统计失败')
  } catch (error) {
    console.error(error)
    ElMessage.error('加载子项统计失败')
  } finally {
    subLoading.value = false
  }
}

async function loadTrend() {
  if (!props.contentId || !typeMeta.value.hasSubItems) return
  trendLoading.value = true
  try {
    const res = await getSubItemTrend(props.contentId, props.contentType, trendDays.value)
    const body = res?.data && res?.code === undefined ? res.data : res
    if (body?.code === 200) {
      const payload = body.data || {}
      trendDates.value = Array.isArray(payload.dates) ? payload.dates : []
      trendSeries.value = Array.isArray(payload.series) ? payload.series : []
      return
    }
    ElMessage.error(body?.message || '加载趋势数据失败')
  } catch (error) {
    console.error(error)
    ElMessage.error('加载趋势数据失败')
  } finally {
    trendLoading.value = false
  }
}

function fmtNum(value) {
  const n = Number(value || 0)
  if (n >= 100000000) return `${(n / 100000000).toFixed(1)}亿`
  if (n >= 10000) return `${(n / 10000).toFixed(1)}万`
  return `${Math.round(n)}`
}

function toRate(part, base) {
  const b = Number(base || 0)
  if (!b) return 0
  return Math.min((Number(part || 0) / b) * 100, 100)
}

function statusLabel(status) {
  const n = Number(status)
  if (n === 0) return '草稿/连载'
  if (n === 1) return '已发布/完结'
  if (n === 2 || n === 3) return '下架'
  return '未知'
}

function statusType(status) {
  const n = Number(status)
  if (n === 1) return 'success'
  if (n === 2 || n === 3) return 'danger'
  return 'info'
}
</script>

<style scoped>
.stats-drawer { padding-right: 4px; }
.head-card { display:flex; gap:14px; margin-bottom: 12px; padding: 12px; border:1px solid #ebeef5; border-radius: 10px; }
.head-cover { width:112px; height:63px; border-radius:8px; overflow:hidden; background:#f5f7fa; }
.cover-ph { width:100%;height:100%;display:flex;align-items:center;justify-content:center;color:#909399;font-size:12px; }
.head-main { flex:1; min-width:0; }
.head-title { font-size:16px; font-weight:600; color:#1f2937; margin-bottom: 8px; }
.head-meta { display:flex; flex-wrap:wrap; gap:8px 12px; color:#606266; font-size:12px; align-items:center; }
.warn-item { margin-bottom: 10px; }
.trend-toolbar { margin-bottom: 10px; display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.trend-panel { margin-bottom: 14px; }
.metric-grid { display:grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-bottom: 14px; }
.metric-card { border-radius: 12px; padding: 12px; background: color-mix(in srgb, var(--tone) 14%, #ffffff); display:flex; align-items:center; gap:12px; transition: transform .2s ease, box-shadow .2s ease; }
.metric-card:hover { transform: translateY(-3px); box-shadow:0 8px 16px rgba(15,23,42,.12); }
.metric-icon { width: 28px; height: 28px; color: var(--tone); }
.metric-icon :deep(svg){ width:100%; height:100%; }
.metric-val { font-size:22px; font-weight:700; color:#111827; line-height:1.1; }
.metric-label { margin-top:2px; color:#6b7280; font-size:12px; }
.panel { margin-bottom: 16px; border:1px solid #ebeef5; border-radius: 10px; padding: 12px; }
.panel-title { font-weight: 600; margin-bottom: 10px; }
.compare-track { height: 12px; display:flex; border-radius: 999px; overflow:hidden; background:#f3f4f6; }
.like-seg { background:#22c55e; transition: width .6s ease; }
.dislike-seg { background:#ef4444; transition: width .6s ease; }
.compare-meta { margin-top:8px; display:flex; justify-content:space-between; color:#6b7280; font-size:12px; }
.rate-row { display:flex; align-items:center; gap:12px; margin-bottom: 10px; }
.rate-name { width:62px; color:#4b5563; font-size:13px; }
.rate-bar { flex:1; height:9px; border-radius:999px; background:#eef2ff; overflow:hidden; }
.rate-bar-fill { height:100%; border-radius:999px; background:linear-gradient(90deg,#6366f1,#8b5cf6); transition: width 0.6s ease; }
.rate-val { width:64px; text-align:right; font-weight:600; color:#374151; }
.num-primary { color:#2563eb; font-weight:700; }
.num-warm { color:#f59e0b; font-weight:700; }
</style>
