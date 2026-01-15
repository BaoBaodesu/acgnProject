<template>
  <standard-panel
    config-key="home.hot_novel"
    :default-config="defaultConfig"
    :picker-types="pickerTypes"
  />
</template>

<script setup>
import StandardPanel from './StandardPanel.vue'

const defaultConfig = {
  enabled: true,
  mode: 'mix',
  items: [],
  rule: {
    contentTypes: [4],
    size: 6,
    orderBy: 'viewCount'
  }
}

const pickerTypes = [4]
</script>
