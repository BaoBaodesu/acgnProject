<template>
  <div v-if="items && items.length" class="space-y-3">
    <div class="text-sm font-semibold text-slate-200">{{ title }}</div>
    <div class="space-y-3">
      <slot v-for="item in items" :item="item" :key="item.id || item.uid" />
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string;
  items: any[];
}>();
</script>
