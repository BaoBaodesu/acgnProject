import { adminRequest } from '@/api/adminRequest'

export async function fetchGameNewsPage(params) {
  const resp = await adminRequest.get('/game/news', { params })
  const body = resp?.data || resp || {}
  return body?.data ?? body
}

export async function fetchGameNewsDetail(id) {
  const resp = await adminRequest.get(`/game/news/${id}`)
  const body = resp?.data || resp || {}
  return body?.data ?? body
}

export function createGameNews(data) {
  return adminRequest.post('/game/news', data)
}

export function updateGameNews(id, data) {
  return adminRequest.put(`/game/news/${id}`, data)
}

export function updateGameNewsContent(id, data) {
  return adminRequest.put(`/game/news/${id}/content`, data)
}

export function updateGameNewsStatus(id, status) {
  return adminRequest.put(`/game/news/${id}/status`, null, { params: { status } })
}

export function deleteGameNews(id) {
  return adminRequest.delete(`/game/news/${id}`)
}
