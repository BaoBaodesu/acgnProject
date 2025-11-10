<template>
  <div class="h-screen w-screen">
    <ReaderModule :comicId="1001" :chapterId="2001" />
  </div>
</template>

<script setup>
import ReaderModule from '@/components/comic/ReaderModule.vue'
</script>

<style scoped>
/* 无需额外样式 */
</style>
