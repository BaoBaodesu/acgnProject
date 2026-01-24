<!-- src/components/novel/NovelRecommendList.vue -->
<template>
  <section class="mb-8">
    <!-- 头部：标题 + 换一批 + 更多 -->
    <div class="flex items-center justify-between mb-3">
      <div class="flex items-center gap-2">
        <h2 class="text-lg font-semibold text-gray-100">
          {{ title }}
        </h2>
        <span class="text-xs text-gray-400">
          为你推荐的轻小说 / 网文
        </span>
      </div>

      <div class="flex items-center gap-2 text-xs">
        <button
            v-if="enableRefresh"
            type="button"
            class="px-2.5 py-1 rounded-full border border-slate-600
                 bg-slate-900/80 text-gray-100 hover:bg-slate-800 transition"
            @click="handleRefresh"
        >
          换一批
        </button>
        <button
            v-if="showMore"
            type="button"
            class="text-blue-400 hover:text-blue-300 hover:underline"
            @click="handleMore"
        >
          查看更多
        </button>
      </div>
    </div>

    <!-- 推荐列表：网格布局 -->
    <div
        class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 xl:grid-cols-5 gap-4"
    >
      <NovelCard
          v-for="item in displayList"
          :key="item.id"
          :cover="item.cover"
          :title="item.title"
          :author="item.author"
          :status="item.statusLabel"
          :latest-chapter="item.latestChapter"
          :last-read="item.lastRead"
          :updated-at="item.updatedAtDisplay"
          :word-count="item.wordCount"
          :tags="item.tags"
          @click="handleEnter(item.id)"
      />
    </div>

    <!-- 无数据提示（一般只有在 props.list 为空且 fallback 也被禁用时才会出现） -->
    <p
        v-if="!displayList.length"
        class="mt-4 text-xs text-gray-500 text-center"
    >
      暂无推荐小说，稍后再来看看吧。
    </p>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import NovelCard from '@/components/novel/NovelCard.vue'

const props = defineProps({
  // 推荐列表数据：
  // [{ id, cover, title, author, statusLabel, latestChapter,
  //    lastRead, updatedAtDisplay, wordCount, tags }]
  list: {
    type: Array,
    default: () => []
  },
  title: {
    type: String,
    default: '推荐小说'
  },
  showMore: {
    type: Boolean,
    default: true
  },
  enableRefresh: {
    type: Boolean,
    default: true
  },
  // 一次显示多少条（对换一批行为有用）
  pageSize: {
    type: Number,
    default: 10
  }
})

const emit = defineEmits(['enter', 'more', 'refresh-page'])

// 源数据：由外部传入
const sourceList = computed(() =>
    props.list && props.list.length ? props.list : []
)

// 当前页索引（用于“换一批”）
const pageIndex = ref(0)

const displayList = computed(() => {
  if (!sourceList.value.length) return []
  const size = props.pageSize > 0 ? props.pageSize : sourceList.value.length
  const start = (pageIndex.value * size) % sourceList.value.length
  const result = []

  for (let i = 0; i < size && i < sourceList.value.length; i++) {
    const idx = (start + i) % sourceList.value.length
    result.push(sourceList.value[idx])
  }
  return result
})

function handleEnter(id) {
  if (id == null) return
  emit('enter', id)
}

function handleMore() {
  emit('more')
}

function handleRefresh() {
  pageIndex.value += 1
  emit('refresh-page', { pageIndex: pageIndex.value })
}
</script>
