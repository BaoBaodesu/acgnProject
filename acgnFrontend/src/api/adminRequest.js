import axios from 'axios'
import { useAdminStore } from '@/stores/admin'

export const adminRequest = axios.create({
  baseURL: '/backend/admin',
  timeout: 15000,
  withCredentials: false,
})

adminRequest.interceptors.request.use((config) => {
  const adminStore = useAdminStore()
  const token = adminStore.token

  if (!token) {
    return Promise.reject(new Error('NO_ADMIN_TOKEN'))
  }
  config.headers = config.headers || {}
  config.headers.Authorization = `Bearer ${token}`
  return config
})

adminRequest.interceptors.response.use(
  (resp) => resp.data ?? resp,
  (error) => Promise.reject(error)
)
