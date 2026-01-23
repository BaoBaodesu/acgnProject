import request, { BASE_URL } from "@/api/request.js"

const unwrap = (res) => {
    if (res && typeof res === "object" && "code" in res) {
        if (res.code !== 200) throw new Error(res.message || "服务器返回异常")
        return res.data
    }
    return res
}

const STATUS_CODE_MAP = {
    ONGOING: 0,
    FINISHED: 1,
    OFFLINE: 2,
    ongoing: 0,
    finished: 1,
    offline: 2,
}

const STATUS_LABEL_MAP = {
    0: "连载",
    1: "完结",
    2: "下架",
}

const STATUS_ADMIN_MAP = {
    0: "ONGOING",
    1: "FINISHED",
    2: "OFFLINE",
}

const STATUS_KEY_MAP = {
    0: "ongoing",
    1: "finished",
    2: "offline",
}

const normalizeStatus = (status) => {
    if (typeof status === "number") return status
    if (!status) return undefined
    return STATUS_CODE_MAP[status] ?? undefined
}

const splitValues = (value) => {
    if (!value) return []
    if (Array.isArray(value)) return value
    return String(value)
        .split(",")
        .map((item) => item.trim())
        .filter(Boolean)
}

export const toAbsoluteUrl = (url) => {
    if (!url) return ""
    if (/^https?:/i.test(url)) return url
    const normalized = url.startsWith("/") ? url : `/${url}`
    return `${BASE_URL}${normalized}`
}

