<template>
  <standard-panel
    config-key="home.latest_news"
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
    contentTypes: [],
    size: 5,
    orderBy: 'updateTime'
  }
}

const pickerTypes = ['all', 1, 2, 3, 4, 5, 6]
</script>
