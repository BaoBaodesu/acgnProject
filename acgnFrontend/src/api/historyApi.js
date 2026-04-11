import request, { BASE_URL } from '@/api/request'
import { getActivePinia } from 'pinia'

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

const toAbsoluteUrl = (url) => {
    if (!url) return ''
    if (/^https?:\/\//i.test(url)) return url
    return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`
}

const resolveHistoryCover = (record) => {
    if (!record || typeof record !== 'object') return ''
    const raw =
        record.coverUrl ||
        record.cover ||
        record.cover_path ||
        record.coverPath ||
        record.image ||
        record.pic ||
        record.poster ||
        record.thumb ||
        ''
    return toAbsoluteUrl(raw)
}

const normalizeHistoryGroups = (groups = []) =>
    groups.map(group => ({
        ...group,
        items: Array.isArray(group.items)
            ? group.items.map(item => ({
                ...item,
                coverUrl: resolveHistoryCover(item) || item.coverUrl || '',
            }))
            : [],
    }))

const HISTORY_PREF_KEY = 'history:paused'
let historyPrefSynced = false

const syncHistoryPreference = (paused) => {
    if (typeof window === 'undefined') return
    window.localStorage.setItem(HISTORY_PREF_KEY, paused ? 'true' : 'false')
}

const CONTENT_TYPE_MAP = {
    video: 1,
    anime: 1,
    comic: 3,
    novel: 4,
    game: 5,
    music: 7,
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
    const resp = normalizeHistoryResponse(await request.get('/history', { params: safe }))
    const payload = resp?.data ?? resp
    if (payload?.groups) {
        const normalized = normalizeHistoryGroups(payload.groups)
        if (resp?.data) {
            return { ...resp, data: { ...payload, groups: normalized } }
        }
        return { ...payload, groups: normalized }
    }
    return resp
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

const shouldSkipRecord = async () => {
    if (typeof window === 'undefined') return false
    if (window.localStorage.getItem(HISTORY_PREF_KEY) === 'true') return true
    try {
        const pinia = getActivePinia()
        if (pinia) {
            const { useUserSettingsStore } = await import('@/stores/useUserSettingsStore')
            const store = useUserSettingsStore(pinia)
            if (store.recordViewHistory === false) return true
        }
    } catch (e) {
        // ignore
    }
    return false
}

export const recordHistory = async (payload) => {
    if (await shouldSkipRecord()) {
        return Promise.resolve(normalizeHistoryResponse({ data: null }))
    }
    const safe = payload ? { ...payload } : {}
    safe.contentType = normalizeContentType(safe.contentType)
    if (!historyPrefSynced && typeof window !== 'undefined') {
        const stored = window.localStorage.getItem(HISTORY_PREF_KEY)
        if (stored === null) {
            try {
                const status = await getHistoryStatus()
                if (status?.paused != null) {
                    syncHistoryPreference(!!status.paused)
                }
            } catch (error) {
                // ignore preference sync errors
            } finally {
                historyPrefSynced = true
            }
        } else {
            historyPrefSynced = true
        }
    }
    if (await shouldSkipRecord()) {
        return Promise.resolve(normalizeHistoryResponse({ data: null }))
    }
    return normalizeHistoryResponse(await request.post('/history/record', safe, { authMode: 'optional' }))
}

export const setHistoryPreference = (paused) => {
    historyPrefSynced = true
    syncHistoryPreference(paused)
}

export default {
    fetchHistory,
    getHistoryStatus,
    clearHistory,
    deleteHistoryItem,
    pauseHistory,
    resumeHistory,
    recordHistory,
    setHistoryPreference,
}
