import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useReaderStore = defineStore('reader', () => {
    // 当前页码
    const currentPage = ref(1)

    // 总页数（测试数据可改为 3）
    const totalPages = ref(3)

    // 是否正在加载图片
    const isLoading = ref(false)

    // 当前放大比例（百分比）
    const zoom = ref(100)

    // 阅读模式：upDown（上下滚动） 或 leftRight（左右翻页）
    const readingMode = ref('leftRight')

    // 翻页方向：normal 或 manga（漫画右到左）
    const flipMode = ref('manga')

    // 页面模式：single（单页） 或 double（双页）
    const pageMode = ref('single')

    // 当前鼠标光标状态：default / next / prev
    const cursor = ref('default')

    // 翻页函数
    const nextPage = () => {
        // 双页模式时每次翻两页
        const step = pageMode.value === 'double' ? 2 : 1
        if (currentPage.value + step <= totalPages.value) {
            currentPage.value += step
        } else {
            currentPage.value = totalPages.value
        }
    }

    const prevPage = () => {
        const step = pageMode.value === 'double' ? 2 : 1
        if (currentPage.value - step >= 1) {
            currentPage.value -= step
        } else {
            currentPage.value = 1
        }
    }

    // 进度百分比
    const progress = computed(() => {
        return ((currentPage.value / totalPages.value) * 100).toFixed(1)
    })

    // 切换加载状态
    const setLoading = (state) => {
        isLoading.value = state
    }

    return {
        currentPage,
        totalPages,
        isLoading,
        zoom,
        readingMode,
        flipMode,
        pageMode,
        cursor,
        nextPage,
        prevPage,
        progress,
        setLoading
    }
})
