<template>
  <div class="dashboard">
    <!-- 欢迎区 -->
    <div class="welcome-section">
      <div class="welcome-left">
        <h2 class="welcome-title">欢迎回来，{{ adminName }}</h2>
        <p class="welcome-subtitle">{{ todayStr }}　{{ weekDay }}</p>
      </div>
      <div class="welcome-right">
        <span class="sys-label">ACGN 资讯内容管理系统</span>
      </div>
    </div>

    <!-- 数据统计卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="item in statCards" :key="item.key">
        <div class="stat-card" :style="{ borderLeftColor: item.color }">
          <div class="stat-icon" :style="{ backgroundColor: item.bg }">
            <i :class="item.icon" :style="{ color: item.color }"></i>
          </div>
          <div class="stat-info">
            <span class="stat-value">{{ item.value }}</span>
            <span class="stat-label">{{ item.label }}</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 第二行卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="item in statCards2" :key="item.key">
        <div class="stat-card" :style="{ borderLeftColor: item.color }">
          <div class="stat-icon" :style="{ backgroundColor: item.bg }">
            <i :class="item.icon" :style="{ color: item.color }"></i>
          </div>
          <div class="stat-info">
            <span class="stat-value">{{ item.value }}</span>
            <span class="stat-label">{{ item.label }}</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 内容概览（ECharts 柱状图 + 饼图） + 快捷操作 -->
    <el-row :gutter="16" class="content-row">
      <!-- 柱状图 -->
      <el-col :span="14">
        <div class="panel">
          <h3 class="panel-title">内容概览</h3>
          <v-chart :option="barOption" style="height: 320px" autoresize />
        </div>
      </el-col>

      <!-- 快捷操作 -->
      <el-col :span="10">
        <div class="panel">
          <h3 class="panel-title">快捷操作</h3>
          <div class="shortcut-grid">
            <div
                v-for="sc in shortcuts"
                :key="sc.path"
                class="shortcut-item"
                @click="$router.push(sc.path)"
            >
              <div class="shortcut-icon" :style="{ backgroundColor: sc.bg }">
                <i :class="sc.icon" :style="{ color: sc.color }"></i>
              </div>
              <span class="shortcut-text">{{ sc.label }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 饼图 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <div class="panel">
          <h3 class="panel-title">内容占比</h3>
          <v-chart :option="pieOption" style="height: 320px" autoresize />
        </div>
      </el-col>
      <el-col :span="12">
        <div class="panel">
          <h3 class="panel-title">系统信息</h3>
          <el-descriptions :column="2" border size="default">
            <el-descriptions-item label="系统版本">v1.0.0</el-descriptions-item>
            <el-descriptions-item label="Spring Boot">2.1.3.RELEASE</el-descriptions-item>
            <el-descriptions-item label="前端框架">Vue 3 + Element Plus</el-descriptions-item>
            <el-descriptions-item label="数据库">MySQL 8</el-descriptions-item>
            <el-descriptions-item label="JDK">1.8</el-descriptions-item>
            <el-descriptions-item label="构建工具">Maven 3.5.2 / Vite</el-descriptions-item>
          </el-descriptions>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/api/request.js'

/* ========== ECharts 按需引入 ========== */
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  LegendComponent
} from 'echarts/components'

use([CanvasRenderer, BarChart, PieChart, GridComponent, TooltipComponent, LegendComponent])

