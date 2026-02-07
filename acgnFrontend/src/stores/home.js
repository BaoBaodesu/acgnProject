import { defineStore } from 'pinia'
import { getHomeData } from '@/api/homeAdminApi'

const fortunePool = [
  '大吉:今日欧气爆棚!',
  '中吉:有小惊喜',
  '小吉:一切平顺',
  '凶:小心网购剁手',
  '大凶:宜宅家补番'
]

export const useHomeStore = defineStore('home', {
  state: () => ({
    fortune: '点击抽签获取今日运势~',
    date: new Date().toLocaleDateString(),
    activeTab: 'hot',

    carouselItems: [],
    todayAlbum: null,
    recommendList: [],
    latestList: [],
    animeList: [],
    comicsList: [],
    novelsList: [],
    hotGames: [],
    upcomingGames: [],
    gameNews: [],
    rankingList: [],

    loading: false,
    loaded: false,
    error: null
  }),

  getters: {
    showGames: (state) => {
      return state.activeTab === 'hot' ? state.hotGames : state.upcomingGames
    }
  },

  actions: {
    async loadHomeData() {
      if (this.loading || this.loaded) return

      this.loading = true
      this.error = null

      try {
        const res = await getHomeData()
        if (res.code === 200) {
          const payload = this.parsePayload(res.data?.payload)
          const sections = payload.sections || {}

          this.carouselItems = sections.carousel?.items || []
          this.todayAlbum = sections['today-album']?.items?.[0] || null
          this.recommendList = sections.recommend?.items || []
          this.latestList = sections.latest?.items || []
          this.animeList = sections['hot-anime']?.items || []
          this.comicsList = sections['hot-comic']?.items || []
          this.novelsList = sections['hot-novel']?.items || []

          const gameCenter = sections['game-center']?.items || []
          this.hotGames = gameCenter.filter(g => g.category === 'hot')
          this.upcomingGames = gameCenter.filter(g => g.category === 'upcoming')

          this.gameNews = sections.news?.items || []
          this.rankingList = sections.ranking?.items || []

          this.loaded = true
        } else {
          throw new Error(res.message || '加载首页数据失败')
        }
      } catch (err) {
        this.error = err.message || '网络错误'
        console.error('加载首页数据失败', err)
        this.loadFallbackData()
      } finally {
        this.loading = false
      }
    },

    parsePayload(payload) {
      if (!payload) return {}
      if (typeof payload === 'string') {
        try {
          return JSON.parse(payload)
        } catch (error) {
          return {}
        }
      }
      return payload
    },

    loadFallbackData() {
      this.loaded = true
    },

    async refreshHomeData() {
      this.loaded = false
      await this.loadHomeData()
    },

    setActiveTab(tab) {
      this.activeTab = tab
    },

    drawFortune() {
      const index = Math.floor(Math.random() * fortunePool.length)
      this.fortune = fortunePool[index]
    },

    shuffleRecommend() {
      this.recommendList = [...this.recommendList].sort(() => Math.random() - 0.5)
    }
  }
})
