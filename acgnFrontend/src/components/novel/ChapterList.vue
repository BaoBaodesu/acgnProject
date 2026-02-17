<!-- src/components/novel/ChapterList.vue -->
<template>
  <div class="space-y-3">
    <!-- 头部 -->
    <div
        v-if="showHeader"
        class="flex items-center justify-between mb-1"
    >
      <div>
        <h2 class="text-sm md:text-base font-semibold text-gray-100">
          章节目录
        </h2>
        <p class="mt-0.5 text-[11px] text-gray-500">
          共 {{ chapters.length }} 章，点击章节标题开始阅读
        </p>
      </div>

      <button
          type="button"
          class="text-xs text-gray-300 hover:text-blue-400"
          @click="toggleOrder"
      >
        {{ isAsc ? '升序（1 → N）' : '倒序（N → 1）' }}
      </button>
    </div>

    <!-- 列表主体 -->
    <div
        :class="[
        'overflow-y-auto rounded-xl border bg-slate-950/40 border-slate-800/80',
        maxHeightClass
      ]"
    >
      <ul class="divide-y divide-slate-800/80">
        <li
            v-for="chapter in orderedChapters"
            :key="chapter.id"
            class="px-3 py-2.5 text-sm flex items-center gap-3 cursor-pointer hover:bg-slate-800/80 border-l-2 border-transparent"
            :class="chapter.id === currentId ? 'bg-slate-800/70 border-blue-500' : ''"
            @click="handleSelect(chapter)"
        >
          <!-- 编号 -->
          <span class="text-xs text-gray-500 shrink-0 w-12">
            第 {{ chapter.index }} 章
          </span>

          <!-- 标题 + 信息 -->
          <div class="flex-1 min-w-0">
            <p
                class="text-gray-100 truncate hover:text-blue-400"
                :title="chapter.title"
            >
              {{ chapter.title }}
            </p>
            <p class="mt-0.5 text-[11px] text-gray-500">
              <span v-if="chapter.volumeTitle || chapter.volumeId">
                {{ chapter.volumeTitle || `第${chapter.volumeId}卷` }} ·
              </span>
              <span>
                {{ chapter.publishTime || chapter.publishAtDisplay || '更新时间未知' }}
              </span>
              <span v-if="wordDisplay(chapter)"> · {{ wordDisplay(chapter) }}</span>
            </p>
          </div>

          <!-- VIP 标记 -->
          <span
              v-if="chapter.isVip"
              class="text-[11px] px-1.5 py-0.5 rounded-full bg-amber-500/15 text-amber-300 border border-amber-500/50"
          >
            VIP
          </span>
        </li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  // 章节列表：[{ id, index, title, publishTime, wordCount / wordCountDisplay, isVip }]
  chapters: {
    type: Array,
    default: () => []
  },
  // 当前正在阅读的章节 id
  currentId: {
    type: [Number, String],
    default: null
  },
  // 初始排序：asc / desc
  order: {
    type: String,
    default: 'asc'
  },
  // 是否显示头部标题和提示
  showHeader: {
    type: Boolean,
    default: true
  },
  // 最大高度对应的 Tailwind 类名，例如 "max-h-[520px]"
  maxHeight: {
    type: String,
    default: 'max-h-[520px]'
  }
})

const emit = defineEmits(['select', 'order-change'])

const isAsc = ref(props.order !== 'desc')

watch(
    () => props.order,
    (val) => {
      isAsc.value = val !== 'desc'
    }
)

const orderedChapters = computed(() => {
  const arr = [...props.chapters]
  return isAsc.value ? arr : arr.slice().reverse()
})

const maxHeightClass = computed(() => props.maxHeight || '')

// 字数展示：优先使用 wordCountDisplay，其次根据 wordCount 计算
function wordDisplay(chapter) {
  if (chapter.wordCountDisplay) return chapter.wordCountDisplay
  if (chapter.wordCount == null) return ''
  const n = chapter.wordCount
  if (n >= 10000) {
    const w = (n / 10000).toFixed(n % 10000 === 0 ? 0 : 1)
    return `${w} 万字`
  }
  return `${n} 字`
}

function handleSelect(chapter) {
  if (!chapter || chapter.id == null) return
  emit('select', chapter.id, chapter)
}

function toggleOrder() {
  isAsc.value = !isAsc.value
  emit('order-change', isAsc.value ? 'asc' : 'desc')
}
</script>