export async function getNovelPage(params = {}) {
    const {
        page = 1,
        pageSize = 10,
        keyword,
        status,
        category,
        sortBy,
        minWords,
        maxWords,
    } = params
    const res = await request.get("/novels", {
        params: {
            pageNum: page,
            pageSize,
            keyword,
            status: normalizeStatus(status),
            category,
            sortBy,
            minWords,
            maxWords,
        },
    })
    const body = unwrap(res)
    const records = Array.isArray(body?.records) ? body.records
        : Array.isArray(body?.items) ? body.items
            : Array.isArray(body) ? body
                : []
    const items = records.map(record => ({
        id: record.id ?? record.novelId,
        novelId: record.id ?? record.novelId,
        title: record.title ?? record.name ?? "",
        author: record.author ?? "",
        coverUrl: record.coverUrl ?? "",
        cover: toAbsoluteUrl(record.coverUrl),
        status: record.status ?? null,
        statusLabel: STATUS_LABEL_MAP[record.status] || "",
        statusAdmin: STATUS_ADMIN_MAP[record.status] || "",
        statusKey: STATUS_KEY_MAP[record.status] || "",
        categories: splitValues(record.categories || record.categoryList || record.category),
        tags: splitValues(record.tags || record.tagList),
        totalChapters: record.totalChapters ?? record.chapterCount ?? 0,
        totalWords: record.totalWords ?? record.wordCount ?? 0,
        wordCount: record.wordCount ?? record.totalWords ?? 0,
        latestChapter: record.latestChapterTitle ?? record.latestChapter ?? record.lastChapterTitle ?? "",
        latestUpdateTime: record.latestUpdateTime ?? record.updateTime ?? record.lastUpdateTime ?? null,
        updateTime: record.updateTime ?? record.latestUpdateTime ?? null,
        createTime: record.createTime ?? null,
        description: record.description ?? "",
        popularity: record.viewCount ?? record.popularity ?? 0,
        favoriteCount: record.collectCount ?? record.favoriteCount ?? 0,
        raw: record,
    }))
    return {
        items,
        total: body?.total ?? res?.total ?? items.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export function saveNovel(payload) {
    return request.post("/novels", {
        ...payload,
        status: normalizeStatus(payload?.status),
    })
}

export function updateNovel(novelId, payload) {
    return request.put(`/novels/${novelId}`, {
        ...payload,
        status: normalizeStatus(payload?.status),
    })
}

export function deleteNovel(novelId) {
    return request.delete(`/novels/${novelId}`)
}

export async function getNovelChapters(novelId) {
    if (!novelId) throw new Error("缺少小说ID")
    const res = await request.get(`/novels/${novelId}/chapters`)
    const body = unwrap(res)
    const records = Array.isArray(body?.records) ? body.records
        : Array.isArray(body?.items) ? body.items
            : Array.isArray(body) ? body
                : []
    const items = records.map((item, idx) => ({
        id: item.id ?? item.chapterId ?? idx,
        chapterId: item.id ?? item.chapterId ?? idx,
        title: item.title ?? item.name ?? `第${idx + 1}章`,
        orderNo: item.orderNo ?? item.chapterNo ?? item.chapterIndex ?? idx + 1,
        chapterIndex: item.chapterIndex ?? item.orderNo ?? item.chapterNo ?? idx + 1,
        isVip: item.isVip ?? item.vip ?? false,
        wordCount: item.wordCount ?? item.words ?? 0,
        publishTime: item.publishTime ?? item.releaseTime ?? item.createTime ?? null,
        raw: item,
    }))
    return { items }
}

export function updateChapter(novelId, chapterId, payload) {
    if (!novelId) throw new Error("缺少小说ID")
    if (chapterId) {
        return request.put(`/novels/${novelId}/chapters/${chapterId}`, payload)
    }
    return request.post(`/novels/${novelId}/chapters`, payload)
}

export function reorderChapters(novelId, orderedChapterIds = []) {
    if (!novelId) throw new Error("缺少小说ID")
    return request.post(`/novels/${novelId}/chapters/reorder`, {
        orderedChapterIds,
    })
}

export async function importNovelChapters(novelId, payload = {}) {
    if (!novelId) throw new Error("缺少小说ID")
    const {
        file,
        encoding,
        strategy,
        regex,
        mode,
        startIndex,
        isVip,
    } = payload
    const formData = new FormData()
    if (file) formData.append("file", file)
    if (encoding) formData.append("encoding", encoding)
    if (strategy) formData.append("strategy", strategy)
    if (regex) formData.append("regex", regex)
    if (mode) formData.append("mode", mode)
    if (startIndex != null) formData.append("startIndex", startIndex)
    if (typeof isVip === "boolean") formData.append("isVip", isVip)
    return request.post(`/novels/${novelId}/chapters/import`, formData, {
        headers: { "Content-Type": "multipart/form-data" },
    })
}

export async function getNovelDetail(novelId) {
    if (!novelId) throw new Error("缺少小说ID")
    const res = await request.get(`/novels/${novelId}`)
    const body = unwrap(res)
    if (!body) return null
    return {
        id: body.id ?? body.novelId ?? novelId,
        title: body.title ?? "",
        author: body.author ?? "",
        coverUrl: body.coverUrl ?? "",
        cover: toAbsoluteUrl(body.coverUrl),
        status: body.status ?? null,
        statusLabel: STATUS_LABEL_MAP[body.status] || "",
        statusKey: STATUS_KEY_MAP[body.status] || "",
        statusAdmin: STATUS_ADMIN_MAP[body.status] || "",
        categories: splitValues(body.categories || body.categoryList || body.category),
        tags: splitValues(body.tags || body.tagList),
        wordCount: body.wordCount ?? 0,
        totalChapters: body.totalChapters ?? 0,
        latestChapter: body.latestChapterTitle ?? "",
        latestUpdateTime: body.latestUpdateTime ?? body.updateTime ?? null,
        updateTime: body.updateTime ?? body.latestUpdateTime ?? null,
        description: body.description ?? "",
        popularity: body.viewCount ?? 0,
        favoriteCount: body.collectCount ?? 0,
        raw: body,
    }
}

export async function getNovelChapterDetail(novelId, chapterId) {
    if (!novelId) throw new Error("缺少小说ID")
    if (!chapterId) throw new Error("缺少章节ID")
    const res = await request.get(`/novels/${novelId}/chapters/${chapterId}`)
    const body = unwrap(res)
    if (!body) return null
    return {
        id: body.id ?? chapterId,
        chapterId: body.id ?? chapterId,
        title: body.title ?? "",
        chapterIndex: body.chapterIndex ?? body.orderNo ?? 1,
        isVip: body.isVip ?? false,
        wordCount: body.wordCount ?? 0,
        publishTime: body.publishTime ?? null,
        contentText: body.contentText ?? "",
        raw: body,
    }
}

export default {
    getNovelPage,
    saveNovel,
    updateNovel,
    deleteNovel,
    getNovelChapters,
    updateChapter,
    reorderChapters,
    importNovelChapters,
    getNovelDetail,
    getNovelChapterDetail,
}
