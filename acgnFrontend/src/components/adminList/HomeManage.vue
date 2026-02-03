<template>
  <div class="home-manage-container">
    <component :is="currentPanel" v-if="currentPanel" />
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CarouselManagePanel from '../home/CarouselManagePanel.vue'
import TodayAlbumManagePanel from '../home/TodayAlbumManagePanel.vue'
import FortuneDateManagePanel from '../home/FortuneDateManagePanel.vue'
import RecommendManagePanel from '../home/RecommendManagePanel.vue'
import LatestManagePanel from '../home/LatestManagePanel.vue'
import HotAnimeManagePanel from '../home/HotAnimeManagePanel.vue'
import HotComicManagePanel from '../home/HotComicManagePanel.vue'
import HotNovelManagePanel from '../home/HotNovelManagePanel.vue'
import GameCenterManagePanel from '../home/GameCenterManagePanel.vue'
import NewsManagePanel from '../home/NewsManagePanel.vue'
import RankingManagePanel from '../home/RankingManagePanel.vue'

const route = useRoute()
const router = useRouter()

const panelMap = {
  carousel: CarouselManagePanel,
  'today-album': TodayAlbumManagePanel,
  'fortune-date': FortuneDateManagePanel,
  recommend: RecommendManagePanel,
  latest: LatestManagePanel,
  'hot-anime': HotAnimeManagePanel,
  'hot-comic': HotComicManagePanel,
  'hot-novel': HotNovelManagePanel,
  'game-center': GameCenterManagePanel,
  news: NewsManagePanel,
  ranking: RankingManagePanel
}

const currentSection = computed(() => route.meta?.section || route.params?.section || 'carousel')
const currentPanel = computed(() => panelMap[currentSection.value])

watch(
  () => currentSection.value,
  (section) => {
    if (!panelMap[section]) {
      router.replace('/admin/home/carousel')
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.home-manage-container {
  padding: 16px 12px;
}
</style>
