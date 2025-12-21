<template>
  <div class="flex items-center gap-3 bg-slate-900 border border-slate-800 rounded-lg px-3 py-2">
    <img :src="item?.avatar" class="w-10 h-10 rounded-full object-cover" />
    <div class="flex flex-col text-sm">
      <span class="font-semibold">{{ item?.nickname || item?.username }}</span>
      <span class="text-slate-400">UID: {{ item?.uid }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  item: any;
}>();
</script>
