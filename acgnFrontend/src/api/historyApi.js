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

export const fetchHistory = async (params) => normalizeHistoryResponse(await request.get('/history', { params }))

export const getHistoryStatus = async () => normalizeHistoryResponse(await request.get('/history/status'))

export const clearHistory = async () => normalizeHistoryResponse(await request.delete('/history/clear'))

export const deleteHistoryItem = async (historyId) => normalizeHistoryResponse(await request.delete(`/history/${historyId}`))

export const pauseHistory = async () => normalizeHistoryResponse(await request.post('/history/pause'))

export const resumeHistory = async () => normalizeHistoryResponse(await request.post('/history/resume'))

export const recordHistory = async (payload) => normalizeHistoryResponse(await request.post('/history/record', payload))

export default {
    fetchHistory,
    getHistoryStatus,
    clearHistory,
    deleteHistoryItem,
    pauseHistory,
    resumeHistory,
    recordHistory,
}
