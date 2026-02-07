import request from '@/api/request.js'

export function getHomeConfig() {
  return request({
    url: '/admin/home/config',
    method: 'get'
  })
}

export function getDraftConfig() {
  return request({
    url: '/admin/home/config',
    method: 'get'
  })
}

export function saveHomeConfig(data) {
  return request({
    url: '/admin/home/config',
    method: 'put',
    data
  })
}

export function publishHomeConfig(data) {
  return request({
    url: '/admin/home/publish',
    method: 'post',
    data
  })
}

export function getConfigHistory(page = 1, pageSize = 10) {
  return request({
    url: '/admin/home/config/history',
    method: 'get',
    params: { page, pageSize }
  })
}

export function rollbackConfig(historyId) {
  return request({
    url: `/admin/home/config/rollback/${historyId}`,
    method: 'post'
  })
}

export function searchHomeContent(params) {
  return request({
    url: '/admin/home/content/search',
    method: 'get',
    params
  })
}

export function refreshSectionCache(sectionKey) {
  return request({
    url: `/admin/home/cache/refresh/${sectionKey}`,
    method: 'post'
  })
}

export function refreshAllCache() {
  return request({
    url: '/admin/home/cache/refresh-all',
    method: 'post'
  })
}

export function getHomeData() {
  return request({
    url: '/portal/home',
    method: 'get'
  })
}
