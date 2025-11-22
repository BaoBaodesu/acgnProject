<!-- src/components/novel/FollowNovel.vue -->
<template>
  <section class="mb-8">
    <!-- 头部标题 -->
    <div class="flex items-center justify-between mb-3">
      <h2 class="text-lg font-semibold text-gray-900">我的小说书架</h2>
      <button
          v-if="showViewAll"
          class="text-xs text-blue-500 hover:text-blue-600 hover:underline"
          @click="$emit('view-all')"
      >
        查看全部
      </button>
    </div>

    <!-- 横向滚动书架 -->
    <div class="relative">
      <!-- 左箭头（大屏显示） -->
      <button
          class="hidden md:flex absolute left-0 top-1/2 -translate-y-1/2 z-10
               h-9 w-9 items-center justify-center rounded-full border border-gray-200
               bg-white/95 shadow-sm hover:shadow-md hover:-translate-y-1/2 hover:scale-105
               transition"
          @click="scroll('left')"
      >
        ‹
      </button>

      <!-- 列表 -->
      <div
          ref="listRef"
          class="flex gap-4 overflow-x-auto scroll-smooth pb-2 pr-2 md:px-6"
      >
        <NovelCard
            v-for="item in displayList"
            :key="item.id"
            :cover="item.cover"
            :title="item.title"
            :author="item.author"
            :status="item.status"
            :latest-chapter="item.latestChapter"
            :last-read="item.lastRead"
            :updated-at="item.updatedAt"
            :word-count="item.wordCount"
            :tags="item.tags"
            class="w-40 md:w-44 lg:w-48 flex-shrink-0"
            @click="handleEnter(item.id)"
        />
      </div>

      <!-- 右箭头（大屏显示） -->
      <button
          class="hidden md:flex absolute right-0 top-1/2 -translate-y-1/2 z-10
               h-9 w-9 items-center justify-center rounded-full border border-gray-200
               bg-white/95 shadow-sm hover:shadow-md hover:-translate-y-1/2 hover:scale-105
               transition"
          @click="scroll('right')"
      >
        ›
      </button>
    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import NovelCard from '@/components/novel/NovelCard.vue'
import testCover from '@/assets/images/Ave Mujica123.png'

// 父组件传入书架列表
const props = defineProps({
  // [{ id, cover, title, author, status, latestChapter, lastRead, updatedAt, wordCount, tags }]
  list: {
    type: Array,
    default: () => []
  },
  // 是否显示「查看全部」按钮
  showViewAll: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['enter', 'view-all'])

const listRef = ref(null)

// 本地静态测试数据（当 props.list 为空时使用）
const fallbackList = [
  {
    id: 1,
    cover: testCover,
    title: '葬送的芙莉莲：旅途的起点',
    author: '原作·山田太郎',
    status: '连载',
    latestChapter: '第 12 章 北境的雪',
    lastRead: '第 3 章 出发',
    updatedAt: '2025-11-18',
    wordCount: 320000,
    tags: ['奇幻', '冒险', '旅途']
  },
  {
    id: 2,
    cover: testCover,
    title: '葬送的芙莉莲：千年之后',
    author: '原作·山田太郎',
    status: '连载',
    latestChapter: '第 5 章 再会',
    lastRead: '第 2 章 魔法师',
    updatedAt: '2025-11-16',
    wordCount: 180000,
    tags: ['轻小说', '治愈']
  },
  {
    id: 3,
    cover: testCover,
    title: '葬送的芙莉莲：勇者的记忆',
    author: '原作·山田太郎',
    status: '完结',
    latestChapter: '最终章 勇者',
    lastRead: '序章 芙莉莲',
    updatedAt: '2025-10-01',
    wordCount: 450000,
    tags: ['奇幻', '成长']
  }
]

// 实际展示的数据：优先使用父组件传入
const displayList = computed(() => {
  return props.list && props.list.length ? props.list : fallbackList
})

// 点击卡片，通知父组件进入小说详情/阅读页
function handleEnter(id) {
  if (id == null) return
  emit('enter', id)
}

// 横向滚动
function scroll(direction) {
  const el = listRef.value
  if (!el) return
  const distance = el.clientWidth * 0.8
  const delta = direction === 'left' ? -distance : distance
  el.scrollBy({ left: delta, behavior: 'smooth' })
}
</script>

<style scoped>
/* 隐藏滚动条，可按需要保留或删除 */
div[ref="listRef"]::-webkit-scrollbar {
  display: none;
}
div[ref="listRef"] {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
