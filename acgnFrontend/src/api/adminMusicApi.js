import request from '@/api/request'
import { adminRequest } from '@/api/adminRequest'

const unwrap = (res) => {
  if (res && typeof res === 'object' && 'code' in res) {
    if (res.code !== 200) {
      throw new Error(res.message || '服务器返回异常')
    }
    return res.data
  }
  return res
}

const normalizeList = (res) => {
  const data = unwrap(res)
  if (Array.isArray(data)) {
    return { items: data, total: data.length }
  }
  if (!data || typeof data !== 'object') {
    return { items: [], total: 0 }
  }
  const items = data.records || data.list || data.items || []
  const fallbackTotal = Array.isArray(items) ? items.length : 0
  return {
    items: Array.isArray(items) ? items : [],
    total: data.total ?? data.count ?? data.totalCount ?? (fallbackTotal > 0 ? fallbackTotal : 0),
  }
}

const normalizePageParams = (params = {}) => {
  const pageNo = params.pageNo ?? params.page ?? params.pageNum
  return {
    ...params,
    pageNo,
  }
}

export const normalizeCoverUrl = (value) => {
  if (!value) {
    return ''
  }
  if (typeof value === 'string') {
    return value
  }
  if (typeof value.url === 'string') {
    return value.url
  }
  if (typeof value.data === 'string') {
    return value.data
  }
  if (value.data && typeof value.data.url === 'string') {
    return value.data.url
  }
  if (value.response) {
    if (typeof value.response === 'string') {
      return value.response
    }
    if (typeof value.response.data === 'string') {
      return value.response.data
    }
    if (value.response.data && typeof value.response.data.url === 'string') {
      return value.response.data.url
    }
  }
  return ''
}

export const fetchAdminTracks = (params = {}) =>
  adminRequest.get('/music/tracks', { params: normalizePageParams(params) }).then(normalizeList)

export const createAdminTrack = (payload) =>
  adminRequest.post('/music/tracks', {
    title: payload?.title,
    coverUrl: payload?.coverUrl,
    albumId: payload?.albumId != null ? String(payload.albumId) : undefined,
    albumName: payload?.albumName,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(id => String(id)) : undefined,
    artistName: payload?.artistName,
    durationSeconds: payload?.durationSeconds,
    description: payload?.description,
    status: payload?.status,
    tagIds: Array.isArray(payload?.tagIds) ? payload.tagIds.map(id => String(id)) : undefined,
  }).then(unwrap)

export const updateAdminTrack = (id, payload) =>
  adminRequest.put(`/music/tracks/${encodeURIComponent(String(id))}`, {
    ...payload,
    albumId: payload?.albumId != null ? String(payload.albumId) : payload?.albumId,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(value => String(value)) : payload?.artistIds,
    tagIds: Array.isArray(payload?.tagIds) ? payload.tagIds.map(value => String(value)) : payload?.tagIds,
  }).then(unwrap)

export const setTrackArtists = (trackId, artistIds) =>
  adminRequest.put(`/music/tracks/${encodeURIComponent(String(trackId))}/artists`,
    (artistIds || []).map(id => String(id))
  ).then(unwrap)

export const fetchTrackArtists = (trackId) =>
  adminRequest.get(`/music/tracks/${encodeURIComponent(String(trackId))}/artists`).then(normalizeList)

export const deleteAdminTrack = (id) =>
  adminRequest.delete(`/music/tracks/${encodeURIComponent(String(id))}`)

export const uploadTrackSource = (id, file, masterLevel) => {
  const formData = new FormData()
  formData.append('file', file)
  if (masterLevel !== undefined && masterLevel !== null && masterLevel !== '') {
    formData.append('masterLevel', masterLevel)
  }
  return adminRequest.post(`/music/tracks/${encodeURIComponent(String(id))}/sources`, formData).then(unwrap)
}

export const uploadTrackLyrics = (id, file) => {
  const formData = new FormData()
  formData.append('file', file)
  return adminRequest.post(`/music/tracks/${encodeURIComponent(String(id))}/lyrics`, formData).then(unwrap)
}

export const startTrackSourceUploadTask = (id, file, masterLevel, onProgress) => {
  const formData = new FormData()
  formData.append('file', file)
  if (masterLevel !== undefined && masterLevel !== null && masterLevel !== '') {
    formData.append('masterLevel', masterLevel)
  }
  return adminRequest.post(`/music/tracks/${encodeURIComponent(String(id))}/sources`, formData, {
    timeout: 0,
    onUploadProgress: (event) => {
      if (onProgress && event?.total) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    },
  }).then(unwrap)
}

export const getTrackSourceUploadTaskStatus = (taskId) =>
  adminRequest.get(`/music/uploads/${encodeURIComponent(String(taskId))}`).then(unwrap)

export function fetchAdminTrackSources(trackId) {
  return adminRequest.get(`/music/tracks/${encodeURIComponent(String(trackId))}/sources`).then(normalizeList)
}

export function deleteAdminTrackSource(sourceId) {
  return adminRequest.delete(`/music/sources/${encodeURIComponent(String(sourceId))}`).then(unwrap)
}

export function setAdminTrackPrimarySource(trackId, sourceId) {
  return adminRequest.put(`/music/tracks/${encodeURIComponent(String(trackId))}/sources/${encodeURIComponent(String(sourceId))}/primary`).then(unwrap)
}

export const fetchAdminPlaylists = (params = {}) =>
  adminRequest.get('/music/playlists', { params: normalizePageParams(params) }).then(normalizeList)

export const createAdminPlaylist = (payload) =>
  adminRequest.post('/music/playlists', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    tags: payload?.tags,
    status: payload?.status,
    type: payload?.type,
    isPublic: payload?.isPublic,
    isFeatured: payload?.isFeatured,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(id => String(id)) : undefined,
  }).then(unwrap)

