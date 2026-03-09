import request from '@/api/request.js'

/**
 * 获取当前用户的今日推荐偏好（每类型最小数量）
 * 未登录时后端可能返回默认值
 */
export function getRecommendSetting() {
  return request({
    url: '/user/recommend-setting',
    method: 'get'
  })
}

/**
 * 保存当前用户的今日推荐偏好
 * @param {Object} config - { animeMin, comicMin, novelMin, gameMin } 各 0-8，默认 2
 */
export function putRecommendSetting(config) {
  return request({
    url: '/user/recommend-setting',
    method: 'put',
    data: config
  })
}
