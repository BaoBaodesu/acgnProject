<!-- src/components/novel/NovelReaderMain.vue -->
<template>
  <!-- 阅读区域 -->
  <div
      ref="readerRef"
      class="absolute inset-0 overflow-y-auto px-2 sm:px-4 lg:px-8 xl:px-12"
      :class="paddingClass"
      @click="handleClick"
      @wheel="handleWheel"
      @mousemove="handleMouseMove"
  >
    <div class="flex justify-center">
      <!-- 文章主体 -->
      <article
          :class="[
          'w-full rounded-2xl shadow-lg border transition-colors duration-200',
          widthClass,
          themeClass
        ]"
          :style="textStyle"
      >
        <!-- 章节标题（可选） -->
        <header v-if="chapterTitle" class="mb-4 border-b pb-3 border-white/5">
          <h1 class="text-xl font-semibold leading-tight">
            {{ chapterTitle }}
          </h1>
        </header>

        <!-- 正文段落 -->
        <section>
          <p
              v-for="(para, index) in paragraphs"
              :key="index"
              class="mb-4 last:mb-0 whitespace-pre-wrap"
          >
            {{ para }}
          </p>
        </section>
      </article>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  // 正文内容：可以是字符串或段落数组
  content: {
    type: [String, Array],
    default: () => []
  },
  // 当前章节标题（用于可选显示）
  chapterTitle: {
    type: String,
    default: ''
  },
  // 阅读设置：{ fontSize, lineHeight, theme, widthMode }
  settings: {
    type: Object,
    default: () => ({
      fontSize: 18,
      lineHeight: 1.8,
      theme: 'dark',
      widthMode: 'medium'
    })
  },
  // 头部 / 工具栏是否显示，用于调整上下内边距
  showUi: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['user-activity'])

const readerRef = ref(null)

// 将内容统一转换为段落数组
const paragraphs = computed(() => {
  if (Array.isArray(props.content)) {
    return props.content.filter((p) => p != null && String(p).trim() !== '')
  }
  if (!props.content) return []
  // 按空行或换行分段
  return String(props.content)
      .split(/\n{2,}|\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean)
})

// 版心宽度样式
const widthClass = computed(() => {
  const mode = props.settings.widthMode || 'medium'
  if (mode === 'narrow') return 'max-w-[640px]'
  if (mode === 'wide') return 'max-w-[960px]'
  return 'max-w-[760px]'
})

// 主题样式
const themeClass = computed(() => {
  const theme = props.settings.theme || 'dark'
  if (theme === 'light') {
    return 'bg-slate-50 border-slate-200 text-slate-900'
  }
  if (theme === 'eye') {
    return 'bg-[#f5f1dd] border-[#e2d7b0] text-[#3f3a2f]'
  }
  // 默认深色
  return 'bg-slate-900/95 border-slate-800 text-gray-100'
})

// 文本样式：字号和行距
const textStyle = computed(() => {
  const size = Number(props.settings.fontSize) || 18
  const lh = Number(props.settings.lineHeight) || 1.8
  return {
    fontSize: `${size}px`,
    lineHeight: lh
  }
})

// 根据 UI 显示状态调整上下 padding
const paddingClass = computed(() =>
    props.showUi ? 'pt-20 pb-16' : 'pt-4 pb-6'
)

// 统一触发用户活动事件，用于外层控制 UI 显示/隐藏
function notifyActivity() {
  emit('user-activity')
}

function handleClick() {
  notifyActivity()
}

function handleWheel() {
  notifyActivity()
}

function handleMouseMove() {
  notifyActivity()
}
</script>
