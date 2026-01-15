<template>
  <div class="home-manage">
    <div class="header">
      <div>
        <h2 class="title">首页管理 / {{ currentLabel }}</h2>
        <p class="desc">统一维护首页数据，当前模块：{{ currentLabel }}</p>
      </div>
      <div class="actions">
        <el-button @click="handleReset">重新拉取</el-button>
        <el-button type="primary" @click="handleSave">保存配置</el-button>
        <el-button @click="handlePreview">预览数据</el-button>
      </div>
    </div>

    <component :is="currentPanel" ref="panelRef" :tab="activeTab" />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import CarouselPanel from './panels/CarouselPanel.vue'
import TodayAlbumPanel from './panels/TodayAlbumPanel.vue'
import FortunePanel from './panels/FortunePanel.vue'
import TodayRecommendPanel from './panels/TodayRecommendPanel.vue'
import LatestPanel from './panels/LatestPanel.vue'
import HotAnimePanel from './panels/HotAnimePanel.vue'
import HotComicPanel from './panels/HotComicPanel.vue'
import HotNovelPanel from './panels/HotNovelPanel.vue'
import GameCenterPanel from './panels/GameCenterPanel.vue'
import LatestNewsPanel from './panels/LatestNewsPanel.vue'
import RankingPanel from './panels/RankingPanel.vue'

const route = useRoute()
const panelRef = ref(null)

const panelMap = {
  carousel: { label: '轮播图', component: CarouselPanel },
  todayAlbum: { label: '今日推荐专辑', component: TodayAlbumPanel },
  fortune: { label: '每日一卦 + 日期', component: FortunePanel },
  todayRecommend: { label: '今日推荐', component: TodayRecommendPanel },
  latest: { label: '最新更新', component: LatestPanel },
  hotAnime: { label: '热门动画', component: HotAnimePanel },
  hotComic: { label: '热门漫画', component: HotComicPanel },
  hotNovel: { label: '热门小说', component: HotNovelPanel },
  gameCenter: { label: '游戏中心', component: GameCenterPanel },
  latestNews: { label: '最新资讯', component: LatestNewsPanel },
  ranking: { label: '热门排行', component: RankingPanel }
}

const activeTab = computed(() => route.params?.tab || route.query?.tab || 'carousel')
const currentPanel = computed(() => panelMap[activeTab.value]?.component || CarouselPanel)
const currentLabel = computed(() => panelMap[activeTab.value]?.label || '轮播图')

const handleSave = () => {
  panelRef.value?.save?.()
}

const handleReset = () => {
  panelRef.value?.reload?.()
}

const handlePreview = () => {
  panelRef.value?.preview?.()
}
</script>

<style scoped>
.home-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.title {
  font-size: 20px;
  font-weight: 600;
}

.desc {
  margin-top: 4px;
  color: #8a8a8a;
}

.actions {
  display: flex;
  gap: 8px;
}
</style>
