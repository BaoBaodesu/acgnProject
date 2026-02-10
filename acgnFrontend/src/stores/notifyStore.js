import { defineStore } from 'pinia'
import { fetchNotifyList, fetchUnreadCount } from '@/api/notify'

export const useNotifyStore = defineStore('notify', {
  state: () => ({
    unreadCount: 0,
    inboxItems: [],
  }),
  actions: {
    async fetchUnreadCount() {
      const res = await fetchUnreadCount()
      this.unreadCount = res?.data ?? 0
      return this.unreadCount
    },
    async fetchInbox({ page = 1, size = 20, category } = {}) {
      const res = await fetchNotifyList({ page, size, category })
      const items = res?.data?.items || res?.data || []
      this.inboxItems = items
      return items
    },
  },
})
