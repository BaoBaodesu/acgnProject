<!-- src/components/novel/NovelCard.vue -->
<template>
  <div
      class="group flex flex-col bg-white/90 rounded-xl shadow-sm hover:shadow-md hover:-translate-y-1 transition-all duration-200 cursor-pointer overflow-hidden border border-gray-100"
      @click="emit('click')"
  >
    <!-- 封面 A5 比例 -->
    <div class="relative w-full aspect-[148/210] overflow-hidden bg-gray-100">
      <img
          v-if="cover"
          :src="cover"
          :alt="title"
          loading="lazy"
          class="h-full w-full object-cover group-hover:scale-105 transition-transform duration-300"
      />
      <div
          v-else
          class="flex h-full w-full items-center justify-center text-xs text-gray-400"
      >
        暂无封面
      </div>
      <!-- 状态角标：连载 / 完结 -->
      <div
          v-if="status"
          class="absolute top-2 left-2 px-2 py-0.5 rounded text-xs font-medium
               bg-black/70 text-white backdrop-blur"
      >
        {{ status }}
      </div>
    </div>

    <!-- 文本信息 -->
    <div class="flex flex-col gap-1.5 px-3 py-3">
      <!-- 书名 -->
      <h3
          class="text-sm font-semibold text-gray-900 leading-snug
               line-clamp-2"
      >
        {{ title }}
      </h3>

      <!-- 作者 -->
      <p v-if="author" class="text-xs text-gray-500">
        {{ author }}
      </p>

      <!-- 最新章节 + 阅读进度 -->
      <div class="mt-1 text-[11px] text-gray-600 space-y-0.5">
        <p v-if="latestChapter">
          最新：<span class="text-gray-900">{{ latestChapter }}</span>
        </p>
        <p v-if="lastRead">
          读到：<span class="text-gray-900">{{ lastRead }}</span>
        </p>
      </div>

      <!-- 底部 Meta：更新时间 + 字数/标签 -->
      <div class="mt-1 flex items-center justify-between text-[11px] text-gray-500">
        <span v-if="updatedAt">更新：{{ updatedAt }}</span>
        <span v-if="wordDisplay">{{ wordDisplay }}</span>
      </div>

      <!-- 标签（可选） -->
      <div v-if="tags && tags.length" class="mt-1 flex flex-wrap gap-1">
        <span
            v-for="tag in tags"
            :key="tag"
            class="px-1.5 py-0.5 rounded-full bg-gray-100 text-[10px] text-gray-600"
        >
          {{ tag }}
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  cover: {
    type: String,
    required: true,
  },
  title: {
    type: String,
    required: true,
  },
  author: {
    type: String,
    default: '',
  },
  status: {
    type: String, // 连载 / 完结
    default: '',
  },
  latestChapter: {
    type: String,
    default: '',
  },
  // 用户上次阅读进度：例如 “第 12 章”
  lastRead: {
    type: String,
    default: '',
  },
  updatedAt: {
    type: String,
    default: '',
  },
  // 总字数，可传数字或已格式化字符串
  wordCount: {
    type: [Number, String],
    default: '',
  },
  tags: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['click'])

const wordDisplay = computed(() => {
  if (!props.wordCount) return ''
  if (typeof props.wordCount === 'string') return props.wordCount

  // 简单把数字转成“万字”显示
  const n = props.wordCount
  if (n >= 10000) {
    const w = (n / 10000).toFixed(n % 10000 === 0 ? 0 : 1)
    return `${w} 万字`
  }
  return `${n} 字`
})
</script>
