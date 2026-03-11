import { adminRequest } from '@/api/adminRequest'

function unwrap(resp) {
  const body = resp?.data || resp || {}
  return body?.data ?? body
}

export async function fetchAdminComments(params) {
  const resp = await adminRequest.get('/comments', { params })
  return unwrap(resp)
}

export async function fetchAdminCommentDetail(id) {
  const resp = await adminRequest.get(`/comments/${id}`)
  return unwrap(resp)
}

export function updateAdminCommentStatus(id, status) {
  return adminRequest.put(`/comments/${id}/status`, { status })
}

export function updateAdminCommentPin(id, pinned) {
  return adminRequest.put(`/comments/${id}/pin`, { pinned })
}

export async function fetchAdminReportPage(params) {
  const resp = await adminRequest.get('/comments/reports', { params })
  return unwrap(resp)
}

export async function fetchAdminReportDetail(id) {
  const resp = await adminRequest.get(`/comments/reports/${id}`)
  return unwrap(resp)
}

export function resolveAdminReport(id, data) {
  return adminRequest.put(`/comments/reports/${id}/resolve`, data || {})
}

export function rejectAdminReport(id, data) {
  return adminRequest.put(`/comments/reports/${id}/reject`, data || {})
}