export const updateAdminPlaylist = (id, payload) =>
  adminRequest.put(
    `/music/playlists/${encodeURIComponent(String(id))}`,
    Object.fromEntries(Object.entries({
      title: payload?.title ?? payload?.name,
      coverUrl: payload?.coverUrl,
      description: payload?.description,
      tags: payload?.tags,
      status: payload?.status,
      type: payload?.type,
      isPublic: payload?.isPublic,
      isFeatured: payload?.isFeatured,
      trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(value => String(value)) : undefined,
    }).filter(([, value]) => value !== undefined))
  ).then(unwrap)

export const deleteAdminPlaylist = async (id) => {
  const res = await adminRequest.delete(`/music/playlists/${encodeURIComponent(String(id))}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除歌单失败')
  }
  return res
}

export const saveAdminPlaylistTracks = (id, items) =>
  adminRequest.put(`/music/playlists/${encodeURIComponent(String(id))}/tracks`, (items || []).map(item => ({
    ...item,
    contentId: item?.contentId != null ? String(item.contentId) : item?.contentId,
  }))).then(unwrap)

export const fetchAdminAlbums = (params = {}) =>
  adminRequest.get('/music/albums', { params: normalizePageParams(params) }).then(normalizeList)

export const fetchAdminArtists = (params = {}) => {
  const pageNo = params.pageNo ?? params.page ?? params.pageNum
  return adminRequest.get('/music/artists', {
    params: {
      ...params,
      pageNo,
    },
  }).then(normalizeList)
}

export const createAdminArtist = (payload) =>
  adminRequest.post('/music/artists', {
    name: payload?.name,
    avatar: payload?.avatar,
    description: payload?.description,
    birthDate: payload?.birthDate,
    nationality: payload?.nationality,
    type: payload?.type,
  }).then(unwrap)

export const updateAdminArtist = (id, payload) =>
  adminRequest.put(`/music/artists/${encodeURIComponent(String(id))}`, {
    name: payload?.name,
    avatar: payload?.avatar,
    description: payload?.description,
    birthDate: payload?.birthDate,
    nationality: payload?.nationality,
    type: payload?.type,
  }).then(unwrap)

export const deleteAdminArtist = (id) =>
  adminRequest.delete(`/music/artists/${encodeURIComponent(String(id))}`).then(unwrap)

export const createAdminAlbum = (payload) =>
  adminRequest.post('/music/albums', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: normalizeCoverUrl(payload?.coverUrl),
    description: payload?.description,
    artistName: payload?.artistName,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(id => String(id)) : undefined,
    label: payload?.label,
    status: payload?.status,
    isFeatured: payload?.isFeatured,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(id => String(id)) : undefined,
  }).then(unwrap)

export const updateAdminAlbum = (id, payload = {}) => {
  const data = {
    description: payload?.description,
    artistName: payload?.artistName,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(value => String(value)) : payload?.artistIds,
    label: payload?.label,
    status: payload?.status,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(value => String(value)) : undefined,
  }

  if (payload?.title != null || payload?.name != null) {
    data.title = (payload?.title ?? payload?.name ?? '').toString().trim()
  }
  if (Object.prototype.hasOwnProperty.call(payload, 'coverUrl')) {
    data.coverUrl = normalizeCoverUrl(payload.coverUrl)
  }
  if (Object.prototype.hasOwnProperty.call(payload, 'isFeatured')) {
    data.isFeatured = !!payload.isFeatured
  }
  return adminRequest.put(`/music/albums/${encodeURIComponent(String(id))}`, data).then(unwrap)
}

export const deleteAdminAlbum = async (id) => {
  const res = await adminRequest.delete(`/music/albums/${encodeURIComponent(String(id))}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除专辑失败')
  }
  return res
}

export const fetchFeaturedAlbumsForDiscover = () =>
  adminRequest.get('/music/albums/featured').then(normalizeList)

export const fetchMusicTags = () =>
  request.get('/tag').then(unwrap)

export const searchArtists = (keyword) =>
  request.get('/person/search', {
    params: {
      keyword: keyword || undefined,
      pageNo: 1,
      pageSize: 20,
    },
  }).then(normalizeList)

export function uploadMusicCover(file) {
    const form = new FormData()
    form.append('file', file)
    return adminRequest({
        url: '/music/cover/upload',
        method: 'POST',
        data: form,
    }).then(unwrap)
}

export function uploadArtistAvatar(file, artistId) {
    const form = new FormData()
    form.append('file', file)
    form.append('artistId', String(artistId))
    return adminRequest({
        url: '/music/artists/avatar/upload',
        method: 'POST',
        data: form,
    }).then(unwrap)
}

export function fetchAdminAlbumTracks(albumId) {
    return adminRequest.get(`/music/albums/${encodeURIComponent(String(albumId))}/tracks`).then(res => {
        const data = unwrap(res)
        if (Array.isArray(data)) {
            return { items: data, total: data.length }
        }
        return { items: [], total: 0 }
    })
}

export function updateAdminAlbumTracks(albumId, trackIds) {
    return adminRequest.put(`/music/albums/${encodeURIComponent(String(albumId))}/tracks`, {
        ids: (trackIds || []).map(value => String(value)),
    }).then(unwrap)
}

export function updateAdminAlbumTrackOrder(albumId, trackIds) {
    return adminRequest.put(`/music/albums/${encodeURIComponent(String(albumId))}/tracks/order`, (trackIds || []).map(value => String(value))).then(unwrap)
}

export function removeAdminAlbumTrack(albumId, trackId) {
    return adminRequest.delete(`/music/albums/${encodeURIComponent(String(albumId))}/tracks/${encodeURIComponent(String(trackId))}`).then(unwrap)
}
