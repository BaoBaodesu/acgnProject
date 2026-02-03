import request, { BASE_URL } from "@/api/request.js"

const unwrap = (res) => {
    if (res && typeof res === "object" && "code" in res) {
        if (res.code !== 200) throw new Error(res.message || "服务器返回异常")
        return res.data
    }
    return res
}

const statusLabelMap = new Map([
    [0, "草稿"],
    [1, "连载中"],
    [2, "已完结"],
    [3, "已下架"],
])

export const toAbsoluteUrl = (url) => {
    if (!url) return ""
    if (/^https?:/i.test(url)) return url
    const normalized = url.startsWith("/") ? url : `/${url}`
    return `${BASE_URL}${normalized}`
}

const formatDate = (val) => {
    if (!val) return ""
    if (typeof val === "string") return val
    if (typeof val === "object" && "year" in val) {
        const { year, monthValue, dayOfMonth } = val
        return [year, monthValue?.toString().padStart(2, "0"), dayOfMonth?.toString().padStart(2, "0")]
            .filter(Boolean).join("-")
    }
    try {
        const date = new Date(val)
        if (!Number.isFinite(date.getTime())) return ""
        const m = (date.getMonth() + 1).toString().padStart(2, "0")
        const d = date.getDate().toString().padStart(2, "0")
        return `${date.getFullYear()}-${m}-${d}`
    } catch {
        return ""
    }
}

const normalizeTags = (...sources) => {
    const result = []
    const seen = new Set()
    const push = (value) => {
        const text = String(value ?? "").trim()
        if (!text || seen.has(text)) return
        seen.add(text)
        result.push(text)
    }
    const handle = (input) => {
        if (!input) return
        if (Array.isArray(input)) {
            input.forEach(item => {
                if (item == null) return
                if (typeof item === "string" || typeof item === "number") {
                    push(item)
                } else if (typeof item === "object") {
                    push(item.name ?? item.tagName ?? item.label ?? item.id ?? item.tagId ?? "")
                }
            })
            return
        }
        if (typeof input === "string") {
            String(input)
                .split(/[,，/\\s]+/)
                .map(item => item.trim())
                .filter(Boolean)
                .forEach(push)
            return
        }
        if (typeof input === "number") {
            push(input)
            return
        }
        if (typeof input === "object") {
            push(input.name ?? input.tagName ?? input.label ?? input.id ?? input.tagId ?? "")
        }
    }
    sources.forEach(handle)
    return result
}

