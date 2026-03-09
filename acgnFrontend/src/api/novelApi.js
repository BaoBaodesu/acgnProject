import request, { BASE_URL } from "@/api/request.js"
import { adminRequest } from "@/api/adminRequest"

const unwrap = (res) => {
  if (res && typeof res === "object" && "code" in res) {
    if (res.code !== 200) throw new Error(res.message || "服务器返回异常")
    return res.data
  }
  return res
}

export const toAbsoluteUrl = (url) => {
  if (!url) return ""
  if (/^https?:/i.test(url)) return url
  const normalized = url.startsWith("/") ? url : `/${url}`
  return `${BASE_URL}${normalized}`
}

export async function getNovelPage(params = {}) {
  const { page = 1, pageSize = 10, keyword, title, author, category, sort, status } = params
  const res = await request.get("/portal/novels", {
    params: { page, pageSize, keyword, title, author, category, sort, status },
  })
  const body = unwrap(res)
  const records = Array.isArray(body?.records)
    ? body.records
    : Array.isArray(body?.items)
      ? body.items
      : Array.isArray(body)
        ? body
        : []
  const items = records.map(record => ({
    id: record.id ?? record.novelId,
    novelId: record.id ?? record.novelId,
    title: record.title ?? record.name ?? "",
    author: record.author ?? "",
    coverUrl: record.coverUrl ?? record.cover ?? record.cover_url ?? "",
    status: record.status ?? null,
    category: record.category ?? "",
    tags: record.tags ?? record.tagList ?? [],
    totalChapters: record.totalChapters ?? record.chapterCount ?? 0,
    wordCount: record.wordCount ?? record.totalWords ?? 0,
    latestChapterTitle: record.latestChapterTitle ?? record.latestChapter ?? record.lastChapterTitle ?? "",
    latestChapterId: record.latestChapterId ?? null,
    latestUpdateTime: record.latestUpdateTime ?? record.updateTime ?? record.lastUpdateTime ?? null,
    createTime: record.createTime ?? null,
    updateTime: record.updateTime ?? null,
    viewCount: record.viewCount ?? 0,
    likeCount: record.likeCount ?? 0,
    favoriteCount: record.favoriteCount ?? record.collectCount ?? 0,
    raw: record,
  }))
  return {
    items,
    total: body?.total ?? res?.total ?? items.length,
    page: body?.current ?? res?.current ?? page,
    pageSize: body?.size ?? res?.size ?? pageSize,
  }
}

export async function getNovelPageAdmin(params = {}) {
  const { page = 1, pageSize = 10, keyword, title, author, status, category, sort } = params
  const hasSpecificFilters = Boolean((title && title.trim()) || (author && author.trim()))
  const res = await adminRequest.get("/novel/page", {
    params: {
      page,
      pageSize,
      keyword: hasSpecificFilters ? undefined : keyword,
      title,
      author,
      status,
      category,
      sort,
    },
  })
  const body = unwrap(res)
  const records = Array.isArray(body?.records)
    ? body.records
    : Array.isArray(body?.items)
      ? body.items
      : Array.isArray(body)
        ? body
        : []
  const items = records.map(record => {
    const coverUrl = record.coverUrl ?? record.cover ?? record.cover_url ?? ""
    const categoryValue = record.category ?? record.categoryName ?? ""
    return {
      id: record.id ?? record.novelId,
      novelId: record.id ?? record.novelId,
      title: record.title ?? record.name ?? "",
      author: record.author ?? "",
      coverUrl,
      cover: toAbsoluteUrl(coverUrl),
      status: record.status ?? null,
      categories: record.categories || record.categoryList || (categoryValue ? [categoryValue] : []),
      tags: record.tags || record.tagList || [],
      totalChapters: record.totalChapters ?? record.chapterCount ?? 0,
      totalWords: record.totalWords ?? record.wordCount ?? 0,
      latestChapter: record.latestChapter ?? record.lastChapterTitle ?? "",
      latestUpdateTime: record.latestUpdateTime ?? record.updateTime ?? record.lastUpdateTime ?? null,
      raw: record,
    }
  })
  return {
    items,
    total: body?.total ?? res?.total ?? items.length,
    page: body?.current ?? res?.current ?? page,
    pageSize: body?.size ?? res?.size ?? pageSize,
  }
}

