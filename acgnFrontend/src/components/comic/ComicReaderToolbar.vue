<template>
  <!-- Bottom Toolbar -->
  <div
      :class="[
    'fixed bottom-4 left-1/2 -translate-x-1/2 z-40',
    'flex flex-col items-center gap-3',
    'transition-all duration-300 ease-in-out pointer-events-none',
    showToolbar ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-6'
  ]"
  >
    <!-- 功能按钮区域：椭圆 -->
    <div
        class="pointer-events-auto flex items-center gap-6 px-6 py-2
           bg-black/80 backdrop-blur rounded-full shadow-lg"
    >
      <button class="common-btn flex flex-col items-center text-xs space-y-0.5">
        <Menu class="w-5 h-5" />
        <span>单话评论</span>
      </button>

      <button class="common-btn flex flex-col items-center text-xs space-y-0.5">
        <Star class="w-5 h-5" />
        <span>收藏本话</span>
      </button>

      <button
          class="common-btn flex flex-col items-center text-xs space-y-0.5"
          @click="$emit('match')"
      >
        <Sparkles class="w-5 h-5" />
        <span>匹配</span>
      </button>

      <button
          class="common-btn flex flex-col items-center text-xs space-y-0.5"
          @click="$emit('update:showSettings', !showSettings)"
      >
        <Settings class="w-5 h-5" />
        <span>阅读设置</span>
      </button>

      <button
          class="common-btn flex flex-col items-center text-xs space-y-0.5"
          @click="$emit('update:showChapters', !showChapters)"
      >
        <List class="w-5 h-5" />
        <span>目录</span>
      </button>

      <button class="common-btn flex flex-col items-center text-xs space-y-0.5">
        <Maximize class="w-5 h-5" />
        <span>全屏</span>
      </button>
    </div>

    <!-- 缩放 + 导航条 + 话数：三段椭圆 -->
    <div
        class="pointer-events-auto flex items-center gap-6
           w-[72vw] max-w-5xl justify-center"
    >
      <!-- 缩放：椭圆 -->
      <div
          class="flex items-center gap-2 px-4 py-1.5
             bg-black/70 rounded-full shadow"
      >
        <button
            @click="store.zoom = Math.max(store.zoom - 10, 50)"
            class="p-1.5 rounded-full hover:bg-white/10"
        >
          <Minus class="w-4 h-4" />
        </button>
        <span class="text-xs min-w-[48px] text-center">
        {{ store.zoom }}%
      </span>
        <button
            @click="store.zoom = Math.min(store.zoom + 10, 200)"
            class="p-1.5 rounded-full hover:bg-white/10"
        >
          <Plus class="w-4 h-4" />
        </button>
      </div>

      <!-- 导航条：椭圆 -->
      <div
          class="flex-1 flex items-center gap-3 px-5 py-1.5
             bg-black/70 rounded-full shadow"
      >
        <button
            @click="store.flipMode === 'manga' ? store.nextPage() : store.prevPage()"
            :disabled="store.flipMode === 'manga'
              ? store.currentPage === store.totalPages
              : store.currentPage === 1"
            class="p-1.5 rounded-full hover:bg-white/10 disabled:opacity-50"
        >
          <ChevronLeft class="w-4 h-4" />
        </button>


        <!-- 进度条 -->
        <div class="flex-1 flex items-center gap-2">
        <span class="text-xs w-8 text-right">
          {{ store.currentPage }}
        </span>

          <input
              type="range"
              min="1"
              :max="store.totalPages"
              v-model="store.currentPage"
              :dir="store.flipMode === 'manga' ? 'rtl' : 'ltr'"
              class="flex-1 h-1 rounded-full appearance-none cursor-pointer bg-gray-700"
              :style="{
            background:
              store.flipMode === 'manga'
                ? `linear-gradient(to left, #3B82F6 0%, #3B82F6 ${
                    ((store.currentPage - 1) / (store.totalPages - 1 || 1)) * 100
                  }%, #374151 ${
                    ((store.currentPage - 1) / (store.totalPages - 1 || 1)) * 100
                  }%, #374151 100%)`
                : `linear-gradient(to right, #3B82F6 0%, #3B82F6 ${
                    ((store.currentPage - 1) / (store.totalPages - 1 || 1)) * 100
                  }%, #374151 ${
                    ((store.currentPage - 1) / (store.totalPages - 1 || 1)) * 100
                  }%, #374151 100%)`
          }"
          />

          <span class="text-xs w-8">
          {{ store.totalPages }}
        </span>
        </div>

        <button
            @click="store.flipMode === 'manga' ? store.prevPage() : store.nextPage()"
            :disabled="store.flipMode === 'manga'
              ? store.currentPage === 1
              : store.currentPage === store.totalPages"
            class="p-1.5 rounded-full hover:bg-white/10 disabled:opacity-50"
        >
          <ChevronRight class="w-4 h-4" />
        </button>

      </div>

      <!-- 话数信息：椭圆 -->
      <div
          class="px-4 py-1.5 bg-black/70 rounded-full shadow
             text-xs text-white/80 whitespace-nowrap"
      >
        {{ store.totalPages }}P · 第 1 话
      </div>
    </div>
  </div>


  <!-- Settings Panel -->
  <!-- 遮罩层淡入淡出 -->
  <Transition
      enter-active-class="transition-opacity duration-200 ease-out"
      leave-active-class="transition-opacity duration-150 ease-in"
      enter-from-class="opacity-0"
      enter-to-class="opacity-100"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0"
  >
    <div
        v-if="showSettings"
        class="fixed inset-0 bg-black/50 z-50"
        @click="$emit('update:showSettings', false)"
    ></div>
  </Transition>

  <Transition
      enter-active-class="transition-all duration-300 ease-in-out"
      enter-from-class="opacity-0 translate-y-4 scale-95"
      enter-to-class="opacity-100 translate-y-0 scale-100"
      leave-active-class="transition-all duration-200 ease-in-out"
      leave-from-class="opacity-100 translate-y-0 scale-100"
      leave-to-class="opacity-0 translate-y-4 scale-95"
  >
    <div
        v-if="showSettings"
        class="fixed inset-0 z-50 flex items-center justify-center pointer-events-none"
    >
      <div
          class="bg-gray-900 rounded-lg p-6 w-[800px] origin-bottom pointer-events-auto"
          @click.stop
      >
        <h2 class="text-xl mb-6">阅读设置</h2>

        <div class="space-y-6">
          <!-- 阅读模式 -->
          <div class="flex items-center justify-between">
            <span>阅读模式</span>
            <div class="flex space-x-2">
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="`px-6 py-2 rounded-full border ${store.readingMode === 'leftRight' ? 'border-blue-500 text-blue-500' : 'border-gray-600'}`"
                  @click="store.readingMode = 'leftRight'"
              >
                左右翻页
              </button>
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="`px-6 py-2 rounded-full border ${store.readingMode === 'upDown' ? 'border-blue-500 text-blue-500' : 'border-gray-600'}`"
                  @click="store.readingMode = 'upDown'"
              >
                上下滚动
              </button>
            </div>
          </div>

          <!-- 页面模式 -->
          <div class="flex items-center justify-between">
            <span>页面模式</span>
            <div class="flex space-x-2">
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="store.pageMode === 'double' ? 'border-blue-500 text-blue-500' : 'border-gray-600'"
                  @click="store.pageMode = 'double'"
                  :disabled="store.readingMode === 'upDown'"
              >
                双页
              </button>
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="store.pageMode === 'single' ? 'border-blue-500 text-blue-500' : 'border-gray-600'"
                  @click="store.pageMode = 'single'"
                  :disabled="store.readingMode === 'upDown'"
              >
                单页
              </button>
            </div>
          </div>

          <!-- 翻页方向 -->
          <div class="flex items-center justify-between">
            <span>翻页方向</span>
            <div class="flex space-x-2">
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="store.flipMode === 'normal' ? 'border-blue-500 text-blue-500' : 'border-gray-600'"
                  @click="store.flipMode = 'normal'"
                  :disabled="store.readingMode === 'upDown'"
              >
                普通模式
              </button>
              <button
                  class="common-btn px-6 py-2 rounded-full border"
                  :class="store.flipMode === 'manga' ? 'border-blue-500 text-blue-500' : 'border-gray-600'"
                  @click="store.flipMode = 'manga'"
                  :disabled="store.readingMode === 'upDown'"
              >
                日漫模式
              </button>
            </div>
          </div>

          <!-- 图片降噪 -->
          <div class="flex items-center justify-between">
            <span>图片降噪</span>
            <label class="relative inline-flex items-center cursor-pointer">
              <input type="checkbox" class="sr-only peer" />
              <div
                  class="w-11 h-6 bg-gray-700 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"
              ></div>
            </label>
          </div>
        </div>
      </div>
    </div>
  </Transition>


  <!-- Chapters Panel -->
  <!-- 遮罩层淡入淡出 -->
  <Transition
      enter-active-class="transition-opacity duration-200 ease-out"
      leave-active-class="transition-opacity duration-150 ease-in"
      enter-from-class="opacity-0"
      enter-to-class="opacity-100"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0"
  >
    <div
        v-if="showChapters"
        class="fixed inset-0 bg-black/50 z-50"
        @click="$emit('update:showChapters', false)"
    ></div>
  </Transition>

  <Transition
      enter-active-class="transition-all duration-300 ease-in-out"
      enter-from-class="opacity-0 translate-y-4 translate-x-4 scale-95"
      enter-to-class="opacity-100 translate-y-0 translate-x-0 scale-100"
      leave-active-class="transition-all duration-200 ease-in-out"
      leave-from-class="opacity-100 translate-y-0 translate-x-0 scale-100"
      leave-to-class="opacity-0 translate-y-4 translate-x-4 scale-95"
  >
    <div
        v-if="showChapters"
        class="fixed inset-0 z-50 flex items-center justify-center pointer-events-none"
    >
      <div
          class="bg-gray-900 rounded-lg p-6 w-[500px] max-h-[600px] overflow-y-auto origin-bottom-right pointer-events-auto"
          @click.stop
      >
        <div class="flex items-center justify-between mb-6">
          <h2 class="text-xl">全部章节 ({{ chapters.length }})</h2>
          <button class="px-4 py-2 bg-orange-500 rounded text-sm">批量购买</button>
        </div>

        <div class="space-y-2">
          <div
              v-for="chapter in chapters"
              :key="chapter.id"
              :class="`flex items-center justify-between p-4 rounded hover:bg-gray-800 cursor-pointer ${chapter.id === 1 ? 'text-blue-500' : ''}`"
              @click="$emit('select-chapter', chapter.id)"
          >
            <span>{{ chapter.title }}</span>
            <Lock v-if="chapter.locked" class="w-4 h-4 text-orange-500" />
          </div>
        </div>
      </div>
    </div>
  </Transition>


