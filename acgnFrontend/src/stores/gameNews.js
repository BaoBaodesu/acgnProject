import { defineStore } from 'pinia'
import { fetchGameNewsDetail, fetchGameNewsPage } from '@/api/gameNewsApi'

export const useGameNewsStore = defineStore('gameNews', {
  state: () => ({
    loading: false,
    page: 1,
    size: 20,
    total: 0,
    keyword: '',
    records: [],
    detail: null,
  }),
  actions: {
    async loadPage(page) {
      if (page) this.page = page
      this.loading = true
      try {
        const data = await fetchGameNewsPage({
          page: this.page,
          size: this.size,
          keyword: this.keyword || undefined,
        })
        this.total = data.total || 0
        this.records = data.records || []
      } finally {
        this.loading = false
      }
    },
    async loadDetail(id) {
      this.loading = true
      this.detail = null
      try {
        const data = await fetchGameNewsDetail(id)
        this.detail = data || null
      } catch (error) {
        this.detail = null
      } finally {
        this.loading = false
      }
    },
  },
})
