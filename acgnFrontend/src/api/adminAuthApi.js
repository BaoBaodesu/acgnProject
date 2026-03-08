import { adminRequest } from '@/api/adminRequest'

export function fetchAdminAuthProfile() {
  return adminRequest.get('/auth/me')
}
