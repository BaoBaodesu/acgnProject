// src/js/animeApi.js
// 统一模拟接口，后续把这里的 Promise 改成 axios 请求你的后端即可。
// =================== 测试数据部分 ===================

// 动漫卡片数据（首页新番用）
export const animeListData = [
    { id: 1, tag: "新作", tagClass: "tag-new", title: "雨と君と", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "温馨的狗狗与少年的夏日物语。" },
    { id: 2, tag: "新作", tagClass: "tag-new", title: "異世界転生したらドゲンジャーズだった件", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "异世界的英雄们展开冒险。" },
    { id: 3, tag: "续作", tagClass: "tag-continue", title: "ウィッチウォッチ", date: "2025年4月放送予定", cover: "https://placehold.co/300x160", desc: "魔女与守护者的奇妙日常。" },
    { id: 4, tag: "新作", tagClass: "tag-new", title: "マイノグーラ～破滅の文明～", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "从破灭的文明中重建的故事。" },
    { id: 5, tag: "新作", tagClass: "tag-new", title: "未来探偵団", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "一群年轻的侦探在未来都市解谜冒险。" },
    { id: 6, tag: "续作", tagClass: "tag-continue", title: "勇者再臨", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "经典勇者故事的续章。" },
    { id: 7, tag: "新作", tagClass: "tag-new", title: "異能学園クロニクル", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "超能力学生们的校园战斗故事。" },
    { id: 8, tag: "续作", tagClass: "tag-continue", title: "サイバーレボリューション", date: "2025年7月放送予定", cover: "https://placehold.co/300x160", desc: "赛博世界的革命与希望。" }
];

// 每周更新表
export const scheduleListData = [
    { id: 1, day: "周一", title: "异能学园クロニクル", cover: "https://placehold.co/120x160" },
    { id: 2, day: "周二", title: "勇者再臨", cover: "https://placehold.co/120x160" },
    { id: 3, day: "周三", title: "サイバーレボリューション", cover: "https://placehold.co/120x160" },
    { id: 4, day: "周四", title: "マイノグーラ", cover: "https://placehold.co/120x160" },
    { id: 5, day: "周五", title: "異世界転生したらドゲンジャーズだった件", cover: "https://placehold.co/120x160" },
    { id: 6, day: "周六", title: "未来探偵団", cover: "https://placehold.co/120x160" },
    { id: 7, day: "周日", title: "雨と君と", cover: "https://placehold.co/120x160" }
];

// 新番排行榜
export const newRankData = [
    { id: 1, title: "雨と君と", extra: "播放量 120万", cover: "https://placehold.co/80x45" },
    { id: 2, title: "異能学園クロニクル", extra: "播放量 98万", cover: "https://placehold.co/80x45" },
    { id: 3, title: "未来探偵団", extra: "播放量 85万", cover: "https://placehold.co/80x45" },
    { id: 4, title: "サイバーレボリューション", extra: "播放量 72万", cover: "https://placehold.co/80x45" },
    { id: 5, title: "勇者再臨", extra: "播放量 60万", cover: "https://placehold.co/80x45" }
];

// 热门番剧榜
export const hotRankData = [
    { id: 1, title: "進撃の巨人", extra: "收藏 200万", cover: "https://placehold.co/80x45" },
    { id: 2, title: "鬼滅の刃", extra: "收藏 180万", cover: "https://placehold.co/80x45" },
    { id: 3, title: "呪術廻戦", extra: "收藏 150万", cover: "https://placehold.co/80x45" },
    { id: 4, title: "ワンピース", extra: "收藏 140万", cover: "https://placehold.co/80x45" },
    { id: 5, title: "NARUTO -ナルト-", extra: "收藏 130万", cover: "https://placehold.co/80x45" }
];

// 我的追番
export const myFollowData = [
    { id: 1, title: "雨と君と", cover: "https://placehold.co/160x90" },
    { id: 2, title: "異世界転生したらドゲンジャーズだった件", cover: "https://placehold.co/160x90" },
    { id: 3, title: "ウィッチウォッチ", cover: "https://placehold.co/160x90" },
    { id: 4, title: "未来探偵団", cover: "https://placehold.co/160x90" },
    { id: 5, title: "異能学園クロニクル", cover: "https://placehold.co/160x90" },
    { id: 6, title: "サイバーレボリューション", cover: "https://placehold.co/160x90" },
    { id: 7, title: "勇者再臨", cover: "https://placehold.co/160x90" }
];

