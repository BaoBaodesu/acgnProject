<template>
  <!-- Bottom Toolbar -->
  <div
      :class="[
    'fixed bottom-0 left-0 right-0 bg-black/90 backdrop-blur-sm z-50',
    'transition-all duration-300 ease-in-out',
    showToolbar
      ? 'translate-y-0 opacity-100 scale-100'
      : 'translate-y-full opacity-0 scale-95'
  ]"
  >

    <!-- Top Row -->
    <div class=" flex items-center justify-center space-x-8 px-4 py-3 border-b border-gray-800">
      <button class="common-btn flex flex-col items-center space-y-1">
        <Menu class="w-5 h-5" />
        <span class="text-xs">单话评论</span>
        <span class="text-xs text-gray-400">99+</span>
      </button>
      <button class="common-btn flex flex-col items-center space-y-1">
        <Star class="w-5 h-5" />
        <span class="text-xs">收藏本话</span>
      </button>
      <button
          class="common-btn flex flex-col items-center space-y-1"
          @click="$emit('match')"
      >
        <Sparkles class="w-5 h-5" />
        <span class="text-xs">匹配</span>
      </button>
      <button
          class="common-btn flex flex-col items-center space-y-1"
          @click="$emit('update:showSettings', !showSettings)"
      >
        <Settings class="w-5 h-5" />
        <span class="text-xs">阅读设置</span>
      </button>
      <button
          class="common-btn flex flex-col items-center space-y-1"
          @click="$emit('update:showChapters', !showChapters)"
      >
        <List class="w-5 h-5" />
        <span class="text-xs">目录</span>
      </button>
      <button class="common-btn flex flex-col items-center space-y-1">
        <Maximize class="w-5 h-5" />
        <span class="text-xs">全屏</span>
      </button>
    </div>

    <!-- Bottom Row -->
    <div class="flex items-center justify-between px-4 py-3">
      <div class="flex items-center space-x-4">
        <button @click="store.zoom = Math.max(store.zoom - 10, 50)" class="p-2 hover:bg-gray-800 rounded">
          <Minus class="w-4 h-4" />
        </button>
        <span class="text-sm min-w-[60px] text-center">{{ store.zoom }}%</span>
        <button @click="store.zoom = Math.min(store.zoom + 10, 200)" class="p-2 hover:bg-gray-800 rounded">
          <Plus class="w-4 h-4" />
        </button>
      </div>

      <div class="flex items-center space-x-4 flex-1 mx-8">
        <button
            @click="store.prevPage"
            :disabled="store.currentPage === 1"
            class="p-2 hover:bg-gray-800 rounded disabled:opacity-50"
        >
          <ChevronLeft class="w-5 h-5" />
        </button>
        <span class="text-sm min-w-[60px] text-center">{{ store.currentPage }} / {{ store.totalPages }}</span>
        <input
            type="range"
            min="1"
            :max="store.totalPages"
            v-model="store.currentPage"
            :dir="store.flipMode === 'manga' ? 'rtl' : 'ltr'"
            class="flex-1 h-1 rounded-lg appearance-none cursor-pointer"
            :style="{
                      background:
                        store.flipMode === 'manga'
                          ? `linear-gradient(to left, #3B82F6 0%, #3B82F6 ${
                              ((store.currentPage - 1) / (store.totalPages - 1)) * 100
                            }%, #374151 ${
                              ((store.currentPage - 1) / (store.totalPages - 1)) * 100
                            }%, #374151 100%)`
                          : `linear-gradient(to right, #3B82F6 0%, #3B82F6 ${
                              ((store.currentPage - 1) / (store.totalPages - 1)) * 100
                            }%, #374151 ${
                              ((store.currentPage - 1) / (store.totalPages - 1)) * 100
                            }%, #374151 100%)`
                    }"
        />



        <button
            @click="store.nextPage"
            :disabled="store.currentPage === store.totalPages"
            class="p-2 hover:bg-gray-800 rounded disabled:opacity-50"
        >
          <ChevronRight class="w-5 h-5" />
        </button>
      </div>

      <div class="flex items-center">
        <span class="text-xs px-3 py-1 bg-gray-800 rounded">{{ store.totalPages }}P</span>
        <span class="text-xs ml-2">第 1 话</span>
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
        v-if="showSettings"
        class="fixed inset-0 bg-black/50 z-50"
        @click="$emit('update:showSettings', false)"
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
        v-if="showSettings"
        class="fixed inset-0 z-50 flex items-center justify-center pointer-events-none"
    >
      <div
          class="bg-gray-900 rounded-lg p-6 w-[800px] origin-bottom pointer-events-auto"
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
import { ChevronLeft, ChevronRight, Minus, Plus, Menu, Star, Settings, List, Maximize, Lock, Sparkles } from 'lucide-vue-next'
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