</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { ChevronLeft, ChevronRight, Minus, Plus, Menu, Star, Settings, List, Maximize, Minimize, Lock, Sparkles } from 'lucide-vue-next'
import { useReaderStore } from '@/js/useReaderStore.js'

defineProps({
  showToolbar: Boolean,
  showSettings: Boolean,
  showChapters: Boolean,
  pageMode: String,
  chapters: Array
})

defineEmits([
  'match',
  'select-chapter',
  'update:showSettings',
  'update:showChapters',
  'update:readingMode',
  'update:pageMode',
  'update:flipMode',
  'zoom-in',
  'zoom-out',
  'prev-page',
  'next-page',
  'update:currentPage'
])


const store = useReaderStore()

const isFullscreen = ref(false)

// 切换全屏
const toggleFullscreen = async () => {
  if (!isFullscreen.value) {
    await enterFullscreen()
  } else {
    await exitFullscreen()
  }
}

// 进入全屏
const enterFullscreen = () => {
  const elem = document.documentElement
  if (elem.requestFullscreen) return elem.requestFullscreen()
  if (elem.webkitRequestFullscreen) return elem.webkitRequestFullscreen()
  if (elem.mozRequestFullScreen) return elem.mozRequestFullScreen()
  if (elem.msRequestFullscreen) return elem.msRequestFullscreen()
}

