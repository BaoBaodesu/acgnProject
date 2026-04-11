import request from '../request'

export const getRelatedAnime = (animeId, limit = 6) =>
  request.get(`/recommend/anime/${animeId}/related`, { params: { limit }, authMode: 'none' })

export const getRelatedComic = (comicId, limit = 6) =>
  request.get(`/recommend/comic/${comicId}/related`, { params: { limit }, authMode: 'none' })

export const getRelatedNovel = (novelId, limit = 6) =>
  request.get(`/recommend/novel/${novelId}/related`, { params: { limit }, authMode: 'none' })

export const getRelatedGame = (gameId, limit = 6) =>
  request.get(`/recommend/game/${gameId}/related`, { params: { limit }, authMode: 'none' })
