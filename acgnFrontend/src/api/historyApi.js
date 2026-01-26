import request from '@/api/request'

const normalizeHistoryResponse = (resp) => {
    if (resp?.code != null) {
        const data = resp?.data ?? {}
        if (data && typeof data === 'object' && !Array.isArray(data)) {
            return { ...data, code: resp.code, message: resp.message }
        }
        return { code: resp.code, message: resp.message, data }
    }
    return resp?.data ?? resp
}

const CONTENT_TYPE_MAP = {
    anime: 1,
    video: 2,
    comic: 3,
    novel: 4,
    game: 5,
    music: 6,
}

const normalizeContentType = (v) => {
    if (v === null || v === undefined || v === '') return null
    if (typeof v === 'number') return v
    if (typeof v === 'string') {
        const s = v.trim()
        if (!s) return null
        if (/^\\d+$/.test(s)) return Number(s)
        return CONTENT_TYPE_MAP[s.toLowerCase()] ?? null
    }
    return null
}

export const fetchHistory = async (params) => {
    const safe = params ? { ...params } : {}
    if ('contentType' in safe) {
        safe.contentType = normalizeContentType(safe.contentType)
    }
    return normalizeHistoryResponse(await request.get('/history', { params: safe }))
}

export const getHistoryStatus = async () => normalizeHistoryResponse(await request.get('/history/status'))

export const clearHistory = async () => normalizeHistoryResponse(await request.delete('/history/clear'))

export const deleteHistoryItem = async (contentId, contentType) => normalizeHistoryResponse(await request.delete(`/history/${contentId}`, {
    params: {
        contentType: normalizeContentType(contentType),
    },
}))

export const pauseHistory = async () => normalizeHistoryResponse(await request.post('/history/pause'))

export const resumeHistory = async () => normalizeHistoryResponse(await request.post('/history/resume'))

export const recordHistory = async (payload) => {
    const safe = payload ? { ...payload } : {}
    safe.contentType = normalizeContentType(safe.contentType)
    return normalizeHistoryResponse(await request.post('/history/record', safe))
}

export default {
    fetchHistory,
    getHistoryStatus,
    clearHistory,
    deleteHistoryItem,
    pauseHistory,
    resumeHistory,
    recordHistory,
}