export async function getComicList(params = {}) {
    const {
        page = 1,
        pageSize = 10,
        keyword,
        status,
        sourceType,
        seriesType,
    } = params
    const res = await request.get("/comics", {
        params: {
            pageNum: page,
            pageSize,
            keyword,
            status,
            sourceType,
            seriesType,
        },
    })
    const body = unwrap(res)
    const records = Array.isArray(body?.records) ? body.records
        : Array.isArray(body?.items) ? body.items
            : Array.isArray(body) ? body
                : []
    const items = records.map(record => ({
        id: record.comicId ?? record.id,
        comicId: record.comicId ?? record.id,
        title: record.title ?? "",
        coverUrl: record.coverUrl ?? "",
        cover: toAbsoluteUrl(record.coverUrl),
        status: record.status ?? null,
        sourceType: record.sourceType ?? null,
        seriesType: record.seriesType ?? null,
        totalChapters: record.totalChapters ?? 0,
        readingMode: record.readingMode ?? null,
        pageTurnDirection: record.pageTurnDirection ?? null,
        pageDisplayMode: record.pageDisplayMode ?? record.page_display_mode ?? "SINGLE",
        readingDirection: record.readingDirection ?? null,
        uploadTime: record.uploadTime ?? null,
        raw: record,
    }))
    return {
        items,
        total: body?.total ?? res?.total ?? items.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export async function getComicDetail(comicId) {
    if (!comicId) throw new Error("缺少漫画ID")
    const res = await request.get(`/comics/${comicId}`)
    const data = unwrap(res) ?? {}
    const chapters = Array.isArray(data?.chapters) ? data.chapters : []
    const tags = normalizeTags(
        data?.tags,
        data?.tagList,
        data?.tagObjects,
        data?.tagNames,
        data?.tagText,
    )
    const tagList = Array.isArray(data?.tagList)
        ? data.tagList
        : Array.isArray(data?.tagObjects)
            ? data.tagObjects
            : []
    const summary = data?.summary ?? data?.description ?? data?.brief ?? data?.intro ?? ""
    const author = data?.author ?? data?.writer ?? data?.artist ?? data?.mainAuthor ?? ""
    const publishDate = formatDate(data?.publishDate ?? data?.releaseDate ?? data?.publishTime ?? data?.uploadTime ?? data?.updateTime)
    const region = data?.region ?? data?.origin ?? data?.language ?? ""
    const score = data?.score ?? data?.rating ?? data?.rank ?? null
    return {
        id: data.comicId ?? data.id ?? comicId,
        comicId: data.comicId ?? data.id ?? comicId,
        title: data.title ?? "",
        coverUrl: data.coverUrl ?? "",
        cover: toAbsoluteUrl(data.coverUrl),
        status: data.status ?? null,
        statusText: statusLabelMap.get(data.status ?? -1) || "",
        sourceType: data.sourceType ?? null,
        seriesType: data.seriesType ?? null,
        totalChapters: data.totalChapters ?? 0,
        readingMode: data.readingMode ?? null,
        pageTurnDirection: data.pageTurnDirection ?? null,
        pageDisplayMode: data.pageDisplayMode ?? data.page_display_mode ?? "SINGLE",
        readingDirection: data.readingDirection ?? null,
        uploadTime: formatDate(data.uploadTime),
        updateTime: formatDate(data.updateTime),
        author,
        publishDate,
        region,
        summary,
        tags,
        tagList,
        score,
        staff: Array.isArray(data.staff) ? data.staff : [],
        chapters: chapters.map(item => ({
            id: item.chapterId ?? item.id,
            chapterId: item.chapterId ?? item.id,
            chapterNo: item.chapterNo ?? null,
            title: item.title ?? "",
            status: item.status ?? null,
            pageCount: item.pageCount ?? 0,
            publishTime: item.publishTime ?? null,
            raw: item,
        })),
        raw: data,
    }
}

export async function getRelatedComics(comicId, limit = 8) {
    if (!comicId) throw new Error("缺少漫画ID")
    try {
        const { items } = await getComicList({ page: 1, pageSize: Math.max(limit, 8) })
        const candidates = items.slice(0, limit)
        if (!candidates.length) return []

        const details = await Promise.all(
            candidates.map(item => getComicDetail(item.id ?? item.comicId).catch(() => null)),
        )

        return candidates.map((item, index) => {
            const detail = details[index]
            return {
                ...item,
                ...(detail || {}),
                id: detail?.id ?? item.id,
                comicId: detail?.comicId ?? item.comicId,
                title: detail?.title || item.title || "",
                cover: detail?.cover || item.cover || toAbsoluteUrl(item.coverUrl),
                summary: detail?.summary || item.summary || "",
                publishDate: detail?.publishDate || item.publishDate || item.uploadTime || "",
                score: detail?.score ?? item.score ?? null,
                tags: detail?.tags || item.tags || [],
            }
        })
    } catch (error) {
        console.warn("获取相关漫画失败，使用空列表", error)
        return []
    }
}

export function createComic(payload) {
    return request.post("/comics", payload)
}

export function updateComic(comicId, payload) {
    return request.put(`/comics/${comicId}`, payload)
}

export function deleteComic(comicId) {
    return request.delete(`/comics/${comicId}`)
}

export async function getComicChapters(comicId, params = {}) {
    if (!comicId) throw new Error("缺少漫画ID")
    const {
        page = 1,
        pageSize = 100,
        status,
    } = params
    const res = await request.get(`/comics/${comicId}/chapters`, {
        params: {
            pageNum: page,
            pageSize,
            status,
        },
    })
    const body = unwrap(res)
    const records = Array.isArray(body?.records) ? body.records
        : Array.isArray(body?.items) ? body.items
            : Array.isArray(body) ? body
                : []
    const items = records.map(record => ({
        id: record.chapterId ?? record.id,
        chapterId: record.chapterId ?? record.id,
        chapterNo: record.chapterNo ?? null,
        title: record.title ?? "",
        status: record.status ?? null,
        pageCount: record.pageCount ?? 0,
        publishTime: record.publishTime ?? null,
        createTime: record.createTime ?? null,
        updateTime: record.updateTime ?? null,
        raw: record,
    }))
    return {
        items,
        total: body?.total ?? res?.total ?? items.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export function createComicChapter(comicId, payload) {
    return request.post(`/comics/${comicId}/chapters`, payload)
}

export function updateComicChapter(comicId, chapterId, payload) {
    return request.put(`/comics/${comicId}/chapters/${chapterId}`, payload)
}

export function deleteComicChapter(comicId, chapterId) {
    return request.delete(`/comics/${comicId}/chapters/${chapterId}`)
}

export function reorderComicChapters(comicId, orderedChapterIds = []) {
    return request.post(`/comics/${comicId}/chapters/reorder`, {
        orderedChapterIds,
    })
}

export async function getChapterPages(comicId, chapterId) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    const res = await request.get(`/comics/${comicId}/chapters/${chapterId}/pages`)
    const body = unwrap(res)
    const records = Array.isArray(body) ? body : Array.isArray(body?.records) ? body.records : []
    return {
        items: records.map(record => ({
            id: record.pageId ?? record.id,
            pageId: record.pageId ?? record.id,
            chapterId: record.chapterId ?? chapterId,
            pageNo: record.pageNo ?? null,
            imageUrl: record.imageUrl ?? record.previewUrl ?? "",
            previewUrl: toAbsoluteUrl(record.previewUrl || record.imageUrl),
            width: record.width ?? null,
            height: record.height ?? null,
            sizeBytes: record.sizeBytes ?? null,
            createTime: record.createTime ?? null,
            raw: record,
        })),
    }
}

export function createChapterPage(comicId, chapterId, payload) {
    return request.post(`/comics/${comicId}/chapters/${chapterId}/pages`, payload)
}

export function updateChapterPage(comicId, chapterId, pageId, payload) {
    return request.put(`/comics/${comicId}/chapters/${chapterId}/pages/${pageId}`, payload)
}

export function deleteChapterPage(comicId, chapterId, pageId) {
    return request.delete(`/comics/${comicId}/chapters/${chapterId}/pages/${pageId}`)
}

export function reorderChapterPages(comicId, chapterId, orderedPageIds = [], options = {}) {
    const { syncStorage = true, orderedFileNames } = options || {}
    const payload = {
        orderedPageIds,
        syncStorage,
    }
    if (Array.isArray(orderedFileNames) && orderedFileNames.length === orderedPageIds.length) {
        payload.orderedFileNames = orderedFileNames
    }
    return request.post(`/comics/${comicId}/chapters/${chapterId}/pages/reorder`, payload)
}

export async function uploadComicCover({ file, type = "comic", contentId, title }) {
    if (!file) throw new Error("缺少上传文件")
    const formData = new FormData()
    formData.append("file", file)
    if (type) formData.append("type", type)
    if (contentId) formData.append("contentId", contentId)
    if (title) formData.append("title", title)
    const res = await request.post("/content/upload/cover", formData, {
        headers: { "Content-Type": "multipart/form-data" },
    })
    const data = unwrap(res)
    return { code: 200, message: "OK", data }
}

export async function uploadComicChapterArchive({ comicId, chapterId, file, overwrite = false, onProgress }) {
    if (!comicId) throw new Error("缺少漫画ID")
    if (!chapterId) throw new Error("缺少章节ID")
    if (!file) throw new Error("缺少上传文件")
    const formData = new FormData()
    formData.append("file", file)
    formData.append("overwrite", overwrite)
    const res = await request.post(`/comics/${comicId}/chapters/${chapterId}/upload`, formData, {
        headers: { "Content-Type": "multipart/form-data" },
        onUploadProgress: (event) => {
            if (onProgress && event?.total) {
                onProgress(Math.round((event.loaded / event.total) * 100))
            }
        },
    })
    const data = unwrap(res)
    return { code: 200, message: "OK", data }
}

export async function getComicUploadTaskStatus(taskId) {
    if (!taskId) throw new Error("缺少任务ID")
    const res = await request.get(`/comics/uploads/${taskId}`)
    return unwrap(res)
}