// 所有番剧数据
export const allAnimeData = [
    { id: 1, title: "未来探偵団", desc: "未来都市里的冒险故事", date: "2025-07-01", cover: "https://placehold.co/300x160", tag: "冒险", region: "日本", hot: 95, views: 1200000 },
    { id: 2, title: "異能学園クロニクル", desc: "超能力学生的日常", date: "2025-07-02", cover: "https://placehold.co/300x160", tag: "校园", region: "中国", hot: 88, views: 950000 },
    { id: 3, title: "サイバーレボリューション", desc: "赛博世界的革命", date: "2025-07-03", cover: "https://placehold.co/300x160", tag: "奇幻", region: "日本", hot: 99, views: 2100000 },
    { id: 4, title: "恋の旋律", desc: "青春校园恋爱故事", date: "2025-07-04", cover: "https://placehold.co/300x160", tag: "恋爱", region: "欧美", hot: 70, views: 520000 }
];

// =====================================================

import request, { BASE_URL } from "@/api/request.js"

const PLACEHOLDER_COVER = "/covers/demo.jpg"

const statusLabelMap = new Map([
    [0, "草稿"],
    [1, "连载中"],
    [2, "已完结"],
    [3, "已下架"],
])

const contentCache = new Map()

const toAbsoluteUrl = (url) => {
    if (!url) return ""
    if (/^https?:/i.test(url)) return url
    const normalized = url.startsWith("/") ? url : `/${url}`
    return `${BASE_URL}${normalized}`
}

async function fetchContentMeta(id) {
    if (!id) return null
    if (contentCache.has(id)) return contentCache.get(id)
    try {
        const res = await request.get(`/content/${id}`)
        const data = res?.data ?? res
        if (!data) {
            contentCache.set(id, null)
            return null
        }
        const meta = {
            id: data.id,
            title: data.title,
            coverUrl: toAbsoluteUrl(data.coverUrl),
            status: data.status,
            raw: data,
        }
        contentCache.set(id, meta)
        return meta
    } catch (error) {
        console.warn("获取内容基础信息失败", error)
        contentCache.set(id, null)
        return null
    }
}

const pickTitle = (meta, base) => meta?.title
    || base?.titleCn
    || base?.titleJp
    || base?.titleEn
    || "未命名番剧"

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

const calcQuarter = (dateStr) => {
    if (!dateStr) return ""
    const month = Number(dateStr.split("-")?.[1]) || 0
    if (!month) return ""
    const quarter = Math.ceil(month / 3)
    return `Q${quarter}`
}

const parseTags = (raw) => {
    if (!raw) return []
    if (Array.isArray(raw)) return raw.filter(Boolean)
    return String(raw)
        .split(/[\s,，、/]+/)
        .map(t => t.trim())
        .filter(Boolean)
}

const buildStaff = (detail) => {
    if (!detail) return []
    const list = []
    if (detail.director) list.push({ role: "导演", name: detail.director })
    if (detail.producer) list.push({ role: "制作", name: detail.producer })
    if (detail.studio) list.push({ role: "动画公司", name: detail.studio })
    if (detail.mainCharacters) list.push({ role: "主要角色", name: detail.mainCharacters })
    if (detail.mainCv) list.push({ role: "主要CV", name: detail.mainCv })
    return list
}

const mapAnimeBase = (base, meta) => {
    if (!base) return null
    const releaseDate = formatDate(base.releaseDate)
    return {
        id: base.id,
        title: pickTitle(meta, base),
        originalTitle: base.titleJp || base.titleEn || "",
        cover: meta?.coverUrl || PLACEHOLDER_COVER,
        releaseDate,
        date: releaseDate,
        region: base.region || "",
        type: base.type || "",
        statusCode: meta?.status ?? base.status ?? null,
        status: statusLabelMap.get(meta?.status ?? base.status ?? -1) || "",
        totalEpisodes: base.totalEpisodes ?? 0,
    }
}

