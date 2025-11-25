<template>
  <section class="flex flex-col py-6 border-b border-gray-100/50 last:border-0">

    <div class="flex items-end justify-between px-8 mb-5">
      <div>
        <h2 class="text-xl font-bold text-gray-900 tracking-tight">
          {{ title }}
        </h2>
        <p v-if="subtitle" class="text-sm text-gray-500 mt-0.5">
          {{ subtitle }}
        </p>
      </div>

      <button class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors focus:outline-none">
        查看全部
        <ChevronRight class="w-4 h-4 ml-0.5 transition-transform group-hover:translate-x-0.5" />
      </button>
    </div>

    <!-- 卡片横向列表：保留左右内边距，显示横向滚动条 -->
    <div class="flex overflow-x-auto overflow-y-hidden px-8 pb-6 space-x-6 scroll-smooth snap-x snap-mandatory">
      <MusicCard
          v-for="item in items"
          :key="item.id"
          v-bind="item"
          class="flex-shrink-0 snap-start"
          @click="handleCardClick"
          @play="handlePlayItem"
      />

      <div class="w-2 flex-shrink-0"></div>
    </div>


      <div class="w-2 flex-shrink-0"></div>
    </div>

  </section>
</template>

<script setup>
import { ChevronRight } from 'lucide-vue-next';
import MusicCard from './MusicCard.vue';

const props = defineProps({
  title: {
    type: String,
    required: true
  },
  subtitle: {
    type: String,
    default: ''
  },
  items: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['card-click', 'play-item']);

const handleCardClick = (id) => {
  const item = props.items.find(i => i.id === id);
  emit('card-click', item);
};

const handlePlayItem = (id) => {
  const item = props.items.find(i => i.id === id);
  emit('play-item', item);
};
</script>

<style scoped>
/* 隐藏滚动条但保留滚动功能 */
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
