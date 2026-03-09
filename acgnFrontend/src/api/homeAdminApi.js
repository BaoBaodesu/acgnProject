import request from '@/api/request.js'
import { adminRequest } from '@/api/adminRequest.js'

export function getHomeConfig() {
  return adminRequest({
    url: '/home/config',
    method: 'get'
  })
}

export function getDraftConfig() {
  return adminRequest({
    url: '/home/config',
    method: 'get'
  })
}

export function saveHomeConfig(data) {
  return adminRequest({
    url: '/home/config',
    method: 'put',
    data
  })
}

export function publishHomeConfig(data) {
  return adminRequest({
    url: '/home/publish',
    method: 'post',
    data
  })
}

export function getConfigHistory(page = 1, pageSize = 10) {
  return adminRequest({
    url: '/home/config/history',
    method: 'get',
    params: { page, pageSize }
  })
}

export function rollbackConfig(historyId) {
  return adminRequest({
    url: `/home/config/rollback/${historyId}`,
    method: 'post'
  })
}

export function searchHomeContent(params) {
  return adminRequest({
    url: '/home/content/search',
    method: 'get',
    params
  })
}

export function refreshSectionCache(sectionKey) {
  return adminRequest({
    url: `/home/cache/refresh/${sectionKey}`,
    method: 'post'
  })
}

export function refreshAllCache() {
  return adminRequest({
    url: '/home/cache/refresh-all',
    method: 'post'
  })
}

export function toggleHomeSectionItem(data) {
  const { sectionKey, contentId, configId, enabled } = data
  return adminRequest({
    url: `/home/section/${sectionKey}/item/${contentId}/toggle`,
    method: 'post',
    params: { configId, enabled }
  })
}

/**
 * 获取门户首页数据
 * @param {Object} [params] - 可选，今日推荐每类型最小数量 { animeMin, comicMin, novelMin, gameMin }
 */
export function getHomeData(params) {
  return request({
    url: '/portal/home',
    method: 'get',
    params: params || {}
  })
}
