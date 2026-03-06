import request from '@/api/request'

const unwrap = (res) => {
    if (res && typeof res === 'object' && 'code' in res) {
        if (res.code !== 200) {
            throw new Error(res.message || '服务器返回异常')
        }
        return res.data
    }
    return res
}

/**
 * 获取排行榜数据
 * @param {Object} params
 * @param {String} params.type - all | anime | comic | novel | music
 * @param {String} params.period - 24h | 7d | 30d | 180d
 * @param {String} params.metric - score | view | like | collect | comment | share
 * @param {Number} params.page - 页码，默认 1
 * @param {Number} params.size - 每页大小，默认 10
 * @param {Number} params.limit - 参与排序的最大条数，默认 100
 */
export const fetchRankings = (params = {}) => {
    const {
        page = 1,
        size = 10,
        ...rest
    } = params
    const requestParams = {
        page,
        size,
        ...rest,
    }
    return request.get('/rankings', { params: requestParams }).then(unwrap)
}

export default {
    fetchRankings
}