export async function getNovelDetail(id) {
  if (!id) throw new Error("缺少小说ID")
  const res = await request.get(`/portal/novels/${id}`)
  const body = unwrap(res)
  if (!body) return null
  return {
    id: body.id ?? id,
    novelId: body.id ?? id,
    title: body.title ?? "",
    author: body.author ?? "",
    coverUrl: body.coverUrl ?? body.cover ?? body.cover_url ?? "",
    status: body.status ?? null,
    wordCount: body.wordCount ?? 0,
    totalChapters: body.totalChapters ?? 0,
    latestChapterTitle: body.latestChapterTitle ?? body.latestChapter ?? "",
    latestChapterId: body.latestChapterId ?? null,
    latestUpdateTime: body.latestUpdateTime ?? null,
    category: body.category ?? "",
    description: body.description ?? body.intro ?? "",
    intro: body.intro ?? body.description ?? "",
    viewCount: body.viewCount ?? 0,
    likeCount: body.likeCount ?? 0,
    favoriteCount: body.favoriteCount ?? body.collectCount ?? 0,
    createTime: body.createTime ?? null,
    updateTime: body.updateTime ?? null,
    tags: body.tags ?? [],
    raw: body,
  }
}

export async function getNovelChapters(id) {
  if (!id) throw new Error("缺少小说ID")
  const res = await request.get(`/portal/novels/${id}/chapters`)
  const body = unwrap(res)
  const records = Array.isArray(body?.records)
    ? body.records
    : Array.isArray(body?.items)
      ? body.items
      : Array.isArray(body)
        ? body
        : []
  const items = records.map((item, idx) => ({
    id: item.id ?? item.chapterId ?? idx,
    chapterId: item.id ?? item.chapterId ?? idx,
    title: item.title ?? item.name ?? `第${idx + 1}章`,
    chapterIndex: item.chapterIndex ?? item.orderNo ?? item.chapterNo ?? idx + 1,
    volumeId: item.volumeId ?? null,
    chapterInVolume: item.chapterInVolume ?? null,
    volumeTitle: item.volumeTitle ?? "",
    isVip: item.isVip ?? item.vip ?? false,
    wordCount: item.wordCount ?? item.words ?? 0,
    publishTime: item.publishTime ?? item.releaseTime ?? item.createTime ?? null,
    raw: item,
  }))
  return { items }
}

export async function getNovelChapterContent(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  const res = await request.get(`/portal/novels/chapters/${chapterId}/content`)
  const body = unwrap(res)
  return {
    chapterId: body?.chapterId ?? chapterId,
    renderType: body?.renderType ?? "TEXT",
    contentText: body?.contentText ?? "",
    resourceUrl: body?.resourceUrl ? toAbsoluteUrl(body.resourceUrl) : "",
    contentRootUrl: body?.contentRootUrl ? toAbsoluteUrl(body.contentRootUrl) : "",
    coverUrl: body?.coverUrl ? toAbsoluteUrl(body.coverUrl) : "",
    raw: body,
  }
}

export async function getNovelWeeklySchedule(novelId) {
  if (!novelId) return []
  const res = await adminRequest.get(`/novel/${novelId}/weekly-schedule`)
  const data = unwrap(res)
  return Array.isArray(data) ? data : []
}

export async function updateNovelWeeklySchedule(novelId, items) {
  if (!novelId) throw new Error("缺少小说ID")
  return adminRequest.post(`/novel/${novelId}/weekly-schedule`, {
    items: Array.isArray(items) ? items : [],
  })
}

export function saveNovelWeeklySchedule(novelId, payload) {
  const id = (typeof novelId === "object" && novelId !== null)
    ? (novelId.id ?? novelId.novelId ?? novelId.contentId)
    : novelId

  if (id === undefined || id === null || id === "") {
    throw new Error("saveNovelWeeklySchedule: novelId is empty")
  }

  return adminRequest.post(`/novel/${encodeURIComponent(String(id))}/weekly-schedule`, payload)
}

export const resolveCoverUrl = (coverUrl) => toAbsoluteUrl(coverUrl)

export function saveNovel(payload) {
  return adminRequest.post("/novel/save", payload)
}

export function updateNovel(novelId, payload) {
  const normalizedStatus = payload?.status
  return adminRequest.post("/novel/update", {
    ...payload,
    novel: {
      ...(payload?.novel || {}),
      id: novelId,
      ...(normalizedStatus === undefined || normalizedStatus === null ? {} : { status: normalizedStatus }),
    },
  })
}

export function deleteNovel(novelId) {
  return adminRequest.delete(`/novel/${novelId}`)
}

export async function uploadNovelCover(novelId, file) {
  if (!novelId) throw new Error("缺少小说ID")
  if (!file) throw new Error("缺少上传文件")
  const formData = new FormData()
  formData.append("file", file)
  return adminRequest.post(`/novel/${novelId}/cover`, formData)
}

