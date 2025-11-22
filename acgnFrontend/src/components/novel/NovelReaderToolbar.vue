<!-- src/components/novel/NovelReaderToolbar.vue -->
<template>
  <div
      :class="[
      'fixed bottom-0 left-0 right-0 z-40',
      'transition-transform duration-300',
      showToolbar ? 'translate-y-0' : 'translate-y-full'
    ]"
  >
    <div class="pointer-events-none">
      <div
          class="pointer-events-auto max-w-5xl mx-auto mb-4 px-3 sm:px-4"
      >
        <div
            class="rounded-2xl bg-slate-900/95 border border-slate-700/80
                 shadow-lg px-3 sm:px-4 py-2.5 flex flex-col gap-2"
        >
          <!-- 上：章节控制 -->
          <div class="flex items-center justify-between gap-3 text-xs sm:text-sm">
            <!-- 上一章 / 下一章 -->
            <div class="flex items-center gap-2 sm:gap-3">
              <button
                  type="button"
                  class="px-3 py-1.5 rounded-full border border-slate-600
                       bg-slate-800/90 text-gray-100 hover:bg-slate-700
                       disabled:opacity-40 disabled:cursor-not-allowed
                       transition"
                  :disabled="currentChapterIndex <= 1"
                  @click="$emit('prev-chapter')"
              >
                上一章
              </button>
              <button
                  type="button"
                  class="px-3 py-1.5 rounded-full border border-slate-600
                       bg-slate-800/90 text-gray-100 hover:bg-slate-700
                       disabled:opacity-40 disabled:cursor-not-allowed
                       transition"
                  :disabled="currentChapterIndex >= totalChapters"
                  @click="$emit('next-chapter')"
              >
                下一章
              </button>
            </div>

            <!-- 章节进度展示 -->
            <div class="flex items-center gap-2 text-[11px] sm:text-xs text-gray-300">
              <span>
                第 {{ safeCurrent }} / {{ safeTotal }} 章
              </span>
              <span class="hidden sm:inline text-gray-500">
                单击屏幕可显示 / 隐藏工具栏
              </span>
            </div>

            <!-- 目录按钮（移动端也能快速打开） -->
            <div class="flex items-center gap-2">
              <button
                  type="button"
                  class="px-3 py-1.5 rounded-full border border-slate-600
                       bg-slate-800/90 text-gray-100 hover:bg-slate-700
                       transition text-[11px] sm:text-xs"
                  @click="$emit('open-directory')"
              >
                章节目录
              </button>
            </div>
          </div>

          <!-- 下：阅读设置 -->
          <div
              class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between
                   text-[11px] sm:text-xs text-gray-200"
          >
            <!-- 字号与行距 -->
            <div class="flex flex-wrap items-center gap-2 sm:gap-3">
              <span class="text-gray-400">字体：</span>
              <div class="flex items-center gap-1.5">
                <button
                    type="button"
                    class="px-2 py-1 rounded-full border border-slate-600
                         bg-slate-800/90 hover:bg-slate-700 transition"
                    @click="changeFontSize(-2)"
                >
                  A-
                </button>
                <span class="w-10 text-center">
                  {{ localFontSize }}px
                </span>
                <button
                    type="button"
                    class="px-2 py-1 rounded-full border border-slate-600
                         bg-slate-800/90 hover:bg-slate-700 transition"
                    @click="changeFontSize(2)"
                >
                  A+
                </button>
              </div>

              <span class="ml-2 text-gray-400">行距：</span>
              <div class="flex items-center gap-1.5">
                <button
                    v-for="opt in lineHeightOptions"
                    :key="opt.value"
                    type="button"
                    class="px-2 py-1 rounded-full border transition"
                    :class="
                    localLineHeight === opt.value
                      ? 'border-blue-400 bg-blue-500/20 text-blue-200'
                      : 'border-slate-600 bg-slate-800/90 hover:bg-slate-700 text-gray-200'
                  "
                    @click="setLineHeight(opt.value)"
                >
                  {{ opt.label }}
                </button>
              </div>
            </div>

            <!-- 主题与版心宽度 -->
            <div class="flex flex-wrap items-center gap-2 sm:gap-3">
              <span class="text-gray-400">主题：</span>
              <div class="flex items-center gap-1.5">
                <button
                    v-for="opt in themeOptions"
                    :key="opt.value"
                    type="button"
                    class="px-2 py-1 rounded-full border transition"
                    :class="
                    localTheme === opt.value
                      ? 'border-blue-400 bg-blue-500/20 text-blue-200'
                      : 'border-slate-600 bg-slate-800/90 hover:bg-slate-700 text-gray-200'
                  "
                    @click="setTheme(opt.value)"
                >
                  {{ opt.label }}
                </button>
              </div>

              <span class="ml-1 text-gray-400">版面：</span>
              <div class="flex items-center gap-1.5">
                <button
                    v-for="opt in widthModeOptions"
                    :key="opt.value"
                    type="button"
                    class="px-2 py-1 rounded-full border transition"
                    :class="
                    localWidthMode === opt.value
                      ? 'border-blue-400 bg-blue-500/20 text-blue-200'
                      : 'border-slate-600 bg-slate-800/90 hover:bg-slate-700 text-gray-200'
                  "
                    @click="setWidthMode(opt.value)"
                >
                  {{ opt.label }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  showToolbar: {
    type: Boolean,
    default: true
  },
  fontSize: {
    type: Number,
    default: 18
  },
  lineHeight: {
    type: Number,
    default: 1.8
  },
  theme: {
    type: String,
    default: 'dark' // dark / light / eye
  },
  widthMode: {
    type: String,
    default: 'medium' // narrow / medium / wide
  },
  currentChapterIndex: {
    type: Number,
    default: 1
  },
  totalChapters: {
    type: Number,
    default: 1
  }
})