export async function getAnimeList(params = {}) {
    const {
        page = 1,
        pageSize = 12,
        kw,
        keyword,
        region,
        status,
    } = params
    const query = {
        pageNum: page,
        pageSize,
        keyword: kw ?? keyword,
        region,
        status,
    }
    const res = await request.get("/anime", { params: query })
    const records = Array.isArray(res?.records) ? res.records : []
    const metas = await Promise.all(records.map(r => fetchContentMeta(r.id)))
    const items = records.map((record, idx) => ({
        ...mapAnimeBase(record, metas[idx]),
        tags: [],
        summary: "",
        score: null,
        stats: {},
    })).filter(Boolean)
    return {
        items,
        total: res?.total ?? records.length,
        page: res?.current ?? page,
        pageSize: res?.size ?? pageSize,
    }
}

export async function getAnimeDetail(id) {
    if (!id) throw new Error("缺少番剧ID")
    const res = await request.get(`/anime/${id}`)
    const base = res?.base ?? res
    const detail = res?.detail ?? null
    const meta = await fetchContentMeta(id)
    const mapped = mapAnimeBase(base, meta)
    const releaseDate = mapped?.releaseDate || ""
    return {
        ...mapped,
        titleCn: base?.titleCn || "",
        titleJp: base?.titleJp || "",
        titleEn: base?.titleEn || "",
        type: base?.type || mapped?.type || "",
        totalEpisodes: base?.totalEpisodes ?? mapped?.totalEpisodes ?? 0,
        region: base?.region || mapped?.region || "",
        summary: detail?.summary || "暂无简介",
        tags: parseTags(detail?.tags),
        staff: buildStaff(detail),
        seasonYear: releaseDate ? releaseDate.slice(0, 4) : "",
        seasonQuarter: calcQuarter(releaseDate),
        director: detail?.director || "",
        producer: detail?.producer || "",
        studio: detail?.studio || "",
    }
}

const mapMediaSource = (raw = {}) => ({
    id: raw.id,
    episodeId: raw.episodeId,
    quality: raw.quality || "默认",
    codec: raw.codec,
    bitrate: raw.bitrateKbps ?? raw.bitrate,
    url: toAbsoluteUrl(raw.url),
    status: raw.status,
})

const mapEpisodeEntry = (ep = {}) => ({
    id: ep.id,
    epNo: ep.epNo,
    title: ep.title,
    duration: ep.durationSeconds ?? ep.duration ?? null,
    publishTime: formatDate(ep.publishTime),
    status: ep.status,
    sources: Array.isArray(ep.sources) ? ep.sources.map(mapMediaSource) : [],
    subtitles: Array.isArray(ep.subtitles) ? ep.subtitles : [],
})


export async function getAnimeEpisodes(animeId) {
    if (!animeId) return []
    try {
        const res = await request.get(`/anime/${animeId}/episodes`)
        const list = Array.isArray(res) ? res : Array.isArray(res?.data) ? res.data : []
        if (list.length) {
            return list.map(mapEpisodeEntry)
        }
    } catch (error) {
        console.warn("从番剧接口获取分集失败，尝试回退", error)
    }

    try {
        const [episodesRes, mediaRes] = await Promise.all([
            request.get(`/video/${animeId}/episodes`).catch(() => []),
            request.get(`/video/${animeId}/media`).catch(() => []),
        ])
        const episodes = Array.isArray(episodesRes) ? episodesRes : []
        const mediaList = Array.isArray(mediaRes) ? mediaRes : []
        const mediaMap = mediaList.reduce((map, item) => {
            if (!item?.episodeId) return map
            const list = map.get(item.episodeId) || []
            list.push(mapMediaSource(item))
            map.set(item.episodeId, list)
            return map
        }, new Map())
        return episodes.map(ep => mapEpisodeEntry({
            ...ep,
            sources: mediaMap.get(ep.id) || [],
        }))
    } catch (error) {
        console.error("获取番剧分集失败", error)
        return []
    }
}

export async function getRelatedAnimes(id, count = 8) {
    const { items } = await getAnimeList({ page: 1, pageSize: count + 1 })
    return items.filter(it => it.id !== id).slice(0, count)
}

export async function likeAnime() {
    return { ok: true }
}

export async function followAnime(id, follow = true) {
    return { ok: true, followed: follow, id }
}

export async function reportPlayProgress() {
    return { ok: true }
}

