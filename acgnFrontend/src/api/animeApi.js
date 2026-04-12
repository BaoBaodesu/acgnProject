// src/js/animeApi.js
// 统一模拟接口，后续把这里的 Promise 改成 axios 请求你的后端即可。
// =================== 测试数据部分 ===================
import request, { BASE_URL } from "@/api/request.js"
import { adminRequest } from "@/api/adminRequest.js"

const PLACEHOLDER_COVER = "/cover/demo.jpg"

const TYPE_TAG_CONFIG = {
    continue: { label: "续作", className: "tag-continue" },
    sequel: { label: "续作", className: "tag-continue" },
    ongoing: { label: "续作", className: "tag-continue" },
    new: { label: "新作", className: "tag-new" },
    original: { label: "新作", className: "tag-new" },
    fresh: { label: "新作", className: "tag-new" },
}

const seasonQuarterLabelMap = new Map([
    [1, "一月"],
    [2, "四月"],
    [3, "七月"],
    [4, "十月"],
])

const statusLabelMap = new Map([
    [0, "草稿"],
    [1, "连载中"],
    [2, "已完结"],
    [3, "已下架"],
])

const contentCache = new Map()

const isValidAnimeId = (value) => {
    const text = String(value ?? "").trim()
    return /^\d+$/.test(text) && text !== "0"
}

const toAbsoluteUrl = (url) => {
    if (!url) return ""
    if (/^https?:/i.test(url)) return url
    if (url.startsWith("//")) return `https:${url}`
    if (/^[a-z0-9.-]+\.[a-z]{2,}(?::\d+)?(\/|$)/i.test(url)) {
        return `https://${url}`
    }
    const normalized = url.startsWith("/") ? url : `/${url}`
    return `${BASE_URL}${normalized}`
}

