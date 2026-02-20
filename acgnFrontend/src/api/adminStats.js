import request from '@/utils/request'

export function getContentStats(contentId) {
  return request({ method: 'get', url: `/admin/stats/${contentId}` })
}

export function getSubItemStats(contentId, contentType) {
  return request({
    method: 'get',
    url: `/admin/stats/${contentId}/sub-items`,
    params: { contentType },
  })
}

export function getSubItemTrend(contentId, contentType, days = 7) {
  return request({
    method: 'get',
    url: `/admin/stats/${contentId}/sub-items/trend`,
    params: { contentType, days },
  })
}
