import request from '@/api/request'

export const getConfig = (key) => request.get('/admin/portal/config/get', { params: { key } })

export const saveConfig = (key, value) => request.post('/admin/portal/config/save', { key, value })

export const searchContent = (params) => request.get('/admin/content/picker', { params })

export const searchAlbum = (params) => request.get('/admin/album/picker', { params })
