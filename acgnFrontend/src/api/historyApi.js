import request from '@/api/request'
import { toIdString } from '@/js/id'

const unwrap = (resp) => resp?.data ?? resp

export const fetchHistory = async (params) => unwrap(await request.get('/history', { params }))

export const getHistoryStatus = async () => unwrap(await request.get('/history/status'))

export const clearHistory = async () => request.delete('/history/clear')

export const deleteHistoryItem = async (historyId) => request.delete(`/history/${toIdString(historyId)}`)

export const pauseHistory = async () => request.post('/history/pause')

export const resumeHistory = async () => request.post('/history/resume')

export const recordHistory = async (payload) => request.post('/history/record', payload)

export default {
    fetchHistory,
    getHistoryStatus,
    clearHistory,
    deleteHistoryItem,
    pauseHistory,
    resumeHistory,
    recordHistory,
}
