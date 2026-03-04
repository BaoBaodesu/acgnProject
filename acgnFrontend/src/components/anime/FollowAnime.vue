<template>
  <section class="content-section">
    <div class="section-header">
      <h3 class="page-title">我的追番</h3>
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
          <img :src="item.cover" class="follow-cover" />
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
      暂无内容，先去发现喜欢的番剧吧。
    </p>
  </section>
</template>

<script setup>
import { ref, onMounted } from "vue"

// 接收父组件传入的数据（Anime.vue 中 :list="myFollowList"）
const props = defineProps({
  list: {
    type: Array,
    default: () => []
  }
})

// 声明事件，模板里用 $emit('enter', id) 也会生效，这里声明可消除告警并利于类型推导
defineEmits(['enter'])

// 定义 followList 引用，用于控制横向滚动
const followList = ref(null)

// 滚动控制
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
  // 这里可以安全访问 props
  console.log("FollowAnime mounted, list length:", props.list?.length ?? 0)
})
</script>


<style scoped>
.page-title { font-size:22px; font-weight:700; }
.follow-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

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

.follow-card {
  flex: 0 0 auto;
  width: 160px;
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
.follow-cover {
  width: 100%;
  height: 90px;
  object-fit: cover;
}
.card-info {
  padding: 8px;
}
.card-title {
  font-size: 14px;
  font-weight: bold;
}

.empty-text {
  margin-top: 12px;
  font-size: 13px;
  color: #6b7280;
  text-align: center;
}

.arrow {
  position: absolute;
  top: 40%;
  transform: translateY(-50%);
  background: rgba(255,255,255,0.9);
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
