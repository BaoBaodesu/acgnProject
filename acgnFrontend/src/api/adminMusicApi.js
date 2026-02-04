import request from '@/api/request'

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
  request.get('/admin/music/tracks', { params }).then(normalizeList)

export const createAdminTrack = (payload) =>
  request.post('/admin/music/tracks', {
    title: payload?.title,
    coverUrl: payload?.coverUrl,
    albumId: payload?.albumId,
    albumName: payload?.albumName,
    artistIds: payload?.artistIds,
    artistName: payload?.artistName,
    durationSeconds: payload?.durationSeconds,
    description: payload?.description,
    status: payload?.status,
    tagIds: payload?.tagIds,
  }).then(unwrap)

export const updateAdminTrack = (id, payload) =>
  request.put(`/admin/music/tracks/${id}`, payload).then(unwrap)

export const deleteAdminTrack = (id) =>
  request.delete(`/admin/music/tracks/${id}`)

export const uploadTrackSource = (id, file, masterLevel) => {
  const formData = new FormData()
  formData.append('file', file)
  if (masterLevel !== undefined && masterLevel !== null && masterLevel !== '') {
    formData.append('masterLevel', masterLevel)
  }
  return request.post(`/admin/music/tracks/${id}/sources`, formData).then(unwrap)
}

export function fetchAdminTrackSources(trackId) {
  return request.get(`/admin/music/tracks/${trackId}/sources`).then(normalizeList)
}

export function deleteAdminTrackSource(sourceId) {
  return request.delete(`/admin/music/sources/${sourceId}`).then(unwrap)
}

export function setAdminTrackPrimarySource(trackId, sourceId) {
  return request.put(`/admin/music/tracks/${trackId}/sources/${sourceId}/primary`).then(unwrap)
}

export const fetchAdminPlaylists = (params = {}) =>
  request.get('/admin/music/playlists', { params }).then(normalizeList)

export const createAdminPlaylist = (payload) =>
  request.post('/admin/music/playlists', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    tags: payload?.tags,
    status: payload?.status,
    type: payload?.type,
    isPublic: payload?.isPublic,
    trackIds: payload?.trackIds,
  }).then(unwrap)

export const updateAdminPlaylist = (id, payload) =>
  request.put(`/admin/music/playlists/${id}`, {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    tags: payload?.tags,
    status: payload?.status,
    type: payload?.type,
    isPublic: payload?.isPublic,
    trackIds: payload?.trackIds,
  }).then(unwrap)

export const deleteAdminPlaylist = async (id) => {
  const res = await request.delete(`/admin/music/playlists/${id}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除歌单失败')
  }
  return res
}

export const saveAdminPlaylistTracks = (id, items) =>
  request.put(`/admin/music/playlists/${id}/tracks`, items).then(unwrap)

export const fetchAdminAlbums = (params = {}) =>
  request.get('/admin/music/albums', { params }).then(normalizeList)

export const createAdminAlbum = (payload) =>
  request.post('/admin/music/albums', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: normalizeCoverUrl(payload?.coverUrl),
    description: payload?.description,
    artistName: payload?.artistName,
    label: payload?.label,
    status: payload?.status,
    trackIds: payload?.trackIds,
  }).then(unwrap)

export const updateAdminAlbum = (id, payload = {}) => {
  const data = {
    title: payload?.title ?? payload?.name ?? '',
    description: payload?.description,
    artistName: payload?.artistName,
    label: payload?.label,
    status: payload?.status,
    trackIds: payload?.trackIds,
  }

  if (Object.prototype.hasOwnProperty.call(payload, 'coverUrl')) {
    data.coverUrl = normalizeCoverUrl(payload.coverUrl)
  }

  return request.put(`/admin/music/albums/${id}`, data).then(unwrap)
}

export const deleteAdminAlbum = async (id) => {
  const res = await request.delete(`/admin/music/albums/${id}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除专辑失败')
  }
  return res
}

export const fetchMusicTags = () =>
  request.get('/tag').then(unwrap)

export function uploadMusicCover(file) {
    const form = new FormData()
    form.append('file', file)
    return request({
        url: '/admin/music/cover/upload',
        method: 'POST',
        data: form,
    }).then(unwrap)
}

export function fetchAdminAlbumTracks(albumId) {
    return request.get(`/admin/music/albums/${albumId}/tracks`).then(res => {
        const data = unwrap(res)
        if (Array.isArray(data)) {
            return { items: data, total: data.length }
        }
        return { items: [], total: 0 }
    })
}

export function updateAdminAlbumTracks(albumId, trackIds) {
    return request.put(`/admin/music/albums/${albumId}/tracks`, trackIds).then(unwrap)
}

export function updateAdminAlbumTrackOrder(albumId, trackIds) {
    return request.put(`/admin/music/albums/${albumId}/tracks/order`, trackIds).then(unwrap)
}

export function removeAdminAlbumTrack(albumId, trackId) {
    return request.delete(`/admin/music/albums/${albumId}/tracks/${trackId}`).then(unwrap)
}
