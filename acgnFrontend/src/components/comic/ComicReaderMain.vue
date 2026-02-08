<template>
  <!-- Comic Reader Area -->
  <div
      ref="readerRef"
      class="absolute inset-0 bg-neutral-900 text-white pt-20 pb-16 px-2 sm:px-4 lg:px-8 xl:px-12"
      :class="{
      'flex flex-col items-center justify-start overflow-y-auto': store.readingMode === 'upDown',
      'flex items-center justify-center overflow-hidden': store.readingMode === 'leftRight'
    }"
      @click="handleReaderClick"
      @wheel="handleWheelScroll"
      @auxclick="handleAuxClick"
      @mousemove="handleMouseMoveEvent"
      :style="{ cursor: getCursorStyle() }"
  >
    <!-- 左右翻页模式 -->
    <template v-if="store.readingMode === 'leftRight'">
      <div class="w-full flex justify-center">
        <div
            class="w-full max-w-5xl lg:max-w-6xl xl:max-w-7xl 2xl:max-w-[1400px] mx-auto flex flex-col items-center"
        >
          <!-- 单页模式 -->
          <div
              v-if="store.pageMode === 'single'"
              class="relative transition-transform duration-300 w-full"
              :style="{ transform: `scale(${store.zoom / 100})` }"
          >
            <div class="bg-white/5 shadow-2xl shadow-black/50 border border-white/10 overflow-hidden">
              <img
                  :src="displayImages[store.currentPage - 1]"
                  :alt="`Page ${store.currentPage}`"
                  class="max-h-screen w-full object-contain select-none"
                  :class="{ 'image-smoothing': store.imageSmoothing }"
                  draggable="false"
              />
            </div>
          </div>

          <!-- 双页模式 -->
          <div
              v-else
              class="flex transition-transform duration-300 w-full"
              :class="store.flipMode === 'manga' ? 'gap-0' : 'gap-4'"
              :style="{ transform: `scale(${store.zoom / 100})` }"
          >
            <div
                v-for="(img, index) in getDoublePages()"
                :key="index"
                class="flex-1 min-w-0 max-w-[50vw] bg-white/5 overflow-hidden border border-white/10"
                :class="[
                      store.flipMode === 'manga' ? 'shadow-none' : 'shadow-2xl shadow-black/50',
                      store.flipMode === 'manga' && getDoublePages().length === 2
                        ? (index === 0 ? 'border-r-0' : 'border-l-0')
                        : ''
                    ]"
            >
              <img
                  :src="img"
                  :alt="`Page ${store.currentPage + index}`"
                  class="block max-h-screen w-full object-contain select-none"
                  :class="{ 'image-smoothing': store.imageSmoothing }"
                  draggable="false"
              />
            </div>
          </div>

        </div>
      </div>
    </template>

    <!-- 上下滚动模式 -->
    <template v-else>
      <div
          class="w-full max-w-5xl lg:max-w-6xl xl:max-w-7xl 2xl:max-w-[1400px] mx-auto flex flex-col items-center"
          :style="{ gap: pageGap }"
      >
        <div
            v-for="(img, index) in displayImages"
            :key="index"
            class="relative"
            :style="{ width: `${store.zoom}%` }"
            :ref="(el) => setPageRef(el, index)"
        >
          <div class="bg-white/5 shadow-2xl shadow-black/50 border border-white/10 overflow-hidden">
            <img
                :src="img"
                :alt="`Page ${index + 1}`"
                class="w-full object-contain select-none"
                :class="{ 'image-smoothing': store.imageSmoothing }"
                draggable="false"
                loading="lazy"
            />
          </div>
        </div>
      </div>
    </template>

    <!-- 翻页提示 -->
    <transition name="fade">
      <div
          v-if="showHint"
          class="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 bg-gray-800/80 text-white px-4 py-2 rounded-lg shadow-lg text-sm z-50"
      >
        {{ hintText }}
      </div>
    </transition>


    <!-- 下一话确认弹窗 -->
    <div
        v-if="showNextConfirm"
        class="fixed inset-0 bg-black/60 flex items-center justify-center z-50"
    >
      <div class="bg-gray-900 rounded-lg shadow-xl p-6 w-80 text-center space-y-4">
        <p class="text-white text-base">是否进入下一话</p>
        <p class="text-blue-400 font-medium">{{ nextChapterTitle }}</p>
        <div class="flex justify-center space-x-4 pt-2">
          <button
              @click="confirmNextChapter"
              class="px-4 py-2 bg-blue-500 hover:bg-blue-600 text-white rounded transition-transform duration-300 hover:scale-105"
          >
            确认
          </button>
          <button
              @click="cancelNextChapter"
              class="px-4 py-2 bg-gray-700 hover:bg-gray-600 text-white rounded transition-transform duration-300 hover:scale-105"
          >
            取消
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { computed, ref, defineEmits, defineProps, watch, nextTick } from 'vue'
import { useReaderStore } from '@/stores/useReaderStore.js'