const emit = defineEmits(['update-setting', 'prev-chapter', 'next-chapter', 'open-directory'])

const localFontSize = ref(props.fontSize)
const localLineHeight = ref(props.lineHeight)
const localTheme = ref(props.theme)
const localWidthMode = ref(props.widthMode)

watch(
    () => props.fontSize,
    (v) => {
      localFontSize.value = v
    }
)
watch(
    () => props.lineHeight,
    (v) => {
      localLineHeight.value = v
    }
)
watch(
    () => props.theme,
    (v) => {
      localTheme.value = v
    }
)
watch(
    () => props.widthMode,
    (v) => {
      localWidthMode.value = v
    }
)

const lineHeightOptions = [
  { label: '紧凑', value: 1.6 },
  { label: '标准', value: 1.8 },
  { label: '宽松', value: 2.0 }
]

const themeOptions = [
  { label: '深色', value: 'dark' },
  { label: '浅色', value: 'light' },
  { label: '护眼', value: 'eye' }
]

const widthModeOptions = [
  { label: '窄版', value: 'narrow' },
  { label: '标准', value: 'medium' },
  { label: '宽版', value: 'wide' }
]

const safeCurrent = computed(() =>
    props.currentChapterIndex > 0 ? props.currentChapterIndex : 1
)
const safeTotal = computed(() =>
    props.totalChapters > 0 ? props.totalChapters : 1
)

function changeFontSize(delta) {
  let next = localFontSize.value + delta
  if (next < 14) next = 14
  if (next > 28) next = 28
  localFontSize.value = next
  emit('update-setting', { fontSize: next })
}

function setLineHeight(val) {
  localLineHeight.value = val
  emit('update-setting', { lineHeight: val })
}

function setTheme(val) {
  localTheme.value = val
  emit('update-setting', { theme: val })
}

function setWidthMode(val) {
  localWidthMode.value = val
  emit('update-setting', { widthMode: val })
}
</script>
