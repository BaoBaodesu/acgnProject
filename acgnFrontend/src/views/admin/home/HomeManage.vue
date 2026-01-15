<template>
  <div class="home-manage-container">
    <component :is="currentPanel" v-if="currentPanel" />
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CarouselManagePanel from './sections/CarouselManagePanel.vue'
import TodayAlbumManagePanel from './sections/TodayAlbumManagePanel.vue'
import FortuneDateManagePanel from './sections/FortuneDateManagePanel.vue'
import RecommendManagePanel from './sections/RecommendManagePanel.vue'
import LatestManagePanel from './sections/LatestManagePanel.vue'
import HotAnimeManagePanel from './sections/HotAnimeManagePanel.vue'
import HotComicManagePanel from './sections/HotComicManagePanel.vue'
import HotNovelManagePanel from './sections/HotNovelManagePanel.vue'
import GameCenterManagePanel from './sections/GameCenterManagePanel.vue'
import NewsManagePanel from './sections/NewsManagePanel.vue'
import RankingManagePanel from './sections/RankingManagePanel.vue'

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