const store = useReaderStore()
const readerRef = ref(null)
const pageRefs = ref([])
const showHint = ref(false)
const hintText = ref('')
const emit = defineEmits(['readerCenterClick', 'shortcutTriggered', 'toggleFullscreen', 'request-next-chapter'])

const props = defineProps({
  nextChapterTitle: {
    type: String,
    default: ''
  }
})

// 静态占位图（当章节暂无数据时使用）
const fallbackImages = [
  new URL('@/assets/images/AveMujica123.png', import.meta.url).href,
  new URL('@/assets/images/ave mujica2233.png', import.meta.url).href,
  new URL('@/assets/images/mygo!!!!.png', import.meta.url).href
]

const nextChapterTitle = ref('')

watch(() => props.nextChapterTitle, (val) => {
  nextChapterTitle.value = val || ''
}, { immediate: true })

const displayImages = computed(() => {
  const list = Array.isArray(store.pages) && store.pages.length ? store.pages : fallbackImages
  return list.map((item) => {
    if (typeof item === 'string') return item
    return item.previewUrl || item.imageUrl || item.url || ''
  }).filter(Boolean)
})

const BASE_PAGE_GAP = 0
const pageGap = computed(() => `${BASE_PAGE_GAP}px`)

const setPageRef = (el, index) => {
  if (el) {
    pageRefs.value[index] = el
  }
}

// 双页显示（根据阅读方向决定左右顺序）
const getDoublePages = () => {
  const i = store.currentPage - 1
  const imgs = []
  if (displayImages.value[i]) imgs.push(displayImages.value[i])
  if (displayImages.value[i + 1]) imgs.push(displayImages.value[i + 1])
  return store.flipMode === 'manga' ? imgs.reverse() : imgs
}

