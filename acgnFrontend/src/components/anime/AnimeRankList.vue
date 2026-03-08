<template>
  <div class="module-box">
    <div class="section-header">
      <h3>{{ title }}</h3>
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
        <img :src="item.cover" class="rank-cover" loading="lazy" alt="" />
        <div class="rank-info">
          <p class="rank-title">{{ item.title }}</p>
          <p class="rank-extra">{{ item.extra }}</p>
        </div>
      </li>

      <!-- 无数据占位 -->
      <li v-if="!safeItems.length" class="rank-item" style="justify-content:center;color:#888">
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
  limit: { type: Number, default: 5 }
});
const emit = defineEmits(["more", "enter"]);

const safeItems = computed(() => Array.isArray(props.items) ? props.items : []);
</script>

<style scoped>
/* 容器 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .06);
}

/* 标题行 */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.section-header h3 {
  font-size: clamp(1.2rem, 1rem + 0.3vw, 1.6rem);
  font-weight: 700;
  color: #1f2933;
  margin: 0;
}
.more-btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
}

/* 榜单 */
.rank-list { list-style: none; padding: 0; margin: 0; }
.rank-item {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
  background: #fff;
  cursor: pointer;
  transition: transform .2s;
}
.rank-item:hover { transform: scale(1.02); }
.rank-num {
  width: 22px;
  text-align: center;
  font-weight: 700;
  color: #ff4d4f;
}
.rank-cover {
  width: 80px;
  height: 50px;
  object-fit: cover;
  margin: 0 8px;
  border-radius: 4px;
}
.rank-title { font-size: 13px; font-weight: 700; }
.rank-extra { font-size: 12px; color: #888; }
</style>
