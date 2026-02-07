import request from '@/api/request.js'

export function getCarouselList(configId) {
  return request({
    url: '/admin/home/carousel/list',
    method: 'get',
    params: { configId }
  })
}

export function addCarouselItem(data) {
  return request({
    url: '/admin/home/carousel',
    method: 'post',
    data
  })
}

export function updateCarouselItem(id, data) {
  return request({
    url: `/admin/home/carousel/${id}`,
    method: 'put',
    data
  })
}

export function deleteCarouselItem(id) {
  return request({
    url: `/admin/home/carousel/${id}`,
    method: 'delete'
  })
}

export function sortCarouselItems(ids) {
  return request({
    url: '/admin/home/carousel/sort',
    method: 'post',
    data: ids
  })
}

export function toggleCarouselItem(id) {
  return request({
    url: `/admin/home/carousel/${id}/toggle`,
    method: 'post'
  })
}

export function duplicateCarouselItem(id) {
  return request({
    url: `/admin/home/carousel/${id}/duplicate`,
    method: 'post'
  })
}

export function uploadCarouselImage(formData) {
  return request({
    url: '/admin/home/carousel/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getCarouselStats(params) {
  return request({
    url: '/admin/home/carousel/stats',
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