export async function getNovelChaptersAdmin(novelId) {
  if (!novelId) throw new Error("缺少小说ID")
  const res = await adminRequest.get(`/novel/${novelId}/chapters`)
  const body = unwrap(res)
  const records = Array.isArray(body?.records)
    ? body.records
    : Array.isArray(body?.items)
      ? body.items
      : Array.isArray(body)
        ? body
        : []
  const items = records.map((item, idx) => ({
    id: item.id ?? item.chapterId ?? idx,
    chapterId: item.id ?? item.chapterId ?? idx,
    title: item.title ?? item.name ?? `第${idx + 1}章`,
    orderNo: item.orderNo ?? item.chapterNo ?? idx + 1,
    volumeId: item.volumeId ?? null,
    chapterInVolume: item.chapterInVolume ?? null,
    volumeTitle: item.volumeTitle ?? "",
    isVip: item.isVip ?? item.vip ?? false,
    wordCount: item.wordCount ?? item.words ?? 0,
    // 管理端需要区分“未上架”和“已上架”，这里不要用 createTime 兜底
    publishTime: item.publishTime ?? item.releaseTime ?? null,
    raw: item,
  }))
  return { items }
}

export function updateChapter(novelId, chapterId, payload) {
  if (!novelId) throw new Error("缺少小说ID")
  const normalizedIsVip = payload?.isVip === undefined || payload?.isVip === null
    ? undefined
    : (payload.isVip === true || payload.isVip === 1 || payload.isVip === "1")
      ? 1
      : 0
  const normalizedPayload = {
    ...payload,
    ...(normalizedIsVip === undefined ? {} : { isVip: normalizedIsVip }),
  }
  if (chapterId) {
    return adminRequest.post("/novel/chapter/update", {
      ...normalizedPayload,
      id: chapterId,
      novelId,
    })
  }
  return adminRequest.post("/novel/chapter/create", {
    ...normalizedPayload,
    novelId,
  })
}

export function deleteChapter(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  return adminRequest.delete(`/novel/chapter/${chapterId}`)
}

export function publishChapter(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  return adminRequest.post(`/novel/chapter/${chapterId}/publish`)
}

export function resendNovelChapterNotify(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  return adminRequest.post(`/novel/chapter/${chapterId}/resend-notify`)
}

export function unpublishChapter(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  return adminRequest.post(`/novel/chapter/${chapterId}/unpublish`)
}

export function reorderChapters(novelId, orderedChapterIds = []) {
  if (!novelId) throw new Error("缺少小说ID")
  return adminRequest.post(`/novel/${novelId}/chapters/reorder`, orderedChapterIds)
}

export function refreshChapterWordCounts(novelId) {
  if (!novelId) throw new Error("缺少小说ID")
  return adminRequest.post(`/novel/${novelId}/chapters/refresh-word-counts`)
}

export async function getChapterContentAdmin(chapterId) {
  if (!chapterId) throw new Error("缺少章节ID")
  const res = await adminRequest.get(`/novel/chapter/${chapterId}/content`)
  const body = unwrap(res)
  return {
    chapterId,
    contentText: body ?? "",
  }
}

export function saveChapterContentAdmin(chapterId, contentText) {
  if (!chapterId) throw new Error("缺少章节ID")
  return adminRequest.post(`/novel/chapter/${chapterId}/content`, {
    contentText: contentText ?? "",
  })
}

export async function importNovelChapters(novelId, payload = {}) {
  if (!novelId) throw new Error("缺少小说ID")
  const { file, encoding, isVip, strategy, regex, mode, startIndex, continueIndex } = payload
  const importModeMap = {
    append: "APPEND",
    overwrite: "REPLACE_SAME_INDEX",
    reset: "CLEAR_AND_IMPORT",
  }
  const splitStrategy = strategy === "regex" ? "REGEX" : "AUTO"
  const resolvedContinueIndex = typeof continueIndex === "boolean"
    ? continueIndex
    : startIndex == null
      ? true
      : Number(startIndex) > 1
  const options = {
    importMode: importModeMap[mode] || "APPEND",
    splitStrategy,
    chapterPattern: regex || "",
    continueIndex: resolvedContinueIndex,
    encoding: encoding || "UTF-8",
    startIndex: startIndex ?? 1,
    isVip: typeof isVip === "boolean" ? isVip : undefined,
  }
  const formData = new FormData()
  if (file) formData.append("file", file)
  formData.append("options", new Blob([JSON.stringify(options)], { type: "application/json" }))
  return adminRequest.post(`/novel/${novelId}/imports`, formData)
}

