<template>
  <div class="recommend-list">
    <div class="item" v-for="v in list" :key="v.id" @click="$emit('open', v)">
      <el-image :src="v.cover" fit="cover" class="thumb" />
      <div class="meta">
        <div class="title">{{ v.title }}</div>
        <div class="sub">{{ v.duration }} · {{ v.author }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  list: { type: Array, default: () => [] }
})
defineEmits(['open'])
</script>

<style scoped>
.item{ display:flex; gap:10px; padding:8px; border-radius:8px; cursor:pointer; }
.item:hover{ background:#f5f7fa; }
.thumb{ width:150px; height:84px; border-radius:8px; }
.title{ font-size:14px; font-weight:600; line-height:1.3; }
.sub{ color:#909399; font-size:12px; margin-top:4px; }
</style>
