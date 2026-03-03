<template>
  <div class="comic-layout">
    <router-view />
  </div>
</template>

<script setup>
</script>

<style scoped>
.comic-layout {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
  min-height: 0;
}
</style>
