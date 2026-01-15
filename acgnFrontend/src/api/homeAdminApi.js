import request from '@/api/request.js'

export const getHomeConfig = () => request.get('/admin/home/config')

export const saveHomeConfig = (payload) => request.put('/admin/home/config', payload)

export const publishHomeConfig = (payload) => request.post('/admin/home/publish', payload)

export const searchHomeContent = (params) => request.get('/admin/home/content/search', { params })
