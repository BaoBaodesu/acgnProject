<template>
  <div class="anime-layout">
    <router-view />
  </div>
</template>

<script setup>
</script>

<style scoped>
.anime-layout {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
  min-height: 0;
}
</style>