/* ---------- 日期 ---------- */
const weekMap = ['日', '一', '二', '三', '四', '五', '六']
const now = new Date()
const todayStr = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日`
const weekDay = `星期${weekMap[now.getDay()]}`

/* ---------- 管理员名称 ---------- */
const adminName = ref('管理员')
const fetchAdminName = async () => {
  try {
    const uid = localStorage.getItem('uid')
    if (!uid) return
    const res = await request.get('/user/info', { params: { uid } })
    if (res.code === 200 && res.data.username) {
      adminName.value = res.data.username
    }
  } catch (e) {
    console.warn('获取管理员名称失败', e)
  }
}

/* ---------- 统计数据 ---------- */
const stats = ref({
  userCount: 0,
  animeCount: 0,
  comicCount: 0,
  novelCount: 0,
  gameCount: 0,
  videoCount: 0,
  musicAlbumCount: 0,
  tagCount: 0
})

const fetchStats = async () => {
  try {
    const res = await request.get('/admin/dashboard/stats')
    if (res.code === 200) {
      stats.value = { ...stats.value, ...res.data }
    }
  } catch (e) {
    console.warn('仪表盘统计接口暂未实现', e)
  }
}

/* ---------- 第一排卡片 ---------- */
const statCards = computed(() => [
  {
    key: 'user', label: '用户总数', value: stats.value.userCount,
    icon: 'el-icon-user', color: '#409EFF', bg: '#ecf5ff'
  },
  {
    key: 'anime', label: '番剧总数', value: stats.value.animeCount,
    icon: 'el-icon-film', color: '#E6A23C', bg: '#fdf6ec'
  },
  {
    key: 'comic', label: '漫画总数', value: stats.value.comicCount,
    icon: 'el-icon-notebook-2', color: '#F56C6C', bg: '#fef0f0'
  },
  {
    key: 'novel', label: '小说总数', value: stats.value.novelCount,
    icon: 'el-icon-reading', color: '#67C23A', bg: '#f0f9eb'
  }
])

/* ---------- 第二排卡片 ---------- */
const statCards2 = computed(() => [
  {
    key: 'game', label: '游戏总数', value: stats.value.gameCount,
    icon: 'el-icon-s-help', color: '#9B59B6', bg: '#f5eef8'
  },
  {
    key: 'video', label: '视频总数', value: stats.value.videoCount,
    icon: 'el-icon-video-camera', color: '#1ABC9C', bg: '#e8f8f5'
  },
  {
    key: 'music', label: '音乐专辑', value: stats.value.musicAlbumCount,
    icon: 'el-icon-headset', color: '#E74C3C', bg: '#fdedec'
  },
  {
    key: 'tag', label: '标签总数', value: stats.value.tagCount,
    icon: 'el-icon-collection-tag', color: '#3498DB', bg: '#ebf5fb'
  }
])

/* ========== ECharts 配置 ========== */
const colorList = ['#E6A23C', '#F56C6C', '#67C23A', '#9B59B6', '#1ABC9C', '#E74C3C']

/* 柱状图 */
const barOption = computed(() => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' }
  },
  grid: { left: 60, right: 30, top: 20, bottom: 30 },
  xAxis: {
    type: 'category',
    data: ['番剧', '漫画', '小说', '游戏', '视频', '专辑'],
    axisLabel: { color: '#606266' }
  },
  yAxis: {
    type: 'value',
    axisLabel: { color: '#909399' },
    splitLine: { lineStyle: { type: 'dashed' } }
  },
  series: [{
    type: 'bar',
    barWidth: '40%',
    data: [
      { value: stats.value.animeCount, itemStyle: { color: colorList[0] } },
      { value: stats.value.comicCount, itemStyle: { color: colorList[1] } },
      { value: stats.value.novelCount, itemStyle: { color: colorList[2] } },
      { value: stats.value.gameCount,  itemStyle: { color: colorList[3] } },
      { value: stats.value.videoCount, itemStyle: { color: colorList[4] } },
      { value: stats.value.musicAlbumCount, itemStyle: { color: colorList[5] } }
    ],
    itemStyle: { borderRadius: [4, 4, 0, 0] }
  }]
}))

/* 饼图 */
const pieOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    formatter: '{b}：{c} ({d}%)'
  },
  legend: {
    bottom: 0,
    textStyle: { color: '#606266' }
  },
  series: [{
    type: 'pie',
    radius: ['40%', '70%'],
    center: ['50%', '45%'],
    avoidLabelOverlap: true,
    itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
    label: { show: true, formatter: '{b} {d}%' },
    data: [
      { value: stats.value.animeCount, name: '番剧', itemStyle: { color: colorList[0] } },
      { value: stats.value.comicCount, name: '漫画', itemStyle: { color: colorList[1] } },
      { value: stats.value.novelCount, name: '小说', itemStyle: { color: colorList[2] } },
      { value: stats.value.gameCount,  name: '游戏', itemStyle: { color: colorList[3] } },
      { value: stats.value.videoCount, name: '视频', itemStyle: { color: colorList[4] } },
      { value: stats.value.musicAlbumCount, name: '专辑', itemStyle: { color: colorList[5] } }
    ]
  }]
}))

/* ---------- 快捷操作 ---------- */
const shortcuts = [
  { label: '轮播图管理', path: '/admin/home/carousel', icon: 'el-icon-picture-outline', color: '#409EFF', bg: '#ecf5ff' },
  { label: '上传视频', path: '/admin/videos/upload', icon: 'el-icon-upload', color: '#67C23A', bg: '#f0f9eb' },
  { label: '番剧列表', path: '/admin/anime', icon: 'el-icon-film', color: '#E6A23C', bg: '#fdf6ec' },
  { label: '漫画列表', path: '/admin/comics', icon: 'el-icon-notebook-2', color: '#F56C6C', bg: '#fef0f0' },
  { label: '用户管理', path: '/admin/users', icon: 'el-icon-user', color: '#9B59B6', bg: '#f5eef8' },
  { label: '标签管理', path: '/admin/tags', icon: 'el-icon-collection-tag', color: '#3498DB', bg: '#ebf5fb' }
]

onMounted(() => {
  fetchAdminName()
  fetchStats()
})
</script>

<style scoped>
.dashboard {
  padding: 4px;
}

/* 欢迎区 */
.welcome-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  padding: 24px 32px;
  margin-bottom: 20px;
  color: #fff;
}
.welcome-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 6px 0;
}
.welcome-subtitle {
  margin: 0;
  font-size: 14px;
  opacity: 0.85;
}
.sys-label {
  font-size: 13px;
  opacity: 0.7;
  letter-spacing: 1px;
}

/* 统计卡片 */
.stat-row {
  margin-bottom: 16px;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #fff;
  border-radius: 6px;
  padding: 18px 16px;
  border-left: 4px solid transparent;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  transition: box-shadow 0.2s;
}
.stat-card:hover {
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.1);
}
.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}
.stat-info {
  display: flex;
  flex-direction: column;
}
.stat-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
  color: #303133;
}
.stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 2px;
}

/* 面板通用 */
.panel {
  background: #fff;
  border-radius: 6px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  height: 100%;
}
.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 16px 0;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f0f0;
}

/* 快捷操作 */
.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.shortcut-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s;
}
.shortcut-item:hover {
  background-color: #f5f7fa;
}
.shortcut-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}
.shortcut-text {
  font-size: 12px;
  color: #606266;
}

/* 内容行 */
.content-row {
  align-items: stretch;
}
</style>