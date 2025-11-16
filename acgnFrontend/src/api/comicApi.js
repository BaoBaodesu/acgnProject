import request, { BASE_URL } from "@/api/request.js"

const BASE_PATH = "/comics"

const unwrap = (res) => {
    const body = res && typeof res === "object" ? ("data" in res && !("code" in res) ? res.data : res) : res
    if (body && typeof body === "object" && "code" in body) {
        if (body.code !== 200) throw new Error(body.message || "服务器返回异常")
        return body.data
    }
    return body
}

const safeArray = (input) => Array.isArray(input) ? input : []

const mapComicSummary = (record = {}) => ({
    id: record.comicId ?? record.id ?? null,
    comicId: record.comicId ?? record.id ?? null,
    title: record.title ?? "",
    coverUrl: record.coverUrl ?? record.cover ?? "",
    cover: toAbsoluteUrl(record.coverUrl ?? record.cover),
    status: record.status ?? null,
    sourceType: record.sourceType ?? null,
    seriesType: record.seriesType ?? null,
    totalChapters: record.totalChapters ?? 0,
    readingMode: record.readingMode ?? null,
    pageTurnDirection: record.pageTurnDirection ?? null,
    readingDirection: record.readingDirection ?? null,
    uploadTime: record.uploadTime ?? null,
    updateTime: record.updateTime ?? null,
    raw: record,
})

const mapChapterSummary = (record = {}) => ({
    id: record.chapterId ?? record.id ?? null,
    chapterId: record.chapterId ?? record.id ?? null,
    chapterNo: record.chapterNo ?? null,
    title: record.title ?? "",
    status: record.status ?? null,
    pageCount: record.pageCount ?? 0,
    publishTime: record.publishTime ?? null,
    createTime: record.createTime ?? null,
    updateTime: record.updateTime ?? null,
    raw: record,
})

const mapPageEntry = (record = {}, chapterId) => ({
    id: record.pageId ?? record.id ?? null,
    pageId: record.pageId ?? record.id ?? null,
    chapterId: record.chapterId ?? chapterId ?? null,
    pageNo: record.pageNo ?? null,
    imageUrl: record.imageUrl ?? "",
    previewUrl: toAbsoluteUrl(record.imageUrl ?? record.previewUrl),
    width: record.width ?? null,
    height: record.height ?? null,
    sizeBytes: record.sizeBytes ?? null,
    createTime: record.createTime ?? null,
    raw: record,
})

export const toAbsoluteUrl = (url) => {
    if (!url) return ""
    if (/^https?:/i.test(url)) return url
    const normalized = url.startsWith("/") ? url : `/${url}`
    return `${BASE_URL}${normalized}`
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
    const res = await request.get(BASE_PATH, {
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
    const records = safeArray(body?.records ?? body?.items ?? body)
    const items = records.map(mapComicSummary)
    return {
        items,
        total: body?.total ?? res?.total ?? items.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export async function getComicDetail(comicId) {
    if (!comicId) throw new Error("缺少漫画ID")
    const res = await request.get(`${BASE_PATH}/${comicId}`)
    const data = unwrap(res) ?? {}
    const base = mapComicSummary(data)
    const chapters = safeArray(data?.chapters).map(mapChapterSummary)
    return {
        ...base,
        chapters,
        raw: data,
    }
}

export function createComic(payload) {
    return request.post(BASE_PATH, payload)
}

export function updateComic(comicId, payload) {
    if (!comicId) throw new Error("缺少漫画ID")
    return request.put(`${BASE_PATH}/${comicId}`, payload)
}

export function deleteComic(comicId) {
    if (!comicId) throw new Error("缺少漫画ID")
    return request.delete(`${BASE_PATH}/${comicId}`)
}

export async function getComicChapters(comicId, params = {}) {
    if (!comicId) throw new Error("缺少漫画ID")
    const {
        page = 1,
        pageSize = 100,
        status,
    } = params
    const res = await request.get(`${BASE_PATH}/${comicId}/chapters`, {
        params: {
            pageNum: page,
            pageSize,
            status,
        },
    })
    const body = unwrap(res)
    const records = safeArray(body?.records ?? body?.items ?? body)
    const items = records.map(mapChapterSummary)
    return {
        items,
        total: body?.total ?? res?.total ?? items.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export async function getComicChapterDetail(comicId, chapterId) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    const res = await request.get(`${BASE_PATH}/${comicId}/chapters/${chapterId}`)
    const data = unwrap(res) ?? {}
    return {
        ...mapChapterSummary(data),
        pages: safeArray(data?.pages).map(item => mapPageEntry(item, chapterId)),
        raw: data,
    }
}

export function createComicChapter(comicId, payload) {
    if (!comicId) throw new Error("缺少漫画ID")
    return request.post(`${BASE_PATH}/${comicId}/chapters`, payload)
}

export function updateComicChapter(comicId, chapterId, payload) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    return request.put(`${BASE_PATH}/${comicId}/chapters/${chapterId}`, payload)
}

export function deleteComicChapter(comicId, chapterId) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    return request.delete(`${BASE_PATH}/${comicId}/chapters/${chapterId}`)
}

export function reorderComicChapters(comicId, orderedChapterIds = []) {
    if (!comicId) throw new Error("缺少漫画ID")
    return request.post(`${BASE_PATH}/${comicId}/chapters/reorder`, {
        orderedChapterIds,
    })
}

export async function getChapterPages(comicId, chapterId) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    const res = await request.get(`${BASE_PATH}/${comicId}/chapters/${chapterId}/pages`)
    const body = unwrap(res)
    const records = safeArray(body?.records ?? body)
    return {
        items: records.map(item => mapPageEntry(item, chapterId)),
    }
}

export function createChapterPage(comicId, chapterId, payload) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    return request.post(`${BASE_PATH}/${comicId}/chapters/${chapterId}/pages`, payload)
}

export function updateChapterPage(comicId, chapterId, pageId, payload) {
    if (!comicId || !chapterId || !pageId) throw new Error("缺少页面标识")
    return request.put(`${BASE_PATH}/${comicId}/chapters/${chapterId}/pages/${pageId}`, payload)
}

export function deleteChapterPage(comicId, chapterId, pageId) {
    if (!comicId || !chapterId || !pageId) throw new Error("缺少页面标识")
    return request.delete(`${BASE_PATH}/${comicId}/chapters/${chapterId}/pages/${pageId}`)
}

export function reorderChapterPages(comicId, chapterId, orderedPageIds = [], extraPayload = {}) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    return request.post(`${BASE_PATH}/${comicId}/chapters/${chapterId}/pages/reorder`, {
        orderedPageIds,
        ...extraPayload,
    })
}

export function uploadChapterArchive(comicId, chapterId, file, options = {}) {
    if (!comicId || !chapterId) throw new Error("缺少漫画章节标识")
    if (!file) throw new Error("请选择需要上传的压缩包")
    const { overwrite = false, fields = {} } = options
    const formData = new FormData()
    Object.entries(fields || {}).forEach(([key, value]) => {
        if (value == null) return
        formData.append(key, value)
    })
    formData.append("file", file)
    return request.post(`${BASE_PATH}/${comicId}/chapters/${chapterId}/upload`, formData, {
        params: { overwrite },
        headers: { "Content-Type": "multipart/form-data" },
    })
}

export function getUploadTaskStatus(taskId) {
    if (!taskId) throw new Error("缺少任务ID")
    return request.get(`${BASE_PATH}/uploads/${taskId}`)
}
