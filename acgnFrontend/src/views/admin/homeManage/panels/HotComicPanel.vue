<template>
  <standard-panel
    config-key="home.hot_comic"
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
    contentTypes: [3],
    size: 6,
    orderBy: 'viewCount'
  }
}

const pickerTypes = [3]
</script>
