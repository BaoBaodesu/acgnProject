<template>
  <standard-panel
    config-key="home.latest"
    :default-config="defaultConfig"
    :picker-types="pickerTypes"
  />
</template>

<script setup>
import StandardPanel from './StandardPanel.vue'

const defaultConfig = {
  enabled: true,
  mode: 'auto',
  items: [],
  rule: {
    contentTypes: [],
    size: 12,
    orderBy: 'updateTime'
  }
}

const pickerTypes = ['all', 1, 2, 3, 4, 5, 6]
</script>