const scrollToPage = async (pageIndex) => {
  if (store.readingMode !== 'upDown') return
  if (!readerRef.value) return
  if (!pageIndex || pageIndex < 1) return
  await nextTick()
  const target = pageRefs.value[pageIndex - 1]
  if (!target) return
  target.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

watch(displayImages, () => {
  pageRefs.value = []
})

watch(() => store.currentPage, (page, prevPage) => {
  if (store.readingMode !== 'upDown') return
  if (page === prevPage) return
  scrollToPage(page)
})

watch(() => store.readingMode, (mode) => {
  if (mode === 'upDown') {
    scrollToPage(store.currentPage)
  }
})


// 翻页提示函数
const showPageHint = (text) => {
  hintText.value = text
  showHint.value = true
  setTimeout(() => (showHint.value = false), 2000)
}

// 是否显示下一话确认弹窗
const showNextConfirm = ref(false)

// 翻页逻辑（左右阅读）
const CENTER_ZONE_RATIO = 0.3

const tryGoToPrevPage = () => {
  if (store.currentPage <= 1) {
    showPageHint('没有上一话了')
    return
  }
  store.prevPage()
}

const tryGoToNextPage = () => {
  if (store.currentPage >= store.totalPages) {
    if (nextChapterTitle.value) {
      showNextConfirm.value = true
    } else {
      showPageHint('没有下一话了')
    }
    return
  }
  store.nextPage()
}


const handleReaderClick = (e) => {
  if (!readerRef.value) return
  const rect = readerRef.value.getBoundingClientRect()
  const clickX = e.clientX - rect.left
  const width = rect.width
  const centerStart = width * (0.5 - CENTER_ZONE_RATIO / 2)
  const centerEnd = width * (0.5 + CENTER_ZONE_RATIO / 2)
  const isCenterClick = clickX >= centerStart && clickX <= centerEnd

  if (store.readingMode !== 'leftRight') {
    emit('readerCenterClick')
    return
  }

  if (isCenterClick) {
    emit('readerCenterClick')
    return
  }

  const isLeft = clickX < width / 2
  const isManga = store.flipMode === 'manga'

  // 普通模式（normal）：左半区 → 上一页,右半区 → 下一页
  // 日漫模式（manga）：右半区 → 上一页，左半区 → 下一页
  const isPrev = isManga ? !isLeft : isLeft
  const isNext = isManga ? isLeft : !isLeft

  if (isPrev) {
    tryGoToPrevPage()
  } else if (isNext) {
    tryGoToNextPage()
  }
}

// 确认进入下一话
const confirmNextChapter = () => {
  store.currentPage = 1
  showNextConfirm.value = false
  showPageHint(`已进入 ${nextChapterTitle.value}`)
  emit('request-next-chapter')
}

const cancelNextChapter = () => {
  showNextConfirm.value = false
}

const handleWheelScroll = (event) => {
  if (store.readingMode !== 'leftRight') return
  event.preventDefault()
  emit('shortcutTriggered')
  if (event.deltaY < 0) {
    tryGoToPrevPage()
  } else if (event.deltaY > 0) {
    tryGoToNextPage()
  }
}

const handleAuxClick = (event) => {
  if (event.button !== 1) return
  event.preventDefault()
  emit('toggleFullscreen')
}

// 鼠标样式逻辑（箭头方向同步）
const handleMouseMoveEvent = (e) => {
  if (store.readingMode !== 'leftRight' || !readerRef.value) return

  const rect = readerRef.value.getBoundingClientRect()
  const mouseX = e.clientX - rect.left
  const width = rect.width
  const isLeft = mouseX < width / 2
  const isManga = store.flipMode === 'manga'

  const newCursor = mouseX < width / 2 ? 'prev' : 'next'

  if (store.cursor !== newCursor) store.cursor = newCursor
}
const getCursorStyle = () => {
  if (store.readingMode !== 'leftRight') return 'default'
  if (store.cursor === 'prev') {
    return 'url("data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'24\' height=\'24\' viewBox=\'0 0 24 24\' fill=\'none\' stroke=\'white\' stroke-width=\'2\'%3E%3Cpath d=\'M15 18l-6-6 6-6\'/%3E%3C/svg%3E") 12 12, pointer'
  } else if (store.cursor === 'next') {
    return 'url("data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'24\' height=\'24\' viewBox=\'0 0 24 24\' fill=\'none\' stroke=\'white\' stroke-width=\'2\'%3E%3Cpath d=\'M9 18l6-6-6-6\'/%3E%3C/svg%3E") 12 12, pointer'
  }
  return 'default'
}
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
button {
  transition: transform 0.3s ease;
}
button:hover {
  transform: scale(1.05);
}

/* ==========================================
   图片降噪样式（兼容性修复版）
   ========================================== */
.image-smoothing {
  /* CSS 滤镜组合：减少噪点、增强对比度 */
  filter:
      blur(0.3px)           /* 轻微模糊减少噪点 */
      contrast(1.05)        /* 微调对比度 */
      brightness(1.02);     /* 轻微提亮 */

  /* 图像渲染优化（移除废弃属性，仅保留标准属性） */
  image-rendering: auto;

  /* 平滑过渡 */
  transition: filter 0.3s ease;
}

/* 针对高分辨率屏幕优化 */
@media (-webkit-min-device-pixel-ratio: 2), (min-resolution: 192dpi) {
  .image-smoothing {
    filter:
        blur(0.2px)
        contrast(1.03)
        brightness(1.01);
  }
}
</style>