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
  } catch (_) { /* Pinia 未就绪或 store 异常时忽略 */ }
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
    if (body && body.code !== undefined && body.code !== 200) {
      // #region agent log
      fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Debug-Session-Id': '835301',
        },
        body: JSON.stringify({
          sessionId: '835301',
          runId: 'pre-fix',
          hypothesisId: 'H6',
          location: 'adminRequest.js:response',
          message: 'adminRequest business error',
          data: {
            url: resp?.config?.url,
            method: resp?.config?.method,
            status: resp?.status,
            code: body.code,
            message: body.message,
          },
          timestamp: Date.now(),
        }),
      }).catch(() => {})
      // #endregion
      return Promise.reject(body)
    }
    // #region agent log
    fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Debug-Session-Id': '835301',
      },
      body: JSON.stringify({
        sessionId: '835301',
        runId: 'pre-fix',
        hypothesisId: 'H6',
        location: 'adminRequest.js:response',
        message: 'adminRequest success',
        data: {
          url: resp?.config?.url,
          method: resp?.config?.method,
          status: resp?.status,
          code: body?.code,
        },
        timestamp: Date.now(),
      }),
    }).catch(() => {})
    // #endregion
    return body
  },
  (error) => Promise.reject(error)
)
