<template>
  <section class="flex flex-col py-6 border-b border-gray-100/50">
    <div class="px-6 sm:px-8 mb-5">
      <h2 class="text-xl font-bold text-gray-900 tracking-tight">专属精选推荐</h2>
      <p class="text-sm text-gray-500 mt-0.5">根据你的口味量身定制</p>
    </div>
    <div v-if="cards.length" class="px-6 sm:px-8 pb-7">
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 md:gap-5">
        <button
          v-for="card in cards"
          :key="card.id"
          type="button"
          class="group relative text-left rounded-xl overflow-hidden bg-gray-100 shadow-sm hover:shadow-lg transition-shadow focus:outline-none focus:ring-2 focus:ring-red-500 focus:ring-offset-2"
          :class="cardCoverClass"
          @click="emit('card-click', card)"
        >
          <div v-if="card.coverUrl" class="absolute inset-0">
            <img
              :src="resolvedCover(card.coverUrl)"
              alt=""
              class="w-full h-full object-cover scale-105 group-hover:scale-110 transition-transform duration-500"
            />
            <div class="absolute inset-0 bg-black/40 group-hover:bg-black/30 transition-colors" />
          </div>
          <div v-else class="absolute inset-0 bg-gradient-to-br from-gray-300 via-gray-200 to-gray-400" />
          <div class="absolute top-0 right-0 m-2">
            <span v-if="card.badge" class="inline-block px-2 py-0.5 text-xs font-semibold text-white bg-red-600/90 rounded">
              {{ card.badge }}
            </span>
          </div>
          <div class="relative z-10 flex flex-col justify-end p-4 md:p-5 min-h-[180px]">
            <h3 class="text-lg font-bold text-white drop-shadow-md line-clamp-1">{{ card.title }}</h3>
            <p v-if="card.subtitle" class="text-sm text-white/90 mt-0.5 line-clamp-1">{{ card.subtitle }}</p>
            <p v-if="card.description" class="text-xs text-white/80 mt-1 line-clamp-2">{{ card.description }}</p>
          </div>
        </button>
      </div>
    </div>
    <div v-else class="px-6 sm:px-8 pb-7 text-gray-400 text-sm">加载中…</div>
  </section>
</template>

<script setup>
import { toAbsoluteUrl } from '@/api/animeApi.js';

defineProps({
  cards: {
    type: Array,
    default: () => []
  }
});

const emit = defineEmits(['card-click']);

const cardCoverClass = 'aspect-[4/5]';

function resolvedCover(url) {
  return toAbsoluteUrl(url);
}
</script>
