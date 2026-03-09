import request from '@/api/request'

export function fetchMemberMe() {
  return request.get('/api/member/me')
}

export function fetchMemberPlans() {
  return request.get('/api/member/plans')
}

export function createMemberOrder(data) {
  return request.post('/api/member/orders/create', data)
}

export function fetchMemberOrder(orderNo) {
  return request.get(`/api/member/orders/${encodeURIComponent(String(orderNo || ''))}`)
}

export function reportMemberOrderTimeout(orderNo, data) {
  return request.post(`/api/member/orders/${encodeURIComponent(String(orderNo || ''))}/timeout`, data || {})
}

export function cancelMemberOrder(orderNo) {
  return request.put(`/api/member/orders/${encodeURIComponent(String(orderNo || ''))}/cancel`)
}

export function fetchMyMemberOrders(params) {
  return request.get('/api/member/orders/my', { params })
}

export function fetchMemberPointsLogs(params) {
  return request.get('/api/member/points/logs', { params })
}

export function fetchPortalMemberConfig() {
  return request.get('/api/portal/config/member')
}

export function fetchAdminMemberPlans() {
  return request.get('/api/admin/member/plans')
}

export function createAdminMemberPlan(data) {
  return request.post('/api/admin/member/plans', data)
}

export function updateAdminMemberPlan(id, data) {
  return request.put(`/api/admin/member/plans/${id}`, data)
}

export function updateAdminMemberPlanStatus(id, status) {
  return request.put(`/api/admin/member/plans/${id}/status`, { status })
}

export function fetchAdminPayOrders(params) {
  return request.get('/api/admin/pay/orders', { params })
}

export function fetchAdminPayOrderDetail(orderNo) {
  return request.get(`/api/admin/pay/orders/${encodeURIComponent(String(orderNo || ''))}`)
}
