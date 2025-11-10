<template>
  <div ref="scrollContainer" :class="['page-list', directionClass]" class="overflow-auto w-full h-full">
    <div
        v-for="page in pages"
        :key="page.pageNo"
        class="page-item flex-none"
        @click="goToPage(page.pageNo)"
    >
      <img :src="page.imageUrl" :alt="`第${page.pageNo}页`" class="page-img w-full block" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'

const props = defineProps({
  pages: { type: Array, default: () => [] },
  direction: { type: String, default: 'RTL' },
  initialPage: { type: Number, default: 1 }
})
const emit = defineEmits(['pageChanged'])

const scrollContainer = ref(null)

const directionClass = computed(() => {
  if (props.direction === 'VERTICAL') return 'flex-col'
  if (props.direction === 'LTR') return 'flex-row'
  return 'flex-row-reverse'
})

function goToPage(pageNo) {
  emit('pageChanged', pageNo)
  const container = scrollContainer.value
  const items = container?.children
  const idx = props.pages.findIndex(p => p.pageNo === pageNo)
  if (idx >= 0 && items[idx]) {
    items[idx].scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'nearest' })
  }
}

onMounted(() => {
  goToPage(props.initialPage)
})
</script>

<style scoped>
.page-list {
  display: flex;
  gap: 8px;
  height: 100%;
}
.page-item {
  min-width: 100%;
}
.page-img {
  width: 100%;
  height: auto;
}
@media (max-width: 640px) {
  .page-item {
    min-width: 100%;
  }
}
</style>
