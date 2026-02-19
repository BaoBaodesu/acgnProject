import request from '@/utils/request'

export function fetchGameNewsPage(params) {
  return request.get('/portal/game/news', { params })
}

export function fetchGameNewsDetail(id) {
  return request.get(`/portal/game/news/${id}`)
}
