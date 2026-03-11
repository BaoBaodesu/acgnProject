import { defineStore } from 'pinia'
import { getHomeData } from '@/api/homeAdminApi'
import { toAbsoluteUrl } from '@/api/animeApi'
import { fetchGameNewsTopN } from '@/api/gameNewsApi'
import { useUserSettingsStore } from '@/stores/useUserSettingsStore'

const HOME_DATA_TTL_MS = 60 * 1000

const fortunePool = [
  '大吉：今日欧气爆棚！',
  '中吉：会有小惊喜',
  '小吉：一切平顺',
  '凶：下单前多看一眼',
  '大凶：宜宅家补番'
]

export const useHomeStore = defineStore('home', {
  state: () => ({
    fortune: '点击抽签获取今日运势~',
    date: new Date().toLocaleDateString(),
    activeTab: 'hot',

    carouselItems: [],
    todayAlbums: [],
    todayAlbumIndex: 0,
    todayAlbum: null,
    recommendList: [],
    latestList: [],
    animeList: [],
    comicsList: [],
    novelsList: [],
    hotGames: [],
    upcomingGames: [],
    gameNews: [],
    gameCenterEntryRoute: '/game/news',
    rankingList: [],

    loading: false,
    recommendRefreshing: false,
    loaded: false,
    error: null,
    lastLoadedAt: 0
  }),

  getters: {
    showGames: (state) => state.hotGames
  },

  actions: {
    normalizeCover(item) {
      if (!item) return ''
      const rawCover =
        item.coverUrl ||
        item.cover_url ||
        item.cover ||
        item.cover_path ||
        item.coverPath ||
        item.image ||
        item.pic ||
        item.displayImageUrl ||
        item.contentCoverUrl ||
        item.customImageUrl ||
        ''
      return toAbsoluteUrl(rawCover)
    },

    normalizeItem(item) {
      if (!item) return item
      const coverUrl = this.normalizeCover(item)
      const displayImageUrl = item.displayImageUrl ? toAbsoluteUrl(item.displayImageUrl) : ''
      const customImageUrl = item.customImageUrl ? toAbsoluteUrl(item.customImageUrl) : ''
      const image = item.image ? toAbsoluteUrl(item.image) : ''
      return {
        ...item,
        coverUrl: coverUrl || item.coverUrl || '',
        cover: coverUrl || item.cover || '',
        displayImageUrl: displayImageUrl || item.displayImageUrl || '',
        customImageUrl: customImageUrl || item.customImageUrl || '',
        image: image || item.image || ''
      }
    },

    isEnabledItem(item) {
      const enabled = item?.enabled
      if (enabled === null || enabled === undefined || enabled === '') return true
      if (typeof enabled === 'boolean') return enabled
      if (typeof enabled === 'number') return enabled === 1
      const text = String(enabled).trim().toLowerCase()
      return text === '1' || text === 'true'
    },

    filterEnabledItems(list) {
      if (!Array.isArray(list)) return []
      return list.filter((item) => this.isEnabledItem(item))
    },

    async loadHomeData(force = false) {
      if (this.loading) return
      const now = Date.now()
      const isFresh = this.loaded && this.lastLoadedAt > 0 && (now - this.lastLoadedAt) < HOME_DATA_TTL_MS
      if (!force && isFresh) return

      this.loading = true
      this.error = null

      try {
        const settingsStore = useUserSettingsStore()
        const rc = settingsStore.recommendConfig
        const recommendParams = rc
          ? {
              animeMin: rc.animeMin ?? 2,
              comicMin: rc.comicMin ?? 2,
              novelMin: rc.novelMin ?? 2,
              gameMin: rc.gameMin ?? 2
            }
          : {}
        const res = await getHomeData(recommendParams)
        if (res.code === 200) {
          const payload = this.parsePayload(res.data?.payload)
          const sections = payload.sections || {}

          this.carouselItems = this.filterEnabledItems(sections.carousel?.items || []).map(item => this.normalizeItem(item))
          const todayAlbums = this.filterEnabledItems(sections['today-album']?.items || [])
            .map(item => this.normalizeItem(item))
            .slice(0, 3)
          this.todayAlbums = todayAlbums
          this.todayAlbumIndex = todayAlbums.length > 0
            ? Math.floor(Math.random() * todayAlbums.length)
            : 0
          this.todayAlbum = todayAlbums[this.todayAlbumIndex] || null
          this.recommendList = this.filterEnabledItems(sections.recommend?.items || []).map(item => this.normalizeItem(item))
          this.latestList = this.filterEnabledItems(sections.latest?.items || []).map(item => this.normalizeItem(item))
          this.animeList = this.filterEnabledItems(sections['hot-anime']?.items || []).map(item => this.normalizeItem(item))
          this.comicsList = this.filterEnabledItems(sections['hot-comic']?.items || []).map(item => this.normalizeItem(item))
          this.novelsList = this.filterEnabledItems(sections['hot-novel']?.items || []).map(item => this.normalizeItem(item))

          const gameCenterSection = sections['game-center'] || {}
          const gameCenter = this.filterEnabledItems(gameCenterSection.items || []).map(item => this.normalizeItem(item))
          this.hotGames = gameCenter
          this.upcomingGames = []
          this.gameCenterEntryRoute = gameCenterSection.entryRoute || '/game/news'

          const gameCenterTopNews = (gameCenterSection.topGameNews || []).map(item => this.normalizeItem(item))

          this.gameNews = gameCenterTopNews.length
            ? gameCenterTopNews
            : this.filterEnabledItems(sections.news?.items || []).map(item => this.normalizeItem(item))
          this.rankingList = this.filterEnabledItems(sections.ranking?.items || []).map(item => this.normalizeItem(item))

          await this.loadGameNewsTopN()
          this.loaded = true
          this.lastLoadedAt = Date.now()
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
      this.lastLoadedAt = Date.now()
    },


    /**
     * 调用 TopN 接口，对首页 gameNews 列表做兜底补充
     * 如果 home config sections 已经提供了 news 数据则跳过
     */
    async loadGameNewsTopN(limit = 5) {
      // gameNews 已有数据时不覆盖（来自 home config 下发）
      if (Array.isArray(this.gameNews) && this.gameNews.length > 0) {
        return
      }
      try {
        const res = await fetchGameNewsTopN(limit)
        const list = res?.data ?? res
        if (Array.isArray(list) && list.length > 0) {
          this.gameNews = list
        }
      } catch (e) {
        console.error('[homeStore] loadGameNewsTopN error', e)
      }
    },

    async refreshHomeData() {
      this.loaded = false
      this.lastLoadedAt = 0
      await this.loadHomeData(true)
    },

    async refreshRecommendSection() {
      if (this.recommendRefreshing) return
      this.recommendRefreshing = true
      try {
        const settingsStore = useUserSettingsStore()
        const rc = settingsStore.recommendConfig
        const params = rc
          ? {
              animeMin: rc.animeMin ?? 2,
              comicMin: rc.comicMin ?? 2,
              novelMin: rc.novelMin ?? 2,
              gameMin: rc.gameMin ?? 2
            }
          : {}
        const excludeRecommendIds = (Array.isArray(this.recommendList) ? this.recommendList : [])
          .map((item) => item?.contentId ?? item?.id)
          .filter((id) => id !== null && id !== undefined && String(id).trim() !== '')
          .slice(0, 16)
          .join(',')
        const res = await getHomeData({
          ...params,
          excludeRecommendIds,
          recommendNonce: Date.now()
        })
        if (res.code !== 200) {
          throw new Error(res.message || '刷新今日推荐失败')
        }
        const payload = this.parsePayload(res.data?.payload)
        const sections = payload.sections || {}
        this.recommendList = this.filterEnabledItems(sections.recommend?.items || []).map(item => this.normalizeItem(item))
      } finally {
        this.recommendRefreshing = false
      }
    },

    setActiveTab(tab) {
      this.activeTab = tab
    },

    drawFortune() {
      const index = Math.floor(Math.random() * fortunePool.length)
      this.fortune = fortunePool[index]
    },

    nextTodayAlbum() {
      if (!Array.isArray(this.todayAlbums) || this.todayAlbums.length <= 1) {
        this.todayAlbum = this.todayAlbums?.[0] || null
        return
      }
      this.todayAlbumIndex = (this.todayAlbumIndex + 1) % this.todayAlbums.length
      this.todayAlbum = this.todayAlbums[this.todayAlbumIndex] || null
    },

    shuffleRecommend() {
      this.recommendList = [...this.recommendList].sort(() => Math.random() - 0.5)
    }
  }
})
