import request from '@/api/request.js'

/**
 * 分页获取最近更新列表
 * @param {number} page
 * @param {number} pageSize
 */
export function getLatestUpdates(page = 1, pageSize = 20) {
  return request({
    url: '/portal/latest',
    method: 'get',
    params: { page, pageSize }
  })
}
