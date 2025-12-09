export interface HistoryRecord {
    historyId: number
    contentId: number
    contentType: number // 1视频（含跨类型视频内容） 2漫画 3小说 4游戏 5音乐 6番剧（视频形式）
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
