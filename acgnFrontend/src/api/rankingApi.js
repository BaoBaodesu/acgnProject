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
 * @param {Number} params.limit - 默认100
 */
export const fetchRankings = (params = {}) => {
    return request.get('/rankings', { params }).then(unwrap)
}

export default {
    fetchRankings
}