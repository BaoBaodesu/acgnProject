<template>
  <standard-panel
    config-key="home.today_album"
    :default-config="defaultConfig"
    :picker-types="pickerTypes"
    :max-items="1"
  />
</template>

<script setup>
import StandardPanel from './StandardPanel.vue'

const defaultConfig = {
  enabled: true,
  mode: 'manual',
  items: [],
  rule: {}
}

const pickerTypes = ['album']
</script>
