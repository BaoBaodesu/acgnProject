import request from '@/api/request.js'

export function fetchMusicPage(params: any) {
  return request.get('/admin/music/tracks', { params })
}

export function createTrack(data: any) {
  return request.post('/admin/music/tracks', data)
}

export function updateTrack(id: number, data: any) {
  return request.put(`/admin/music/tracks/${id}`, data)
}

export function deleteTrack(id: number) {
  return request.delete(`/admin/music/tracks/${id}`)
}

export function deleteTracksBatch(ids: number[]) {
  return request.delete('/admin/music/tracks', { data: { ids } })
}

export function uploadTrackSource(id: number, file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post(`/admin/music/tracks/${id}/sources`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function fetchPlaylistPage(params: any) {
  return request.get('/admin/music/playlists', { params })
}

export function savePlaylist(data: any) {
  if (data?.id) {
    return request.put(`/admin/music/playlists/${data.id}`, data)
  }
  return request.post('/admin/music/playlists', data)
}

export function fetchAlbumPage(params: any) {
  return request.get('/admin/music/albums', { params })
}

export function saveAlbum(data: any) {
  if (data?.id) {
    return request.put(`/admin/music/albums/${data.id}`, data)
  }
  return request.post('/admin/music/albums', data)
}
