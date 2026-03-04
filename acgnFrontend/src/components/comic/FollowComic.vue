<!-- src/components/comic/FollowComic.vue -->
<template>
  <section class="content-section">
    <div class="section-header">
      <h3 class="page-title">我的追漫</h3>
    </div>

    <div class="follow-wrapper">
      <!-- 左箭头 -->
      <button class="arrow left" @click="scrollLeft">‹</button>

      <!-- 横向滚动区 -->
      <div class="follow-list" ref="followList">
        <div
            class="follow-card"
            v-for="item in list"
            :key="item.id"
            @click="$emit('enter', item.id)"
        >
          <img
              :src="item.cover"
              :alt="item.title"
              class="w-full aspect-[3/4] object-cover bg-slate-100"
              loading="lazy"
              decoding="async"
          />
          <div class="card-info">
            <span class="card-title">{{ item.title }}</span>
          </div>
        </div>
      </div>

      <!-- 右箭头 -->
      <button class="arrow right" @click="scrollRight">›</button>
    </div>

    <p
        v-if="!list || !list.length"
        class="empty-text"
    >
      暂无内容，先去发现喜欢的漫画吧。
    </p>
  </section>
</template>

<script setup>
import { ref, onMounted } from "vue"

// 父组件传入的漫画列表
const props = defineProps({
  list: {
    type: Array,
    default: () => []
  }
})

defineEmits(["enter"])

// 滚动引用
const followList = ref(null)

const scrollLeft = () => {
  if (followList.value) {
    followList.value.scrollBy({ left: -600, behavior: "smooth" })
  }
}
const scrollRight = () => {
  if (followList.value) {
    followList.value.scrollBy({ left: 600, behavior: "smooth" })
  }
}

onMounted(() => {
  console.log("FollowComic mounted, list length:", props.list?.length ?? 0)
})
</script>

<style scoped>
.page-title { font-size:22px; font-weight:700; }
.follow-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

/* 横向滚动区 */
.follow-list {
  display: flex;
  gap: 15px;
  overflow-x: auto;
  scroll-behavior: smooth;
  padding: 10px 0;
  margin-left: 25px;
  margin-right: 25px;
  max-width: 1200px;
}

.follow-list::-webkit-scrollbar {
  height: 8px;
}

.follow-list::-webkit-scrollbar-thumb {
  background: #ccc;
  border-radius: 4px;
}

/* 单个卡片 */
.follow-card {
  flex: 0 0 auto;
  width: 150px;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
  background: #fff;
  transition: transform 0.2s ease;
}

.follow-card:hover {
  transform: translateY(-5px);
}

/* 封面比例改为 B5（7:10） */
.follow-cover {
  width: 100%;
  aspect-ratio: 7 / 10;
  object-fit: cover;
  background-color: #fafafa;
}

.card-info {
  padding: 8px;
}

.card-title {
  font-size: 14px;
  font-weight: bold;
  text-align: center;
  display: block;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-text {
  margin-top: 12px;
  font-size: 13px;
  color: #6b7280;
  text-align: center;
}

/* 左右箭头 */
.arrow {
  position: absolute;
  top: 40%;
  transform: translateY(-50%);
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid #ddd;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  cursor: pointer;
  font-size: 18px;
  line-height: 26px;
  text-align: center;
  z-index: 10;
  transition: transform 0.2s ease;
}

.arrow:hover {
  transform: translateY(-50%) scale(1.05);
}

.arrow.left {
  left: -10px;
}

.arrow.right {
  right: -10px;
}
</style>
