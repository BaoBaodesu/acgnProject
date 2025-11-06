// src/api/comicApi.js
import request, { BASE_URL } from "@/api/request.js"

// 获取漫画列表
export function getComicList(params) {
    return request({
        url: '/comic/list',
        method: 'get',
        params
    })
}

// 获取漫画章节列表
export function getComicChapters(comicId) {
    return request({
        url: `/comic/${comicId}/chapters`,
        method: 'get'
    })
}

// 获取漫画详情
export function getComicDetail(comicId) {
    return request({
        url: `/comic/${comicId}`,
        method: 'get'
    })
}
