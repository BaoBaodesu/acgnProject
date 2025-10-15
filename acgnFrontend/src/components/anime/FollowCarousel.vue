<template>
  <div class="module-box">
    <div class="section-header"><h2 class="page-title">我的追番</h2></div>
    <div class="follow-wrapper">
      <button class="arrow left" @click="scroll(-600)">‹</button>
      <div class="follow-list" ref="wrap">
        <div class="follow-card" v-for="i in list" :key="i.id" @click="$emit('enter', i.id)">
          <img :src="i.cover" class="follow-cover" />
          <div class="card-info"><span class="card-title">{{ i.title }}</span></div>
        </div>
      </div>
      <button class="arrow right" @click="scroll(600)">›</button>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
const props = defineProps({ list: { type:Array, default:()=>[] }});
const wrap = ref(null);
function scroll(delta){ wrap.value?.scrollBy({ left: delta, behavior: 'smooth' }); }
</script>

<style scoped>
/* 模块容器 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .06);
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.page-title { font-size: 22px; font-weight: 700; }

/* 走马灯 */
.follow-wrapper { position: relative; display: flex; align-items: center; }
.follow-list {
  display: flex;
  gap: 15px;
  overflow-x: auto;
  scroll-behavior: smooth;
  padding: 10px 0;
  margin: 0 25px;
}
.follow-list::-webkit-scrollbar { height: 8px; }
.follow-list::-webkit-scrollbar-thumb { background: #ccc; border-radius: 4px; }

/* 卡片 */
.follow-card {
  flex: 0 0 auto;
  width: 160px;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform .2s;
}
.follow-card:hover { transform: translateY(-4px); }
.follow-cover { width: 100%; height: 90px; object-fit: cover; }
.card-info { padding: 8px; }
.card-title { font-size: 14px; font-weight: 700; }

/* 箭头 */
.arrow {
  position: absolute;
  top: 40%;
  transform: translateY(-50%);
  background: rgba(255, 255, 255, .95);
  border: 1px solid #ddd;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  font-size: 18px;
  cursor: pointer;
}
.arrow.left { left: -10px; }
.arrow.right { right: -10px; }

</style>
