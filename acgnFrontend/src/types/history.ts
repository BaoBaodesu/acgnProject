export interface HistoryRecord {
    historyId: number
    contentId: number
    contentType: number // 1番剧 2视频 3漫画 4小说 5游戏 6音乐
    title: string
    coverUrl?: string
    lastViewedAt: string
    progressValue?: number
    media?: string
    episodeId?: number
    episodeNo?: number
    episodeTitle?: string
    chapterId?: number
    chapterIndex?: number
    chapterTitle?: string
    pageNo?: number
    totalPages?: number
}

export interface HistoryGroup {
    date: string
    displayLabel: string
    items: HistoryRecord[]
}

export interface HistoryResponse {
    groups: HistoryGroup[]
    page: number
    size: number
    hasMore: boolean
    total: number
}
