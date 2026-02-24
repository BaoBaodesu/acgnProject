import request from '../request'

export const searchContent = (keyword, contentType = null, page = 1, size = 20) => {
  const params = { keyword, page, size }
  if (contentType) params.contentType = contentType
  return request.get('/search', { params })
}

export const getSearchSuggest = (keyword) =>
  request.get('/search/suggest', { params: { keyword } })
