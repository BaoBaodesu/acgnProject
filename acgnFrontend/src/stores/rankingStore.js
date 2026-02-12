import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { fetchRankings } from '@/api/rankingApi'

export const useRankingStore = defineStore('ranking', () => {
    const CACHE_TTL_MS = 60 * 1000
    const cache = ref({}) // key: type|period|metric|limit -> { data, ts }
    const loading = ref(false)
    const error = ref(null)

    const currentType = ref('all')
    const currentPeriod = ref('7d')
    const currentMetric = ref('score')
    const currentLimit = ref(100)

    const currentData = computed(() => {
        const key = `${currentType.value}|${currentPeriod.value}|${currentMetric.value}|${currentLimit.value}`
        const entry = cache.value[key]
        if (!entry) return null
        if (Date.now() - entry.ts > CACHE_TTL_MS) return null
        return entry.data
    })

    const fetchData = async (params) => {
        const { type, period, metric, limit } = params
        const key = `${type}|${period}|${metric}|${limit}`

        const entry = cache.value[key]
        if (entry && (Date.now() - entry.ts <= CACHE_TTL_MS)) {
            return entry.data
        }

        loading.value = true
        error.value = null

        try {
            const data = await fetchRankings({ type, period, metric, limit })
            cache.value[key] = { data, ts: Date.now() }
            return data
        } catch (err) {
            error.value = err.message || '加载失败'
            throw err
        } finally {
            loading.value = false
        }
    }

    const loadCurrent = async () => {
        return await fetchData({
            type: currentType.value,
            period: currentPeriod.value,
            metric: currentMetric.value,
            limit: currentLimit.value
        })
    }

    const setType = (type) => {
        currentType.value = type
    }

    const setPeriod = (period) => {
        currentPeriod.value = period
    }

    const setMetric = (metric) => {
        currentMetric.value = metric
    }

    return {
        cache,
        loading,
        error,
        currentType,
        currentPeriod,
        currentMetric,
        currentLimit,
        currentData,
        fetchData,
        loadCurrent,
        setType,
        setPeriod,
        setMetric
    }
})
