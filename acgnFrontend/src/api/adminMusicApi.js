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
  request.put(`/admin/music/tracks/${encodeURIComponent(String(id))}`, {
    ...payload,
    albumId: payload?.albumId != null ? String(payload.albumId) : payload?.albumId,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(value => String(value)) : payload?.artistIds,
    tagIds: Array.isArray(payload?.tagIds) ? payload.tagIds.map(value => String(value)) : payload?.tagIds,
  }).then(unwrap)

export const setTrackArtists = (trackId, artistIds) =>
  request.put(`/admin/music/tracks/${encodeURIComponent(String(trackId))}/artists`,
    (artistIds || []).map(id => String(id))
  ).then(unwrap)

export const fetchTrackArtists = (trackId) =>
  request.get(`/admin/music/tracks/${encodeURIComponent(String(trackId))}/artists`).then(normalizeList)

export const deleteAdminTrack = (id) =>
  request.delete(`/admin/music/tracks/${encodeURIComponent(String(id))}`)

export const uploadTrackSource = (id, file, masterLevel) => {
  const formData = new FormData()
  formData.append('file', file)
  if (masterLevel !== undefined && masterLevel !== null && masterLevel !== '') {
    formData.append('masterLevel', masterLevel)
  }
  return request.post(`/admin/music/tracks/${encodeURIComponent(String(id))}/sources`, formData).then(unwrap)
}

export function fetchAdminTrackSources(trackId) {
  return request.get(`/admin/music/tracks/${encodeURIComponent(String(trackId))}/sources`).then(normalizeList)
}

export function deleteAdminTrackSource(sourceId) {
  return request.delete(`/admin/music/sources/${encodeURIComponent(String(sourceId))}`).then(unwrap)
}

export function setAdminTrackPrimarySource(trackId, sourceId) {
  return request.put(`/admin/music/tracks/${encodeURIComponent(String(trackId))}/sources/${encodeURIComponent(String(sourceId))}/primary`).then(unwrap)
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
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(id => String(id)) : undefined,
  }).then(unwrap)

export const updateAdminPlaylist = (id, payload) =>
  request.put(`/admin/music/playlists/${encodeURIComponent(String(id))}`, {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: payload?.coverUrl,
    description: payload?.description,
    tags: payload?.tags,
    status: payload?.status,
    type: payload?.type,
    isPublic: payload?.isPublic,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(value => String(value)) : undefined,
  }).then(unwrap)

export const deleteAdminPlaylist = async (id) => {
  const res = await request.delete(`/admin/music/playlists/${encodeURIComponent(String(id))}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除歌单失败')
  }
  return res
}

export const saveAdminPlaylistTracks = (id, items) =>
  request.put(`/admin/music/playlists/${encodeURIComponent(String(id))}/tracks`, (items || []).map(item => ({
    ...item,
    contentId: item?.contentId != null ? String(item.contentId) : item?.contentId,
  }))).then(unwrap)

export const fetchAdminAlbums = (params = {}) =>
  request.get('/admin/music/albums', { params }).then(normalizeList)

export const fetchAdminArtists = (params = {}) => {
  const pageNo = params.pageNo ?? params.page ?? params.pageNum
  return request.get('/admin/music/artists', {
    params: {
      ...params,
      pageNo,
    },
  }).then(normalizeList)
}

export const createAdminArtist = (payload) =>
  request.post('/admin/music/artists', {
    name: payload?.name,
    avatar: payload?.avatar,
    description: payload?.description,
    birthDate: payload?.birthDate,
    nationality: payload?.nationality,
    type: payload?.type,
  }).then(unwrap)

export const updateAdminArtist = (id, payload) =>
  request.put(`/admin/music/artists/${encodeURIComponent(String(id))}`, {
    name: payload?.name,
    avatar: payload?.avatar,
    description: payload?.description,
    birthDate: payload?.birthDate,
    nationality: payload?.nationality,
    type: payload?.type,
  }).then(unwrap)

export const deleteAdminArtist = (id) =>
  request.delete(`/admin/music/artists/${encodeURIComponent(String(id))}`).then(unwrap)

export const createAdminAlbum = (payload) =>
  request.post('/admin/music/albums', {
    title: payload?.title ?? payload?.name ?? '',
    coverUrl: normalizeCoverUrl(payload?.coverUrl),
    description: payload?.description,
    artistName: payload?.artistName,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(id => String(id)) : undefined,
    label: payload?.label,
    status: payload?.status,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(id => String(id)) : undefined,
  }).then(unwrap)

export const updateAdminAlbum = (id, payload = {}) => {
  const data = {
    title: payload?.title ?? payload?.name ?? '',
    description: payload?.description,
    artistName: payload?.artistName,
    artistIds: Array.isArray(payload?.artistIds) ? payload.artistIds.map(value => String(value)) : payload?.artistIds,
    label: payload?.label,
    status: payload?.status,
    trackIds: Array.isArray(payload?.trackIds) ? payload.trackIds.map(value => String(value)) : undefined,
  }

  if (Object.prototype.hasOwnProperty.call(payload, 'coverUrl')) {
    data.coverUrl = normalizeCoverUrl(payload.coverUrl)
  }

  return request.put(`/admin/music/albums/${encodeURIComponent(String(id))}`, data).then(unwrap)
}

export const deleteAdminAlbum = async (id) => {
  const res = await request.delete(`/admin/music/albums/${encodeURIComponent(String(id))}`)
  if (!res || res.code !== 200) {
    throw new Error(res?.message || '删除专辑失败')
  }
  return res
}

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
    return request({
        url: '/admin/music/cover/upload',
        method: 'POST',
        data: form,
    }).then(unwrap)
}

export function uploadArtistAvatar(file) {
    const form = new FormData()
    form.append('file', file)
    return request({
        url: '/admin/music/artists/avatar/upload',
        method: 'POST',
        data: form,
    }).then(unwrap)
}

export function fetchAdminAlbumTracks(albumId) {
    return request.get(`/admin/music/albums/${encodeURIComponent(String(albumId))}/tracks`).then(res => {
        const data = unwrap(res)
        if (Array.isArray(data)) {
            return { items: data, total: data.length }
        }
        return { items: [], total: 0 }
    })
}

export function updateAdminAlbumTracks(albumId, trackIds) {
    return request.put(`/admin/music/albums/${encodeURIComponent(String(albumId))}/tracks`, {
        ids: (trackIds || []).map(value => String(value)),
    }).then(unwrap)
}

export function updateAdminAlbumTrackOrder(albumId, trackIds) {
    return request.put(`/admin/music/albums/${encodeURIComponent(String(albumId))}/tracks/order`, (trackIds || []).map(value => String(value))).then(unwrap)
}

export function removeAdminAlbumTrack(albumId, trackId) {
    return request.delete(`/admin/music/albums/${encodeURIComponent(String(albumId))}/tracks/${encodeURIComponent(String(trackId))}`).then(unwrap)
}
