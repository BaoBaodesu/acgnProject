import axios from 'axios'
import { getActivePinia } from 'pinia'
import { useAdminStore } from '@/stores/admin'
import { getToken } from '@/js/auth'

function getAdminToken() {
  try {
    if (getActivePinia()) {
      const store = useAdminStore()
      if (store.token) return store.token
    }
  } catch (_) {
    // Pinia 未就绪或 store 异常时忽略，退回本地存储
  }
  return localStorage.getItem('adminToken') || getToken() || ''
}

export const adminRequest = axios.create({
  baseURL: '/backend/admin',
  timeout: 15000,
  withCredentials: false,
})

adminRequest.interceptors.request.use((config) => {
  const token = getAdminToken()
  if (!token) {
    return Promise.reject(new Error('NO_ADMIN_TOKEN'))
  }
  config.headers = config.headers || {}
  config.headers.Authorization = `Bearer ${token}`
  return config
})

adminRequest.interceptors.response.use(
  (resp) => {
    const body = resp?.data ?? resp
    if (body && typeof body === 'object' && Object.prototype.hasOwnProperty.call(body, 'code')) {
      if (body.code !== 200) {
        // 业务失败时直接以响应体作为错误抛出，交由调用方统一提取 message
        return Promise.reject(body)
      }
      return body
    }
    return body
  },
  (error) => Promise.reject(error)
)
