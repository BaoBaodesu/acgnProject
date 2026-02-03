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

export const deleteAdminPlaylist = (id) =>
  request.delete(`/admin/music/playlists/${id}`)

export const saveAdminPlaylistTracks = (id, items) =>
  request.put(`/admin/music/playlists/${id}/tracks`, items).then(unwrap)

export const fetchAdminAlbums = (params = {}) =>
  request.get('/admin/music/albums', { params }).then(normalizeList)

export const createAdminAlbum = (payload) =>
  request.post('/admin/music/albums', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    artistName: payload?.artistName,
    label: payload?.label,
    status: payload?.status,
    trackIds: payload?.trackIds,
  }).then(unwrap)

export const updateAdminAlbum = (id, payload) =>
  request.put(`/admin/music/albums/${id}`, {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    artistName: payload?.artistName,
    label: payload?.label,
    status: payload?.status,
    trackIds: payload?.trackIds,
  }).then(unwrap)

export const deleteAdminAlbum = (id) =>
  request.delete(`/admin/music/albums/${id}`)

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
