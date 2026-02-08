import { defineStore } from 'pinia'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('adminToken') || '',
  }),
  actions: {
    setToken(token) {
      this.token = token || ''
      if (token) {
        localStorage.setItem('adminToken', token)
      } else {
        localStorage.removeItem('adminToken')
      }
    },
    clearToken() {
      this.setToken('')
    },
  },
})
