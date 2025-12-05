export type GameLayout = 'grid' | 'list'

export interface GamePlatform {
    code: string
    name: string
}

export interface GameStats {
    views?: number
    favorites?: number
    comments?: number
}

export interface GameBrief {
    id: number
    title: string
    coverUrl: string
    releaseDate?: string
    platforms?: GamePlatform[]
    tags?: string[]
    stats?: GameStats
    statusLabel?: string
}

export interface GameBanner {
    imageUrl: string
    title: string
    subtitle?: string
    link?: string
}

export interface GameNewsItem {
    id: number
    title: string
    summary?: string
    publishDate?: string
    category?: string
    source?: string
    coverUrl?: string
    gameTitle?: string
    viewCount?: number
}

export interface PatchModItem {
    id: number
    title: string
    gameTitle: string
    type: string
    version?: string
    platform?: string
    updatedAt?: string
    description?: string
    url: string
}

export interface PaginationResult<T> {
    list: T[]
    page: number
    size: number
    total: number
}

export type GameStatus = 'not-started' | 'playing' | 'completed' | 'backlog'