import request from '@/api/request'

/**
 * 用户端新闻分页
 * params: { page, size, keyword }
 */
export async function fetchGameNewsPage(params) {
  const resp = await request.get('/portal/game/news', { params })
  const body = resp?.data ?? resp ?? {}
  return body?.data ?? body
}

/**
 * 用户端新闻详情
 */
export function fetchGameNewsDetail(id) {
  return request.get(`/portal/game/news/${id}`)
}

/**
 * 首页 TopN，limit 最大 20
 */
export function fetchGameNewsTopN(limit = 5) {
  return request.get('/portal/game/news/top', { params: { limit } })
}
