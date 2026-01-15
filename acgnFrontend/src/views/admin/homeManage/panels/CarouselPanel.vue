<template>
  <standard-panel
    config-key="home.carousel"
    :default-config="defaultConfig"
    :picker-types="pickerTypes"
    :show-summary="true"
  />
</template>

<script setup>
import StandardPanel from './StandardPanel.vue'

const defaultConfig = {
  enabled: true,
  mode: 'manual',
  items: [],
  rule: {
    contentTypes: [],
    size: 5,
    orderBy: 'updateTime'
  }
}

const pickerTypes = ['all', 1, 2, 3, 4, 5, 6]
</script>
