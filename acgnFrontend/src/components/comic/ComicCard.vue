<!-- src/components/comic/ComicCard.vue -->
<template>
  <div class="comic-card" @click="emit('click')">
    <img
        :src="cover"
        :alt="title"
        class="w-full aspect-[3/4] object-cover bg-slate-100"
        loading="lazy"
        decoding="async"
    />
    <div class="body">
      <div class="row">
        <span class="score" v-if="score">评分 {{ score }}</span>
      </div>
      <h4 class="title">{{ title }}</h4>
      <div class="meta">
        <span v-if="date">{{ date }}</span>
      </div>
      <p v-if="desc" class="desc">{{ desc }}</p>
    </div>
  </div>
</template>

<script setup>
const emit = defineEmits(["click"]);
defineProps({
  cover: { type: String, default: "" },
  title: { type: String, default: "" },
  date: { type: String, default: "" },
  region: { type: String, default: "" },
  desc: { type: String, default: "" },
  tag: { type: String, default: "" },
  score: { type: [String, Number], default: "" }
});
</script>

<style scoped>
/* 外层卡片 */
.comic-card {
  background: #fff;
  border: 1px solid #eee;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.comic-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.08);
}

/* 封面区（B5竖版比例：7:10） */
.cover {
  width: 100%;
  aspect-ratio: 7 / 10;
  object-fit: cover;
  display: block;
  border-radius: 0;
  background-color: #fafafa;
}

/* 内容区 */
.body {
  padding: 10px;
}

.row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.score {
  color: #333;
  font-size: 12px;
}

.title {
  margin: 2px 0 6px;
  font-size: 14px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.meta {
  font-size: 12px;
  color: #888;
}

.desc {
  margin-top: 6px;
  font-size: 13px;
  color: #444;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