// 退出全屏
const exitFullscreen = () => {
  if (document.exitFullscreen) return document.exitFullscreen()
  if (document.webkitExitFullscreen) return document.webkitExitFullscreen()
  if (document.mozCancelFullScreen) return document.mozCancelFullScreen()
  if (document.msExitFullscreen) return document.msExitFullscreen()
}

// 监听 fullscreenchange，自动更新状态
const fullscreenListener = () => {
  isFullscreen.value = !!(
      document.fullscreenElement ||
      document.webkitFullscreenElement ||
      document.mozFullScreenElement ||
      document.msFullscreenElement
  )
}

onMounted(() => {
  document.addEventListener('fullscreenchange', fullscreenListener)
  document.addEventListener('webkitfullscreenchange', fullscreenListener)
})

onUnmounted(() => {
  document.removeEventListener('fullscreenchange', fullscreenListener)
  document.removeEventListener('webkitfullscreenchange', fullscreenListener)
})
</script>

<style scoped>
.common-btn {
  transition: transform 0.3s ease;
}
.common-btn:hover {
  transform: scale(1.05);
}
.common-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none;
}

input[type='range']::-webkit-slider-thumb {
  appearance: none;
  height: 14px;
  width: 14px;
  border-radius: 9999px;
  background: #3B82F6; /* Tailwind 蓝色 */
  cursor: pointer;
  transition: transform 0.2s ease;
}
input[type='range']::-webkit-slider-thumb:hover {
  transform: scale(1.1);
}

input[type='range']::-moz-range-thumb {
  height: 14px;
  width: 14px;
  border-radius: 9999px;
  background: #3B82F6;
  cursor: pointer;
}

</style>

