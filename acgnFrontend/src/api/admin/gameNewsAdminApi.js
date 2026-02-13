import { adminRequest } from '@/api/adminRequest'

export async function fetchGameNewsPage(params) {
  const resp = await adminRequest.get('/game/news', { params })
  return resp?.data || { records: [], total: 0, page: 1, size: 10 }
}

export async function fetchGameNewsDetail(id) {
  const resp = await adminRequest.get(`/game/news/${id}`)
  return resp?.data || {}
}

export function createGameNews(data) {
  return adminRequest.post('/game/news', data)
}

export function updateGameNews(id, data) {
  return adminRequest.put(`/game/news/${id}`, data)
}

export function updateGameNewsStatus(id, status) {
  return adminRequest.put(`/game/news/${id}/status`, null, { params: { status } })
}

export function deleteGameNews(id) {
  return adminRequest.delete(`/game/news/${id}`)
}
