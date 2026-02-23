import { defineStore } from 'pinia'
import { fetchNotifyList, fetchUnreadCount, markAllNotifyRead, markNotifyRead, SSE_URL } from '@/api/notify'
import { getToken } from '@/js/auth'

export const useNotifyStore = defineStore('notify', {
  state: () => ({
    unreadCount: 0,
    inboxItems: [],
    latestItems: [],
    sseConnected: false,
    eventSource: null,
  }),
  actions: {
    async fetchUnreadCount() {
      const res = await fetchUnreadCount()
      this.unreadCount = res?.data ?? 0
      return this.unreadCount
    },
    async fetchLatest() {
      const res = await fetchNotifyList({ page: 1, size: 10 })
      const items = res?.data?.items || res?.data || []
      this.latestItems = items
      return items
    },
    async fetchPage({ category, page = 1, size = 20 } = {}) {
      const res = await fetchNotifyList({ page, size, category })
      const items = res?.data?.items || res?.data || []
      this.inboxItems = items
      return items
    },
    async markRead(ids = []) {
      if (!ids.length) return
      await markNotifyRead(ids)
      this.inboxItems = this.inboxItems.map((item) => (ids.includes(item.inboxId) ? { ...item, read: true } : item))
      this.latestItems = this.latestItems.map((item) => (ids.includes(item.inboxId) ? { ...item, read: true } : item))
      await this.fetchUnreadCount()
    },
    async markAllRead(category) {
      await markAllNotifyRead(category)
      if (typeof category === 'number') {
        this.inboxItems = this.inboxItems.map((item) => (item.category === category ? { ...item, read: true } : item))
      } else {
        this.inboxItems = this.inboxItems.map((item) => ({ ...item, read: true }))
        this.latestItems = this.latestItems.map((item) => ({ ...item, read: true }))
      }
      await this.fetchUnreadCount()
    },
    connectSSE() {
      if (this.eventSource) return
      const base = import.meta.env.VITE_API_BASE_URL || ''
      const token = getToken()
      if (!token) {
        this.fetchUnreadCount().catch(() => void 0)
        return
      }
      const query = new URLSearchParams({ token }).toString()
      const url = `${base}${SSE_URL}?${query}`
      this.eventSource = new EventSource(url, { withCredentials: true })
      this.eventSource.addEventListener('unread', (e) => {
        try {
          const data = JSON.parse(e.data || '{}')
          this.unreadCount = data.unreadCount ?? this.unreadCount
        } catch (_) {
          // ignore parse error
        }
      })
      this.eventSource.onopen = () => {
        this.sseConnected = true
      }
      this.eventSource.onerror = () => {
        this.sseConnected = false
        this.fetchUnreadCount().catch(() => void 0)
      }
    },
    disconnectSSE() {
      if (this.eventSource) {
        this.eventSource.close()
        this.eventSource = null
      }
      this.sseConnected = false
    },
  },
})
