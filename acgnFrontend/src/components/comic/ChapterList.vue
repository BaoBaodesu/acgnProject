<template>
  <div class="chapter-list">
    <div class="chapter-list__header">
      <h3 class="chapter-list__title">章节 ({{ chapters.length }})</h3>
      <div class="chapter-list__actions">
        <button
            v-if="canReadAll"
            type="button"
            class="chapter-list__btn"
            @click="readChapter(chapters[0])"
        >
          开始阅读
        </button>
      </div>
    </div>
    <ul class="chapter-list__items">
      <li
          v-for="item in chapters"
          :key="item.id ?? item.chapterId"
          class="chapter-list__item"
      >
        <div class="chapter-list__info">
          <p class="chapter-list__name">{{ formatChapterName(item) }}</p>
          <p class="chapter-list__meta">
            {{ item.publishTime || '发布时间未知' }}
          </p>
        </div>
        <button type="button" class="chapter-list__btn" @click="readChapter(item)">
          阅读
        </button>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'

const props = defineProps({
  chapters: {
    type: Array,
    default: () => [],
  },
  contentId: {
    type: [String, Number],
    default: null,
  },
})

const router = useRouter()
const canReadAll = computed(() => Array.isArray(props.chapters) && props.chapters.length > 0)

const formatChapterName = (item) => {
  if (!item) return '未命名章节'
  const no = item.chapterNo != null ? `第 ${item.chapterNo} 话` : null
  return [no, item.title].filter(Boolean).join(' · ') || '未命名章节'
}

const readChapter = (chapter) => {
  if (!props.contentId || !chapter) return
  const chapterId = chapter.id ?? chapter.chapterId
  const query = chapterId ? { chapterId } : {}
  router.push({ name: 'ReaderModule', params: { id: props.contentId }, query })
}
</script>

<style scoped>
.chapter-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.chapter-list__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.chapter-list__title {
  font-size: 18px;
  font-weight: 700;
  color: #1f2933;
}

.chapter-list__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chapter-list__items {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.chapter-list__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f9fafb;
}

.chapter-list__info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.chapter-list__name {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.chapter-list__meta {
  font-size: 12px;
  color: #6b7280;
}

.chapter-list__btn {
  padding: 6px 12px;
  border-radius: 6px;
  border: 1px solid #1f2933;
  background: #1f2933;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.chapter-list__btn:hover {
  background: #111827;
}
</style>
