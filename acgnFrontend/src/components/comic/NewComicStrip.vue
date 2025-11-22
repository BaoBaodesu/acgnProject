<!-- src/components/comic/NewComicStrip.vue -->
<template>
  <section class="content-section comic-section">
    <div class="section-header">
      <h2 class="page-title">{{ title }}</h2>
      <button type="button" class="more-btn" @click="$emit('more')">▷ 更多</button>
    </div>

    <div class="comic-list">
      <div
          class="comic-card"
          v-for="comic in list"
          :key="comic.id"
          @click="$emit('enter', comic.id)"
      >
        <div class="comic-tag" :class="comic.tagClass">{{ comic.tag }}</div>
        <img :src="comic.cover" alt="cover" class="comic-cover" />
        <div class="comic-info">
          <h3 class="comic-title">{{ comic.title }}</h3>
          <p class="comic-date">{{ comic.date }}</p>
          <p class="comic-desc">{{ comic.desc }}</p>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
/**
 * Props:
 * - title：模块标题，支持父组件动态传入
 * - list：漫画数据数组（id, tag, tagClass, title, date, cover, desc）
 */
defineProps({
  title: { type: String, default: "最新连载" },
  list: { type: Array, default: () => [] }
})

defineEmits(["more", "enter"])
</script>

<style scoped>
/* 容器整体布局 */
.comic-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

/* 标题区 */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  font-size: clamp(1.4rem, 1.2rem + 0.3vw, 1.8rem);
  font-weight: 700;
  color: #1f2933;
}

.more-btn {
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.15);
  background: transparent;
  color: #1f2933;
  padding: 6px 16px;
  cursor: pointer;
  transition: background var(--transition-default), border-color var(--transition-default);
}
.more-btn:hover {
  background: rgba(15, 23, 42, 0.08);
  border-color: rgba(15, 23, 42, 0.3);
}

/* 网格布局 */
.comic-list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}
@media (max-width: 1200px) {
  .comic-list { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 1000px) {
  .comic-list { grid-template-columns: repeat(2, 1fr); }
}

/* 卡片样式 */
.comic-card {
  position: relative;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}
.comic-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

/* 封面比例为 B5（7:10） */
.comic-cover {
  width: 100%;
  aspect-ratio: 7 / 10;
  object-fit: cover;
  background-color: #fafafa;
}

.comic-info {
  padding: 10px;
  font-size: 12px;
}

.comic-title {
  font-weight: bold;
  display: block;
}

.comic-date {
  font-size: 13px;
  color: #666;
  margin: 5px 0;
}

.comic-desc {
  font-size: 14px;
  color: #333;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 标签 */
.comic-tag {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 6px;
  font-size: 12px;
  color: #fff;
  border-radius: 4px;
}
.tag-new {
  background: #e74c3c;
}
.tag-continue {
  background: #3498db;
}
</style>
