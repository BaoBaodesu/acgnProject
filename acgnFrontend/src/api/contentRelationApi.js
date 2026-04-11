import request from '@/api/request'

export function getContentRelations(contentId) {
  return request.get(`/content/${contentId}/relations`, { authMode: 'none' })
}

export function setContentRelation(sourceId, sourceType, targetId, targetType) {
  return request.post('/admin/content/relation', { sourceId, sourceType, targetId, targetType })
}

export function removeContentRelation(sourceId, sourceType, targetType) {
  return request.delete('/admin/content/relation', {
    params: { sourceId, sourceType, targetType },
  })
}

export function searchContent(keyword, contentType, pageNo = 1, pageSize = 8) {
  return request.get('/admin/content/search', { params: { keyword, contentType, pageNo, pageSize } })
}

export function getAlbumRelatedArtists(albumId) {
  return request.get(`/music/album/${albumId}/related-artists`)
}

export function adminGetAlbumArtists(albumId) {
  return request.get(`/admin/music/album/${albumId}/artists`)
}

export function adminAddAlbumArtist(albumId, personId) {
  return request.post(`/admin/music/album/${albumId}/artist`, null, { params: { personId } })
}

export function adminRemoveAlbumArtist(albumId, personId) {
  return request.delete(`/admin/music/album/${albumId}/artist/${personId}`)
}

export function searchPerson(keyword) {
  return request.get('/person/search', { params: { keyword, pageSize: 20 } })
}

export const CONTENT_TYPE = {
  ANIME: 1,
  VIDEO: 2,
  COMIC: 3,
  NOVEL: 4,
  GAME: 5,
  MUSIC: 6,
  ALBUM: 7,
}

export const CONTENT_TYPE_LABEL = {
  [CONTENT_TYPE.ANIME]: '番剧',
  [CONTENT_TYPE.COMIC]: '漫画',
  [CONTENT_TYPE.NOVEL]: '轻小说',
  [CONTENT_TYPE.GAME]: '游戏',
  [CONTENT_TYPE.ALBUM]: '音乐专辑',
}

export const CONTENT_TYPE_ROUTE = {
  [CONTENT_TYPE.ANIME]: '/anime/',
  [CONTENT_TYPE.COMIC]: '/comic/',
  [CONTENT_TYPE.NOVEL]: '/novel/',
  [CONTENT_TYPE.GAME]: '/game/',
  [CONTENT_TYPE.ALBUM]: '/music/album/',
}

export const LINKABLE_TYPES = {
  [CONTENT_TYPE.ANIME]: [CONTENT_TYPE.COMIC, CONTENT_TYPE.NOVEL, CONTENT_TYPE.GAME, CONTENT_TYPE.ALBUM],
  [CONTENT_TYPE.COMIC]: [CONTENT_TYPE.ANIME, CONTENT_TYPE.NOVEL, CONTENT_TYPE.GAME],
  [CONTENT_TYPE.NOVEL]: [CONTENT_TYPE.ANIME, CONTENT_TYPE.COMIC, CONTENT_TYPE.GAME],
  [CONTENT_TYPE.GAME]: [CONTENT_TYPE.ANIME, CONTENT_TYPE.COMIC, CONTENT_TYPE.NOVEL, CONTENT_TYPE.ALBUM],
  [CONTENT_TYPE.ALBUM]: [CONTENT_TYPE.ANIME, CONTENT_TYPE.GAME],
}
