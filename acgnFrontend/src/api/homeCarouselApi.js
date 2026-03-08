import { adminRequest } from '@/api/adminRequest.js'
import request from '@/api/request.js'

export function getCarouselList(configId, page = 1, pageSize = 10) {
  return adminRequest({
    url: '/home/carousel/list',
    method: 'get',
    params: { configId, page, pageSize }
  })
}

export function addCarouselItem(data) {
  return adminRequest({
    url: '/home/carousel',
    method: 'post',
    data
  })
}

export function updateCarouselItem(id, data) {
  return adminRequest({
    url: `/home/carousel/${id}`,
    method: 'put',
    data
  })
}

export function deleteCarouselItem(id) {
  return adminRequest({
    url: `/home/carousel/${id}`,
    method: 'delete'
  })
}

export function sortCarouselItems(ids) {
  return adminRequest({
    url: '/home/carousel/sort',
    method: 'post',
    data: ids
  })
}

export function moveCarouselItem(id, direction) {
  return adminRequest({
    url: `/home/carousel/${id}/move`,
    method: 'post',
    params: { direction }
  })
}

export function toggleCarouselItem(id) {
  return adminRequest({
    url: `/home/carousel/${id}/toggle`,
    method: 'post'
  })
}

export function duplicateCarouselItem(id) {
  return adminRequest({
    url: `/home/carousel/${id}/duplicate`,
    method: 'post'
  })
}

export function uploadCarouselImage(formData) {
  return adminRequest({
    url: '/home/carousel/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getCarouselStats(params) {
  return adminRequest({
    url: '/home/carousel/stats',
    method: 'get',
    params
  })
}

export function recordCarouselClick(id) {
  return request({
    url: `/carousel/${id}/click`,
    method: 'post'
  })
}

export function recordCarouselExposure(id) {
  return request({
    url: `/carousel/${id}/exposure`,
    method: 'post'
  })
}
