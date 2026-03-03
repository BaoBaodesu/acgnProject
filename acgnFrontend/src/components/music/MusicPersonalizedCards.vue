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
          class="group relative text-left rounded-2xl overflow-hidden shadow-md
                 hover:shadow-2xl hover:scale-[1.02]
                 transition-all duration-300 focus:outline-none focus:ring-2
                 focus:ring-red-500 focus:ring-offset-2 aspect-[3/4]"
          @click="emit('card-click', card)"
        >
          <div class="absolute inset-0 overflow-hidden">
            <img
              v-if="card.coverUrl"
              :src="resolvedCover(card.coverUrl)"
              alt=""
              aria-hidden="true"
              class="w-full h-full object-cover scale-125 blur-2xl brightness-75 saturate-150 transform-gpu"
            />
            <div v-else class="w-full h-full bg-gradient-to-br from-gray-600 to-gray-900" />
          </div>

          <div class="absolute top-0 left-0 right-0 overflow-hidden" style="height: 75%;">
            <img
              v-if="card.coverUrl"
              :src="resolvedCover(card.coverUrl)"
              :alt="card.title"
              class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
            />
            <div v-else class="w-full h-full bg-gradient-to-br from-gray-300 via-gray-200 to-gray-400" />
          </div>

          <div
            class="absolute left-0 right-0 pointer-events-none"
            style="top: 58%; height: 18%;
                   background: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,0.5) 100%);"
          />

          <div
            class="absolute bottom-0 left-0 right-0"
            style="height: 28%;
                   backdrop-filter: blur(20px) saturate(1.6) brightness(0.5);
                   -webkit-backdrop-filter: blur(20px) saturate(1.6) brightness(0.5);
                   background: rgba(8, 8, 12, 0.45);"
          >
            <div class="mx-3 border-t border-white/10" />
            <div class="px-3 pt-2 pb-3 flex flex-col gap-1">
              <h3 class="text-[0.85rem] font-semibold text-white leading-snug line-clamp-1 drop-shadow">
                {{ card.title }}
              </h3>
              <p v-if="card.subtitle" class="text-[0.72rem] text-white/65 leading-snug line-clamp-1">
                {{ card.subtitle }}
              </p>
              <p v-if="card.description" class="text-[0.68rem] text-white/55 leading-snug line-clamp-2">
                {{ card.description }}
              </p>
            </div>
          </div>

          <div v-if="card.badge" class="absolute top-2.5 right-2.5 z-30">
            <span
              class="inline-block px-2 py-0.5 text-[10px] font-bold text-white uppercase tracking-wide rounded-md"
              style="background: rgba(0,0,0,0.50); backdrop-filter: blur(8px);"
            >
              {{ card.badge }}
            </span>
          </div>

          <div class="absolute inset-0 bg-black/0 group-hover:bg-black/10 transition-colors duration-300 pointer-events-none" />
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

function resolvedCover(url) {
  return toAbsoluteUrl(url);
}
</script>
