import request from '@/api/request.js'

export async function listTags() {
  const res = await request.get('/tag')
  return Array.isArray(res?.data) ? res.data : res
}

/**
 * 按内容类型列出已关联的标签，用于用户端筛选。
 * contentType 参考后端 ContentType，轻小说为 4。
 */
export async function listTagsByContentType(contentType) {
  const res = await request.get('/tag/list', {
    params: { contentType },
  })
  const data = res?.data ?? res ?? []
  return Array.isArray(data) ? data : []
}

export function createTag(payload) {
  return request.post('/tag', payload)
}

export function updateTag(id, payload) {
  return request.put(`/tag/${id}`, payload)
}

export function deleteTag(id) {
  return request.delete(`/tag/${id}`)
}
