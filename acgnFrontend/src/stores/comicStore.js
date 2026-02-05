// src/stores/comicStore.js
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getComicList, getComicChapters, toAbsoluteUrl } from '@/api/comicApi.js'
import { getWeeklySchedule } from '@/api/scheduleApi.js'

export const useComicStore = defineStore('comic', () => {
    // State
    const comicList = ref([])
    const scheduleList = ref([])
    const myFollowList = ref([])
    const newRank = ref([])
    const hotRank = ref([])
    const isLoading = ref(false)

    // Getters (Helpers)
    const WEEK_MAP = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
    const FALLBACK_DAY = "最新更新"

    // Logic helpers (原组件内的函数移至此处)
    const inferScheduleDay = (item) => {
        if (item?.day) return item.day
        const rawDate = item?.publishTime || item?.releaseDate
        if (!rawDate) return FALLBACK_DAY
        const date = new Date(rawDate)
        return isNaN(date.getTime()) ? FALLBACK_DAY : (WEEK_MAP[date.getDay()] ?? FALLBACK_DAY)
    }

    // Actions
    async function fetchHomeData() {
        if (isLoading.value) return
        isLoading.value = true
        try {
            const [comicRes, weeklySchedule] = await Promise.all([
                getComicList({ page: 1, pageSize: 40 }),
                getWeeklySchedule({ type: 'comic' }).catch(() => []),
            ])
            const items = comicRes.items

            // 处理新作逻辑
            comicList.value = items.slice(0, 8).map(i => ({
                ...i,
                tag: i.status || "连载中",
                tagClass: i.statusCode === 2 ? "bg-blue-100 text-blue-600" : "bg-red-100 text-red-600",
            }))

            // 处理关注和榜单
            myFollowList.value = items.slice(0, 8)
            newRank.value = items.slice(0, 10)
            hotRank.value = [...items].reverse().slice(0, 10)

            const WEEKDAY_LABELS = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
            const scheduleSource = Array.isArray(weeklySchedule) && weeklySchedule.length
                ? weeklySchedule.map(item => ({
                    id: item.contentId || item.id,
                    title: item.title || "",
                    cover: toAbsoluteUrl(item.coverUrl || ""),
                    day: WEEKDAY_LABELS[item.weekday] || FALLBACK_DAY,
                }))
                : items.slice(0, 14).map(item => ({
                    ...item,
                    day: inferScheduleDay(item),
                }))

            const scheduleTasks = scheduleSource.map(async (item) => {
                let chapters = []
                try {
                    const res = await getComicChapters(item.id)
                    chapters = Array.isArray(res.items) ? res.items : []
                } catch (e) { /* ignore */ }

                return {
                    ...item,
                    latestChapters: chapters.sort((a, b) => (b.chapterNo || 0) - (a.chapterNo || 0)).slice(0, 4)
                }
            })

            scheduleList.value = await Promise.all(scheduleTasks)

        } catch (error) {
            console.error("数据加载失败", error)
        } finally {
            isLoading.value = false
        }
    }

    return {
        comicList,
        scheduleList,
        myFollowList,
        newRank,
        hotRank,
        isLoading,
        fetchHomeData
    }
})
