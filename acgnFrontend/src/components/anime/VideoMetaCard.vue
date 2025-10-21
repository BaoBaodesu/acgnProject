<template>
  <div class="meta-card">
    <h2 class="title">{{ title }}</h2>
    <div class="sub">
      第 {{ epNo }} 话 · {{ Math.round((duration||0)/60) }} 分钟
      <span v-if="publishTime"> · 上线：{{ publishTime }}</span>
    </div>
    <el-divider />

    <div class="meta-grid">
      <div class="cover">
        <el-image :src="cover || '/covers/demo.jpg'" fit="cover" />
      </div>
      <div class="info">
        <div class="row"><span class="label">番剧：</span><span class="val">{{ seriesTitle }}</span></div>
        <div class="row"><span class="label">标签：</span><span class="val">{{ tags?.join('、') || '—' }}</span></div>
        <div class="row"><span class="label">地区：</span><span class="val">{{ region || '—' }}</span></div>
        <div class="row"><span class="label">状态：</span><span class="val">{{ statusText }}</span></div>
        <div class="row"><span class="label">简介：</span><span class="val intro">{{ summary || '暂无简介' }}</span></div>
      </div>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  title: String,
  epNo: Number,
  duration: Number,
  publishTime: String,
  cover: String,
  seriesTitle: String,
  tags: Array,
  region: String,
  statusText: { type: String, default: '连载中' },
  summary: String
})
</script>

<style scoped>
.title{ font-size:20px; font-weight:600; }
.sub{ color:#666; margin-top:4px; }
.meta-grid{
  display:grid; grid-template-columns: 240px 1fr; gap:16px; align-items:start;
}
.cover :deep(img){ width:100%; height:160px; border-radius:8px; }
.row{ margin:6px 0; }
.label{ color:#909399; margin-right:6px; }
.intro{ color:#303133; display:-webkit-box; -webkit-line-clamp:3; -webkit-box-orient:vertical; overflow:hidden; }
</style>
