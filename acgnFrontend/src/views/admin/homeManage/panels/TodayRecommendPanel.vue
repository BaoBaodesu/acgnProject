<template>
  <standard-panel
    config-key="home.today_recommend"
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
    size: 8,
    orderBy: 'viewCount'
  }
}

const pickerTypes = ['all', 1, 2, 3, 4, 5, 6]
</script>
