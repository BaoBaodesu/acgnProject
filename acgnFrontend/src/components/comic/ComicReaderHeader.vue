<template>
  <div
      :class="`fixed top-0 left-0 right-0 bg-black/90 backdrop-blur-sm z-50 transition-transform duration-300 ${showToolbar ? 'translate-y-0' : '-translate-y-full'}`"
  >
    <div class="flex items-center justify-between px-4 py-3">
      <div class="flex items-center space-x-4">
        <div class="flex items-center space-x-2">
          <img
              src="@/assets/logo.png"
              alt="Logo"
              class="w-10 h-10"
          />
          <span class="text-sm">漫画</span>
        </div>
        <div class="text-sm text-gray-400">
          首页 &gt; 葬送的芙莉莲 &gt; 第 1 话 冒险的终点
        </div>
      </div>
      <div class="flex items-center space-x-4">
        <button class="px-4 py-2 text-sm">历史</button>
        <button class="px-4 py-2 text-sm">追漫</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { defineProps } from 'vue'

defineProps({
  showToolbar: {
    type: Boolean,
    required: true
  }
})
</script>