export async function startNovelImportTask(novelId, payload = {}) {
  if (!novelId) throw new Error("缺少小说ID")
  const { file, encoding, isVip, strategy, regex, mode, startIndex, continueIndex, volumeId, onProgress } = payload
  const importModeMap = {
    append: "APPEND",
    overwrite: "REPLACE_SAME_INDEX",
    reset: "CLEAR_AND_IMPORT",
  }
  const splitStrategy = strategy === "regex" ? "REGEX" : "AUTO"
  const resolvedContinueIndex = typeof continueIndex === "boolean"
    ? continueIndex
    : startIndex == null
      ? true
      : Number(startIndex) > 1
  const options = {
    importMode: importModeMap[mode] || "APPEND",
    splitStrategy,
    chapterPattern: regex || "",
    continueIndex: resolvedContinueIndex,
    encoding: encoding || "UTF-8",
    startIndex: startIndex ?? 1,
    volumeId: volumeId ?? undefined,
    isVip: typeof isVip === "boolean" ? isVip : undefined,
  }
  const formData = new FormData()
  if (file) formData.append("file", file)
  formData.append("options", new Blob([JSON.stringify(options)], { type: "application/json" }))
  return adminRequest.post(`/novel/${novelId}/imports`, formData, {
    onUploadProgress: (event) => {
      if (onProgress && event?.total) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    },
  })
}

export async function getNovelImportTaskStatus(taskId) {
  if (!taskId) throw new Error("缺少任务ID")
  const res = await adminRequest.get(`/novel/imports/${taskId}`)
  return unwrap(res)
}

export async function getNovelVolumes(novelId) {
  if (!novelId) throw new Error("缺少小说ID")
  const res = await request.get(`/portal/novels/${novelId}/volumes`)
  const body = unwrap(res)
  const list = Array.isArray(body) ? body : []
  return list.map((vol) => ({
    id: vol.id ?? null,
    title: vol.title ?? "正文",
    volumeIndex: vol.volumeIndex ?? 0,
    coverUrl: vol.coverUrl ? toAbsoluteUrl(vol.coverUrl) : "",
    sourceType: vol.sourceType ?? 0,
    chapters: (Array.isArray(vol.chapters) ? vol.chapters : []).map((item, idx) => ({
      id: item.id ?? item.chapterId ?? idx,
      chapterId: item.id ?? item.chapterId ?? idx,
      title: item.title ?? item.name ?? `第${idx + 1}章`,
      // chapterIndex / chapterInVolume 保留后台原始顺序，用 displayIndex 作为用户端显示用编号
      chapterIndex: item.chapterIndex ?? item.orderNo ?? idx + 1,
      chapterInVolume: item.chapterInVolume ?? null,
      displayIndex: idx + 1,
      isVip: item.isVip ?? false,
      wordCount: item.wordCount ?? 0,
      publishTime: item.publishTime ?? null,
      volumeId: item.volumeId ?? vol.id ?? null,
    })),
  }))
}

export function getVolumesAdmin(novelId) {
  if (!novelId) throw new Error("缺少小说ID")
  return adminRequest.get(`/novel/${novelId}/volumes`)
}

export function createVolumeAdmin(novelId, payload) {
  if (!novelId) throw new Error("缺少小说ID")
  return adminRequest.post(`/novel/${novelId}/volumes`, payload || { title: '新卷' })
}

export function updateVolumeAdmin(novelId, volumeId, payload) {
  if (!novelId || !volumeId) throw new Error("缺少参数")
  return adminRequest.post(`/novel/${novelId}/volumes/${volumeId}`, payload)
}

export function deleteVolumeAdmin(novelId, volumeId) {
  if (!novelId || !volumeId) throw new Error("缺少参数")
  return adminRequest.delete(`/novel/${novelId}/volumes/${volumeId}`)
}

export async function reimportEpubToVolume(novelId, volumeId, file) {
  if (!novelId) throw new Error("缺少小说ID")
  if (!file) throw new Error("缺少上传文件")
  const options = { volumeId }
  const formData = new FormData()
  formData.append("file", file)
  formData.append("options", new Blob([JSON.stringify(options)], { type: "application/json" }))
  return adminRequest.post(`/novel/${novelId}/imports`, formData)
}

export default {
  getNovelPage,
  getNovelPageAdmin,
  saveNovel,
  updateNovel,
  deleteNovel,
  getNovelChapters,
  getNovelChaptersAdmin,
  getNovelDetail,
  getNovelChapterContent,
  resolveCoverUrl,
  updateChapter,
  deleteChapter,
  publishChapter,
  unpublishChapter,
  reorderChapters,
  getChapterContentAdmin,
  saveChapterContentAdmin,
  importNovelChapters,
  startNovelImportTask,
  getNovelImportTaskStatus,
  reimportEpubToVolume,
  deleteVolumeAdmin,
  updateVolumeAdmin,
  getVolumesAdmin,
  getNovelVolumes,
}
