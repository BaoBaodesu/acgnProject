import request from '@/api/request.js'

export async function listTags() {
    const res = await request.get('/tag')
    return Array.isArray(res?.data) ? res.data : res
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
