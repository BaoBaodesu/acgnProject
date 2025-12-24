<template>
  <div class="flex items-center gap-3 bg-white border border-gray-200 rounded-lg px-3 py-2 shadow-sm">
    <img :src="item?.avatar" class="w-10 h-10 rounded-full object-cover" />
    <div class="flex flex-col text-sm">
      <span class="font-semibold text-gray-900">{{ item?.nickname || item?.username }}</span>
      <span class="text-gray-600">UID: {{ item?.uid }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  item: any;
}>();
</script>
