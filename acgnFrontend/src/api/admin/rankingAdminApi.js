import { adminRequest } from '@/api/adminRequest'

export const getRankingList = (params) =>
  adminRequest.get('/ranking/list', { params })

export const getSnapshotHistory = (params) =>
  adminRequest.get('/ranking/snapshot/history', { params })

export const getSnapshotDetail = (params) =>
  adminRequest.get('/ranking/snapshot/detail', { params })

export const addOverride = (data) =>
  adminRequest.post('/ranking/override', data)

export const updateOverride = (id, data) =>
  adminRequest.put(`/ranking/override/${id}`, data)

export const deleteOverride = (id) =>
  adminRequest.delete(`/ranking/override/${id}`)

export const getOverrideList = (params) =>
  adminRequest.get('/ranking/override/list', { params })

export const triggerRecalc = (data) =>
  adminRequest.post('/ranking/recalc', data)
