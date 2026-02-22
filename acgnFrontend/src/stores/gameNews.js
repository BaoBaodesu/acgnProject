import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchGameNewsPage, fetchGameNewsDetail } from '@/api/gameNewsApi'

export const useGameNewsStore = defineStore('gameNews', () => {
  const loading = ref(false)
  const records = ref([])
  const total = ref(0)
  const page = ref(1)
  const size = ref(10)
  const keyword = ref('')
  const detail = ref(null)

  /**
   * 加载分页列表
   * @param {number} pageNum 目标页码，从 1 开始
   */
  async function loadPage(pageNum = 1) {
    loading.value = true
    try {
      const res = await fetchGameNewsPage({
        page: pageNum,
        size: size.value,
        keyword: keyword.value || undefined,
      })
      // request.js 拦截器返回 {code, data, message}，取 data 层
      const data = res?.data ?? res ?? {}
      records.value = Array.isArray(data.records) ? data.records : []
      total.value = data.total ?? 0
      // MyBatis-Plus IPage 序列化为 current，兼容 page 字段
      page.value = data.current ?? data.page ?? pageNum
    } catch (e) {
      console.error('[gameNews] loadPage error', e)
      records.value = []
    } finally {
      loading.value = false
    }
  }

  /**
   * 加载单条详情
   * @param {string|number} id
   */
  async function loadDetail(id) {
    loading.value = true
    detail.value = null
    try {
      const res = await fetchGameNewsDetail(id)
      // 兼容两种返回：
      // 1) 拦截器返回 CustomResponse：{ code, data, message }
      // 2) 直接返回 detail 数据对象
      const isCustomResponse = res && typeof res === 'object' && 'code' in res
      if (isCustomResponse) {
        const isSuccess = Number(res.code) === 200
        const data = res?.data
        detail.value = isSuccess && data && typeof data === 'object' ? data : null
      } else {
        detail.value = res && typeof res === 'object' ? res : null
      }
    } catch (e) {
      console.error('[gameNews] loadDetail error', e)
      detail.value = null
    } finally {
      loading.value = false
    }
  }

  return {
    loading,
    records,
    total,
    page,
    size,
    keyword,
    detail,
    loadPage,
    loadDetail,
  }
})
