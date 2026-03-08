import { defineStore } from 'pinia'
import { fetchAdminAuthProfile } from '@/api/adminAuthApi'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('adminToken') || '',
    roles: [],
    permissions: [],
    scopes: [],
    profileLoaded: false,
  }),
  getters: {
    isSuperAdmin(state) {
      return state.roles.includes('ROLE_SUPER_ADMIN')
    },
  },
  actions: {
    setToken(token) {
      const nextToken = token || ''
      // token 变更后需要强制刷新权限画像，避免沿用旧会话缓存
      if (this.token && nextToken && this.token !== nextToken) {
        this.clearProfile()
      }
      this.token = nextToken
      if (nextToken) {
        localStorage.setItem('adminToken', nextToken)
      } else {
        localStorage.removeItem('adminToken')
        this.clearProfile()
      }
    },
    setProfile(payload) {
      const roles = Array.isArray(payload?.roles) ? payload.roles : []
      const permissions = Array.isArray(payload?.permissions) ? payload.permissions : []
      const scopes = Array.isArray(payload?.scopes) ? payload.scopes : []
      this.roles = roles.map(String)
      this.permissions = permissions.map(String)
      this.scopes = scopes.map(String)
      this.profileLoaded = true
    },
    async loadProfile(force = false) {
      if (!force && this.profileLoaded) {
        return
      }
      const res = await fetchAdminAuthProfile()
      this.setProfile(res?.data || {})
    },
    hasPermission(permission) {
      return this.permissions.includes(permission)
    },
    clearProfile() {
      this.roles = []
      this.permissions = []
      this.scopes = []
      this.profileLoaded = false
    },
    clearToken() {
      this.setToken('')
    },
  },
})