export async function getVideoDetail(id) {
    if (!id) throw new Error("缺少视频ID")
    const [video, meta] = await Promise.all([
        request.get(`/video/${id}`),
        fetchContentMeta(id),
    ])
    return {
        id,
        animeId: id,
        title: pickTitle(meta, video),
        cover: meta?.coverUrl || PLACEHOLDER_COVER,
        status: statusLabelMap.get(meta?.status ?? video?.status ?? -1) || "",
        statusCode: meta?.status ?? video?.status ?? null,
        sourceType: video?.sourceType ?? null,
        seriesType: video?.seriesType ?? null,
        durationSeconds: video?.durationSeconds ?? null,
        resolution: video?.resolution || "",
        videoUrl: toAbsoluteUrl(video?.videoUrl),
        raw: video,
    }
}

export async function getVideoList(params = {}) {
    const {
        page = 1,
        pageSize = 10,
        keyword,
        status,
        sourceType,
    } = params
    const res = await request.get("/video", {
        params: {
            pageNum: page,
            pageSize,
            keyword,
            status,
            sourceType,
        },
    })
    const records = Array.isArray(res?.records) ? res.records : []
    const metas = await Promise.all(records.map(r => fetchContentMeta(r.id)))
    const items = records.map((record, idx) => ({
        id: record.id,
        animeId: record.id,
        title: pickTitle(metas[idx], record),
        cover: metas[idx]?.coverUrl || PLACEHOLDER_COVER,
        status: statusLabelMap.get(metas[idx]?.status ?? record.status ?? -1) || "",
        statusCode: metas[idx]?.status ?? record.status ?? null,
        sourceType: record.sourceType,
        seriesType: record.seriesType,
        durationSeconds: record.durationSeconds,
        resolution: record.resolution,
        videoUrl: toAbsoluteUrl(record.videoUrl),
        uploadTime: record.uploadTime,
        raw: record,
    }))
    return {
        items,
        total: res?.total ?? records.length,
        page: res?.current ?? page,
        pageSize: res?.size ?? pageSize,
    }
}

export async function createAnime(payload) {
    return request.post("/anime", payload)
}

export async function updateAnime(id, payload) {
    return request.put(`/anime/${id}`, payload)
}

export async function deleteAnime(id) {
    return request.delete(`/anime/${id}`)
}

export async function createVideo(payload) {
    return request.post("/video", payload)
}

export async function updateVideo(id, payload) {
    return request.put(`/video/${id}`, payload)
}

export async function deleteVideo(id) {
    return request.delete(`/video/${id}`)
}

export async function addVideoEpisode(contentId, payload) {
    return request.post(`/video/${contentId}/episodes`, payload)
}

export async function updateVideoEpisode(episodeId, payload) {
    return request.put(`/video/episodes/${episodeId}`, payload)
}

export async function deleteVideoEpisode(episodeId) {
    return request.delete(`/video/episodes/${episodeId}`)
}

export async function addVideoMedia(contentId, payload) {
    return request.post(`/video/${contentId}/media`, payload)
}

export async function updateVideoMedia(mediaId, payload) {
    return request.put(`/video/media/${mediaId}`, payload)
}

export async function deleteVideoMedia(mediaId) {
    return request.delete(`/video/media/${mediaId}`)
}

export async function getVideoMediaList(contentId, episodeId) {
    const res = await request.get(`/video/${contentId}/media`, { params: { episodeId } })
    return Array.isArray(res) ? res : []
}

export { fetchContentMeta as getContentMeta, toAbsoluteUrl }

export async function uploadCover({ file, type, contentId, title }) {
    if (!file) throw new Error("缺少上传文件")
    const formData = new FormData()
    formData.append("file", file)
    if (type) formData.append("type", type)
    if (contentId) formData.append("contentId", contentId)
    if (title) formData.append("title", title)
    const res = await request.post("/content/upload/cover", formData)
    if (res?.code && res.code !== 200) {
        throw new Error(res.message || "上传失败")
    }
    return res?.data ? res : { code: 200, message: "OK", data: res }
}

export async function uploadVideoFile({ file, animeId, episodeNo, quality }) {
    if (!file) throw new Error("缺少上传文件")
    if (!animeId) throw new Error("缺少番剧ID")
    if (!episodeNo) throw new Error("缺少集数")
    const formData = new FormData()
    formData.append("file", file)
    formData.append("animeId", animeId)
    formData.append("episodeNo", episodeNo)
    if (quality) formData.append("quality", quality)
    const res = await request.post("/video/upload/file", formData)
    if (res?.code && res.code !== 200) {
        throw new Error(res.message || "上传失败")
    }
    return res?.data ? res : { code: 200, message: "OK", data: res }
}