async function fetchContentMeta(id) {
    if (!id) return null
    if (contentCache.has(id)) return contentCache.get(id)
    try {
        const res = await request.get(`/content/${id}`, { authMode: "none" })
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
        const { tagObjects, tagNames } = parseTags(
            data.tagObjects,
            data.tags,
            data.tagList,
        )
        if (tagObjects.length) {
            meta.tagObjects = tagObjects.map(tag => ({ ...tag }))
            meta.tags = [...tagNames]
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

// 带时间的日期格式化：优先输出 "YYYY-MM-DD HH:mm:ss"
const formatDateTime = (val) => {
    if (!val) return ""
    // 已经是字符串，兼容 "2025-03-10T12:00:00" 这种 ISO 格式
    if (typeof val === "string") {
        const trimmed = val.trim()
        if (!trimmed) return ""
        // 把 T 替换成空格，保留到秒
        if (trimmed.includes("T")) {
            const [d, t] = trimmed.split("T")
            return `${d} ${t.slice(0, 8)}`
        }
        return trimmed
    }
    // 后端可能返回 LocalDateTime 对象 {year, monthValue, dayOfMonth, hour, minute, second}
    if (typeof val === "object" && "year" in val) {
        const { year, monthValue, dayOfMonth, hour, minute, second } = val
        const datePart = [
            year,
            monthValue?.toString().padStart(2, "0"),
            dayOfMonth?.toString().padStart(2, "0"),
        ].filter(Boolean).join("-")
        const hasTime = hour != null || minute != null || second != null
        if (!hasTime) return datePart
        const h = (hour ?? 0).toString().padStart(2, "0")
        const m = (minute ?? 0).toString().padStart(2, "0")
        const s = (second ?? 0).toString().padStart(2, "0")
        return `${datePart} ${h}:${m}:${s}`
    }
    try {
        const date = new Date(val)
        if (!Number.isFinite(date.getTime())) return ""
        const y = date.getFullYear()
        const m = (date.getMonth() + 1).toString().padStart(2, "0")
        const d = date.getDate().toString().padStart(2, "0")
        const hh = date.getHours().toString().padStart(2, "0")
        const mm = date.getMinutes().toString().padStart(2, "0")
        const ss = date.getSeconds().toString().padStart(2, "0")
        return `${y}-${m}-${d} ${hh}:${mm}:${ss}`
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

const normalizeTagObjects = (raw) => {
    if (!raw) return []

    const result = []
    const seen = new Set()

    const push = (id, name) => {
        const trimmed = typeof name === "string" ? name.trim() : ""
        if (!trimmed && id == null) return
        const key = id != null ? `id:${id}` : trimmed.toLowerCase()
        if (seen.has(key)) return
        seen.add(key)
        result.push({
            id: id ?? null,
            name: trimmed || (id != null ? String(id) : ""),
        })
    }

    const handleString = (text) => {
        if (!text) return
        String(text)
            .split(/[\s,，、/]+/)
            .map(item => item.trim())
            .filter(Boolean)
            .forEach(name => push(null, name))
    }

    if (typeof raw === "string") {
        handleString(raw)
    } else if (Array.isArray(raw)) {
        raw.forEach(item => {
            if (item == null) return
            if (typeof item === "string") {
                handleString(item)
            } else if (typeof item === "number") {
                push(item, String(item))
            } else if (typeof item === "object") {
                const id = item.id ?? item.tagId ?? null
                const name = item.name ?? item.tagName ?? item.label ?? ""
                push(id, name)
            }
        })
    } else if (typeof raw === "number") {
        push(raw, String(raw))
    } else if (typeof raw === "object") {
        const id = raw.id ?? raw.tagId ?? null
        const name = raw.name ?? raw.tagName ?? raw.label ?? ""
        push(id, name)
    }

    return result
}

const mergeTagObjects = (...candidates) => {
    const combined = []
    const seen = new Set()
    candidates.forEach(candidate => {
        const list = normalizeTagObjects(candidate)
        list.forEach(tag => {
            const key = `${tag.id ?? ""}|${(tag.name ?? "").toLowerCase()}`
            if (seen.has(key)) return
            seen.add(key)
            combined.push(tag)
        })
    })
    return combined
}

const parseTags = (...sources) => {
    const tagObjects = mergeTagObjects(...sources)
    const tagNames = tagObjects.map(tag => tag.name).filter(Boolean)
    const tagNameMap = new Map()
    tagObjects.forEach(tag => {
        if (tag.id != null && tag.name) {
            tagNameMap.set(tag.id, tag.name)
        }
    })
    return { tagObjects, tagNames, tagNameMap }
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
    if (!base || !isValidAnimeId(base.id)) return null
    const releaseDate = formatDate(base.releaseDate)
    // 状态优先以 anime 表为准（包含下架 3），content 仅用来兜底
    const mergedStatus = base.status != null ? base.status : (meta?.status ?? null)
    return {
        id: base.id,
        title: pickTitle(meta, base),
        originalTitle: base.titleJp || base.titleEn || "",
        // 封面优先用 content 的 coverUrl；即便内容被逻辑删除，若有缓存也能保留图片
        cover: meta?.coverUrl || PLACEHOLDER_COVER,
        releaseDate,
        date: releaseDate,
        region: base.region || "",
        type: base.type || "",
        statusCode: mergedStatus,
        status: statusLabelMap.get(mergedStatus ?? -1) || "",
        totalEpisodes: base.totalEpisodes ?? 0,
    }
}

const pickSeasonTitle = (season, fallback = "本季新番") => {
    if (!season) return fallback
    if (season.title) return season.title
    const year = season.year ?? season.seasonYear
    const month = season.month ?? season.monthValue
    if (year && month) {
        return `${year}年${String(month).padStart(2, "0")}月新番`
    }
    const quarter = season.quarter ?? season.seasonQuarter ?? season.quarterIndex
    if (year && quarter) {
        const label = seasonQuarterLabelMap.get(Number(quarter)) || `Q${quarter}`
        return `${year}年${label}新番`
    }
    if (season.quarterLabel) return season.quarterLabel
    return fallback
}

const normalizeTypeInfo = (rawType, fallbackTag = "") => {
    if (!rawType && !fallbackTag) return { tag: "", className: "" }
    const typeKey = String(rawType || "").trim().toLowerCase()
    if (TYPE_TAG_CONFIG[typeKey]) {
        return TYPE_TAG_CONFIG[typeKey]
    }
    if (fallbackTag) {
        return {
            label: fallbackTag,
            className: fallbackTag.includes("续") ? "tag-continue" : "tag-new",
        }
    }
    return { label: "", className: "" }
}

const normalizeSeasonCardItem = (item, index = 0) => {
    if (!item) return null
    const id = item.id ?? item.animeId ?? item.contentId ?? item.workId ?? `anime-${index}`
    const cover = toAbsoluteUrl(item.cover || item.coverUrl || item.image || item.pic) || PLACEHOLDER_COVER
    const date = formatDate(item.releaseDate || item.date || item.publishTime)
    const desc = item.desc || item.summary || item.brief || item.description || ""
    const typeInfo = normalizeTypeInfo(item.type, item.tag)

    const weekday = item.weekday
    const weekdayLabels = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
    const weekdayLabel =
        typeof weekday === "number" && weekday >= 0 && weekday < weekdayLabels.length
            ? weekdayLabels[weekday]
            : ""

    let broadcastStatusLabel = ""
    let broadcastStatusClass = ""
    const status = (item.broadcastStatus || "").toLowerCase()
    if (status === "upcoming") {
        broadcastStatusLabel = "即将开播"
        broadcastStatusClass = "status-upcoming"
    } else if (status === "airing") {
        broadcastStatusLabel = "连载中"
        broadcastStatusClass = "status-airing"
    } else if (status === "completed") {
        broadcastStatusLabel = "已完结"
        broadcastStatusClass = "status-completed"
    }

    const latestEpisode = item.latestEpisode
    const totalEpisodes = item.totalEpisodes
    let episodeText = ""
    if (latestEpisode && totalEpisodes) {
        episodeText = `更新至第 ${latestEpisode} 话 / 共 ${totalEpisodes} 话`
    } else if (latestEpisode) {
        episodeText = `更新至第 ${latestEpisode} 话`
    } else if (totalEpisodes) {
        episodeText = `全 ${totalEpisodes} 话`
    }

    return {
        id,
        title: item.title || item.name || item.titleCn || item.titleJp || "未命名番剧",
        cover,
        date: date || item.releaseDate || item.dateText || "",
        desc,
        tag: item.tag ?? item.tagName ?? typeInfo.label,
        tagClass: item.tagClass ?? typeInfo.className ?? "",
        badge: item.badge ?? item.cornerTag ?? item.cornerText ?? item.badgeText ?? "",
        badgeClass: item.badgeClass ?? item.cornerClass ?? "",
        type: item.type || "",
        region: item.region || "",
        weekday,
        weekdayLabel,
        timeOfDay: item.timeOfDay || "",
        broadcastStatus: status || "",
        broadcastStatusLabel,
        broadcastStatusClass,
        latestEpisode: latestEpisode || null,
        totalEpisodes: totalEpisodes || null,
        episodeText,
        raw: item,
    }
}

const normalizeSeasonList = (list = []) => {
    if (!Array.isArray(list)) return []
    return list.map((item, idx) => normalizeSeasonCardItem(item, idx)).filter(Boolean)
}

export async function getSeasonAnimeConfig() {
    const res = await request.get("/portal/new-anime", { authMode: "none" })
    const payload = res?.data ?? res ?? {}
    const rawSeasons = Array.isArray(payload.seasons)
        ? payload.seasons
        : Array.isArray(payload.data?.seasons)
            ? payload.data.seasons
            : []

    const seasons = rawSeasons.map((season, index) => ({
        id: season?.id ?? season?.seasonId ?? season?.key ?? `season-${index}`,
        title: pickSeasonTitle(season),
        description: season?.description ?? season?.desc ?? "",
        list: normalizeSeasonList(season?.list ?? season?.items ?? season?.animeList ?? []),
        raw: season,
    })).filter(Boolean)

    const fallbackList = normalizeSeasonList(
        payload.fallbackList
        ?? payload.list
        ?? payload.items
        ?? payload.animeList
        ?? payload.data?.list
        ?? payload.data?.items
        ?? [],
    )

    let activeSeasonId = payload.seasonKey
        ?? payload.activeSeasonId
        ?? payload.currentSeasonId
        ?? payload.seasonId
        ?? payload.data?.activeSeasonId
        ?? payload.data?.currentSeasonId
        ?? null

    if (activeSeasonId && !seasons.some(season => season.id === activeSeasonId)) {
        activeSeasonId = null
    }

    const activeSeason = seasons.find(season => season.raw?.isCurrent)
        ?? seasons.find(season => season.id === activeSeasonId)
        ?? seasons[0]
        ?? null

    return {
        title: payload.title ?? payload.seasonTitle ?? activeSeason?.title ?? "本季新番",
        activeTitle: activeSeason?.title ?? payload.title ?? payload.seasonTitle ?? "本季新番",
        activeSeasonId: activeSeason?.id ?? null,
        activeList: activeSeason?.list?.length ? activeSeason.list : fallbackList,
        seasons,
        fallbackList,
    }
}

export async function getAnimeRanking() {
    const res = await request.get("/portal/anime-ranking", { authMode: "none" })
    const payload = res?.data ?? res ?? {}
    const mapItem = (item) => ({
        id: item.id,
        title: item.title || "未命名番剧",
        cover: toAbsoluteUrl(item.cover),
        extra: (item.extra != null && item.extra !== "") ? item.extra : (item.releaseDate ? `开播：${item.releaseDate}` : ""),
    })
    return {
        newRank: Array.isArray(payload.newRank) ? payload.newRank.map(mapItem) : [],
        hotRank: Array.isArray(payload.hotRank) ? payload.hotRank.map(mapItem) : [],
    }
}

export async function getAdminSeasonAnimeConfig() {
    const res = await adminRequest.get("/new-anime")
    return res?.data ?? res ?? {}
}

export async function saveAdminSeasonAnimeConfig(payload) {
    const res = await adminRequest.put("/new-anime", payload)
    return res?.data ?? res ?? {}
}

export async function setAdminActiveSeasonAnimeConfig(seasonId) {
    if (!seasonId) {
        throw new Error("缺少 seasonId")
    }
    const res = await adminRequest.put("/new-anime/active", { seasonId })
    return res?.data ?? res ?? {}
}

export async function deleteAdminSeasonAnimeConfig(seasonId) {
    if (!seasonId) {
        throw new Error("缺少 seasonId")
    }
    const res = await adminRequest.delete(`/new-anime/${seasonId}`)
    return res?.data ?? res ?? {}
}

export async function getAnimeList(params = {}) {
    const {
        page = 1,
        pageSize = 12,
        includeAll = false,
        kw,
        keyword,
        region,
        status,
        tagIds,
        tagId,
        tagNames,
        tagName,
        tags,
    } = params

    const query = {
        pageNum: page,
        pageSize,
        includeAll,
        keyword: kw ?? keyword,
        region,
        status,
    }

    const collectArrayParam = (value) => {
        const source = Array.isArray(value) ? value : (value === undefined || value === null ? [] : [value])
        return source
            .map(item => {
                if (item === undefined || item === null) return null
                if (typeof item === "string") {
                    const trimmed = item.trim()
                    return trimmed ? trimmed : null
                }
                return item
            })
            .filter(item => item !== null)
    }

    const collectedIds = [...new Set(collectArrayParam(tagIds || tagId))]
    const collectedNames = [...new Set(collectArrayParam(tagNames || tagName || tags))]

    if (collectedIds.length) {
        query.tagIds = collectedIds.join(",")
    }
    if (collectedNames.length) {
        query.tagNames = collectedNames.join(",")
    }

    // 兼容后端返回 { data: { records, total, ... } } 或 { records, total, ... }
    const res = await request.get("/anime", { params: query, authMode: "none" })
    const records = Array.isArray(res?.records)
        ? res.records
        : Array.isArray(res?.data?.records)
            ? res.data.records
            : []

    // content 元信息（拿标题/封面/内容状态）
    const metas = await Promise.all(records.map((record) => {
        const recordId = record?.anime?.id ?? record?.id ?? record?.contentId
        if (!isValidAnimeId(recordId)) return Promise.resolve(null)
        return fetchContentMeta(recordId)
    }))

    const items = records.map((record, idx) => {
        // 关键：后端是 { anime:{...} } 结构时取 anime；否则取自身
        const base = record.anime ?? record
        const det  = record.detail
        const baseId = base?.id ?? record?.id ?? record?.contentId
        if (!isValidAnimeId(baseId)) return null

        // 如果后端还把 region/type/... 放在顶层，也做一次兜底合并
        const mergedBase = {
            ...base,
            id: baseId,
            region: base?.region ?? record.region ?? "",
            type: base?.type ?? record.type ?? "",
            totalEpisodes: base?.totalEpisodes ?? record.totalEpisodes ?? 0,
            releaseDate: base?.releaseDate ?? record.releaseDate ?? "",
            status: base?.status ?? record.status ?? null,
        }

        // 用 detail 的信息兜底可选字段（非必须）
        const mergedDetail = det || {}

        const { tagObjects, tagNames } = parseTags(
            record.tags,
            record.tagList,
            mergedDetail.tagObjects,
            mergedDetail.tagList,
            mergedDetail.tags,
            metas[idx]?.tagObjects,
            metas[idx]?.tags,
        )
        if (metas[idx]) {
            metas[idx].tagObjects = tagObjects.map(tag => ({ ...tag }))
            metas[idx].tags = [...tagNames]
        }

        return {
            ...mapAnimeBase(mergedBase, metas[idx]),
            // 下面这些用于后续弹窗编辑时可直接复用
            summary: mergedDetail.summary || "",
            tags: tagNames,
            tagObjects,
        }
    }).filter(Boolean)

    return {
        items,
        total: res?.total ?? res?.data?.total ?? records.length,
        page: res?.current ?? res?.data?.current ?? page,
        pageSize: res?.size ?? res?.data?.size ?? pageSize,
    }
}


export async function getAnimeDetail(id) {
    if (!isValidAnimeId(id)) throw new Error("番剧ID无效")
    const animeId = String(id).trim()
    const res = await request.get(`/anime/${animeId}`, { authMode: "none" })
    const base = res?.base ?? res
    if (!isValidAnimeId(base?.id)) {
        throw new Error("番剧不存在或已下架")
    }
    const detail = res?.detail ?? null
    const meta = await fetchContentMeta(base.id)
    const mapped = mapAnimeBase(base, meta)
    if (!mapped) {
        throw new Error("番剧不存在或已下架")
    }
    const releaseDate = mapped?.releaseDate || ""
    const { tagObjects, tagNames } = parseTags(
        res?.tags,
        res?.tagList,
        detail?.tagObjects,
        detail?.tagList,
        detail?.tags,
        meta?.tagObjects,
        meta?.tags,
    )
    if (meta) {
        meta.tagObjects = tagObjects.map(tag => ({ ...tag }))
        meta.tags = [...tagNames]
        contentCache.set(base.id, meta)
    }
    return {
        ...mapped,
        titleCn: base?.titleCn || "",
        titleJp: base?.titleJp || "",
        titleEn: base?.titleEn || "",
        type: base?.type || mapped?.type || "",
        totalEpisodes: base?.totalEpisodes ?? mapped?.totalEpisodes ?? 0,
        region: base?.region || mapped?.region || "",
        summary: detail?.summary || "暂无简介",
        tags: tagNames,
        tagObjects,
        staff: buildStaff(detail),
        seasonYear: releaseDate ? releaseDate.slice(0, 4) : "",
        seasonQuarter: calcQuarter(releaseDate),
        director: detail?.director || "",
        producer: detail?.producer || "",
        studio: detail?.studio || "",
        mainCharacters: detail?.mainCharacters || "",
        mainCv: detail?.mainCv || "",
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

const mapEpisodeEntry = (ep = {}) => {
    const publish = ep.publishTime || ep.scheduledPublishTime
    return {
        id: ep.id,
        epNo: ep.epNo,
        title: ep.title,
        duration: ep.durationSeconds ?? ep.duration ?? null,
        // 前端展示用的发布时间：优先实际 publishTime，其次 scheduledPublishTime
        publishTime: formatDateTime(publish),
        // 额外保留定时发布时间字段，供表格 Tag 与编辑弹窗使用
        scheduledPublishTime: formatDateTime(ep.scheduledPublishTime),
        status: ep.status,
        sources: Array.isArray(ep.sources) ? ep.sources.map(mapMediaSource) : [],
        subtitles: Array.isArray(ep.subtitles) ? ep.subtitles : [],
        rawPublishTime: ep.publishTime,
        rawScheduledPublishTime: ep.scheduledPublishTime,
    }
}


export async function getAnimeEpisodes(animeId) {
    if (!animeId) return []
    try {
        const res = await request.get(`/anime/${animeId}/episodes`, { authMode: "none" })
        const normalized = unwrap(res)
        const list = Array.isArray(normalized)
            ? normalized
            : Array.isArray(normalized?.data)
                ? normalized.data
                : Array.isArray(res?.data)
                    ? res.data
                    : []
        if (list.length) {
            return list.map(mapEpisodeEntry)
        }
    } catch (error) {
        console.warn("从番剧接口获取分集失败，尝试回退", error)
    }

    try {
        const [episodesRes, mediaRes] = await Promise.all([
            request.get(`/video/${animeId}/episodes`, { authMode: "none" }).catch(() => []),
            request.get(`/video/${animeId}/media`, { authMode: "none" }).catch(() => []),
        ])
        const normalizedEpisodes = unwrap(episodesRes)
        const normalizedMedia = unwrap(mediaRes)
        const episodes = Array.isArray(normalizedEpisodes)
            ? normalizedEpisodes
            : Array.isArray(normalizedEpisodes?.data)
                ? normalizedEpisodes.data
                : Array.isArray(episodesRes?.data)
                    ? episodesRes.data
                    : []
        const mediaList = Array.isArray(normalizedMedia)
            ? normalizedMedia
            : Array.isArray(normalizedMedia?.data)
                ? normalizedMedia.data
                : Array.isArray(mediaRes?.data)
                    ? mediaRes.data
                    : []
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


// === 新增：统一把后端可能返回 {code,data} 或直接 data 两种情况，压成数据本体 ===
function unwrap(res) {
    // 兼容 { code:200, data:... } | { records:... } | 纯数组/对象
    if (res && typeof res === "object" && "code" in res) {
        if (res.code !== 200) throw new Error(res.message || "服务器返回异常")
        return res.data
    }
    return res
}

export async function getVideoDetail(id) {
    if (!id) throw new Error("缺少视频ID")
    const [video, meta] = await Promise.all([
        request.get(`/video/${id}`, { authMode: "none" }),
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

// === 替换：getVideoList，容错不同后端分页字段 ===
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
        authMode: "none",
    })
    const body = unwrap(res)
    const records = Array.isArray(body?.records) ? body.records
        : Array.isArray(res?.records) ? res.records
            : Array.isArray(body) ? body
                : []
    const metas = await Promise.all(records.map(r => fetchContentMeta(r.id)))
    const items = records.map((record, idx) => ({
        id: record.id,
        animeId: record.id, // 后端 video.id == content.id 的设计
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
        total: body?.total ?? res?.total ?? records.length,
        page: body?.current ?? res?.current ?? page,
        pageSize: body?.size ?? res?.size ?? pageSize,
    }
}

export async function createAnime(payload) {
    return request.post("/anime", payload)
}

export async function updateAnime(id, payload) {
    const res = await request.put(`/anime/${id}`, payload)
    if (id != null) {
        contentCache.delete(id)
    }
    return res
}

export async function deleteAnime(id) {
    const res = await request.delete(`/anime/${id}`)
    if (id != null) {
        contentCache.delete(id)
    }
    return res
}

/** 管理端删除番剧：走 /admin/anime/{id}，仅校验管理员 Token，避免 401 用户未登录。 */
export async function deleteAnimeAdmin(id) {
    const res = await adminRequest.delete(`/anime/${id}`)
    if (id != null) {
        contentCache.delete(id)
    }
    return res
}

export async function setAnimeShelfStatusAdmin(id, online) {
    if (!id) throw new Error("缺少番剧ID")
    const res = await adminRequest.put(`/anime/${id}/shelf`, { online: !!online })
    // 不清空 contentCache，这样逻辑删除后依然可以复用旧的封面地址
    return res
}

export async function getAnimeWeeklySchedule(animeId) {
    if (!animeId) return []
    const res = await request.get(`/anime/${animeId}/weekly-schedule`, { authMode: "none" })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
}

export async function updateAnimeWeeklySchedule(animeId, items) {
    if (!animeId) throw new Error("缺少番剧ID")
    return request.put(`/anime/${animeId}/weekly-schedule`, {
        items: Array.isArray(items) ? items : [],
    })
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

export async function reorderVideoEpisodes(contentId, payload) {
    return request.put(`/video/${contentId}/episodes/order`, payload)
}

export async function deleteVideoEpisode(episodeId) {
    return request.delete(`/video/episodes/${episodeId}`)
}


export async function resendAnimeEpisodeNotify(animeId, epNo, force = true) {
    if (!animeId) throw new Error("缺少番剧ID")
    if (!epNo) throw new Error("缺少集数")
    return request.post(`/admin/anime/${animeId}/episodes/${epNo}/notify`, null, {
        params: { force },
    })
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

// === 替换：getVideoMediaList，兼容 {code,data} 包装 ===
export async function getVideoMediaList(contentId, episodeId) {
    const res = await request.get(`/video/${contentId}/media`, { params: { episodeId }, authMode: "none" })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
}

export async function getTranscodeProgress(contentId, episodeId) {
    const res = await request.get(`/video/${contentId}/transcode/progress`, { params: { episodeId }, authMode: "none" })
    return unwrap(res) || []
}

export { fetchContentMeta as getContentMeta, toAbsoluteUrl }

// === 替换：uploadCover，返回 data 字段（字符串URL或相对路径） ===
export async function uploadCover({ file, type, contentId, title }) {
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
    // 允许后端返回相对路径，前端回显时用 toAbsoluteUrl 再转绝对
    return { code: 200, message: "OK", data }
}

// === 替换：uploadVideoFile，支持进度 onProgress 回调 ===
export async function uploadVideoFile({ file, animeId, episodeNo, quality, durationSeconds, onProgress }) {
    if (!file) throw new Error("缺少上传文件")
    if (!animeId) throw new Error("缺少番剧ID")
    if (!episodeNo) throw new Error("缺少集数")
    const formData = new FormData()
    formData.append("file", file)
    formData.append("animeId", animeId)   // 后端参数名保留
    formData.append("episodeNo", episodeNo)
    if (quality) formData.append("quality", quality)
    if (durationSeconds != null) formData.append("durationSeconds", durationSeconds)

    const res = await request.post("/video/upload/file", formData, {
        headers: { "Content-Type": "multipart/form-data" },
        onUploadProgress: (e) => {
            if (onProgress && e?.total) {
                onProgress(Math.round((e.loaded / e.total) * 100))
            }
        },
    })
    const data = unwrap(res)
    return { code: 200, message: "OK", data }  // data 应该是 /video/... 的相对路径
}
