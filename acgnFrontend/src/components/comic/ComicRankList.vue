<!-- src/components/comic/ComicRankList.vue -->
<template>
  <div class="module-box">
    <div class="section-header">
      <h2 class="rank-section-title">{{ title }}</h2>
      <button class="more-btn" type="button" @click="emit('more')">▷ 更多</button>
    </div>

    <ul class="rank-list">
      <li
          v-for="(item, idx) in safeItems.slice(0, limit)"
          :key="item.id ?? idx"
          class="rank-item"
          @click="emit('enter', item.id)"
      >
        <span class="rank-num">{{ idx + 1 }}</span>
        <img
            :src="item.cover"
            :alt="item.title"
            class="w-[70px] aspect-[3/4] object-cover rounded bg-slate-100 mx-2"
            loading="lazy"
            decoding="async"
        />
        <div class="rank-info">
          <p class="rank-title">{{ item.title }}</p>
          <p class="rank-extra">{{ item.extra }}</p>
        </div>
      </li>

      <!-- 无数据占位 -->
      <li
          v-if="!safeItems.length"
          class="rank-item"
          style="justify-content:center;color:#888"
      >
        暂无数据
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed } from "vue";

const props = defineProps({
  title: { type: String, default: "" },
  items: { type: Array, default: () => [] },
  limit: { type: Number, default: 5 },
});

const emit = defineEmits(["more", "enter"]);
const safeItems = computed(() => (Array.isArray(props.items) ? props.items : []));
</script>

<style scoped>
/* 容器 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}

/* 标题行 */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.rank-section-title {
  font-size: clamp(1.1rem, 1rem + 0.2vw, 1.35rem);
  font-weight: 700;
  color: #1f2933;
  line-height: 1.2;
}

.more-btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.more-btn:hover {
  background: #f5f5f5;
}

/* 榜单 */
.rank-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.rank-item {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  border-radius: 6px;
}

.rank-item:hover {
  transform: scale(1.02);
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.08);
}

.rank-num {
  width: 22px;
  text-align: center;
  font-weight: 700;
  color: #ff4d4f;
}

/* 封面：B5比例 7:10 */
.rank-cover {
  width: 70px;
  aspect-ratio: 7 / 10;
  object-fit: cover;
  margin: 0 10px;
  border-radius: 4px;
  background-color: #fafafa;
}

/* 信息部分 */
.rank-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.rank-title {
  font-size: 14px;
  font-weight: 700;
  color: #333;
  line-height: 1.3;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.rank-extra {
  font-size: 12px;
  color: #888;
  margin-top: 2px;
}
</style>
