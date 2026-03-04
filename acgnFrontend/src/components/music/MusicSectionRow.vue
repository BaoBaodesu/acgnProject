<template>
  <section class="flex flex-col py-6 border-b border-gray-100/50 last:border-0">
    <div class="flex items-end justify-between px-6 sm:px-8 mb-5">
      <div>
        <h2 class="text-xl font-bold text-gray-900 tracking-tight">
          {{ title }}
        </h2>
        <p v-if="subtitle" class="text-sm text-gray-500 mt-0.5">
          {{ subtitle }}
        </p>
      </div>

      <router-link
          v-if="moreTo"
          :to="moreTo"
          class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors focus:outline-none"
      >
        查看全部
        <ChevronRight
            class="w-4 h-4 ml-0.5 transition-transform group-hover:translate-x-0.5"
        />
      </router-link>
      <button
          v-else
          class="group flex items-center text-sm font-medium text-red-500 hover:text-red-600 transition-colors focus:outline-none"
      >
        查看全部
        <ChevronRight
            class="w-4 h-4 ml-0.5 transition-transform group-hover:translate-x-0.5"
        />
      </button>
    </div>

    <div v-if="slicedItems.length" ref="listWrapper" class="relative group/list px-6 sm:px-8 pb-7">
      <button
          type="button"
          class="absolute left-0 top-1/2 -translate-y-1/2 -translate-x-1/2 z-10 h-11 w-11 rounded-full bg-white shadow-lg ring-1 ring-black/5 flex items-center justify-center text-gray-700 transition-opacity duration-300 opacity-0 pointer-events-none group-hover/list:opacity-100 group-hover/list:pointer-events-auto hover:scale-105 focus:outline-none"
          :class="{ 'pointer-events-none opacity-0': isAtStart }"
          @click="() => scrollByStep('left')"
      >
        <ChevronLeft class="w-5 h-5" />
      </button>

      <div
          ref="scrollContainer"
          class="flex overflow-x-auto overflow-y-hidden gap-5 scroll-smooth snap-x snap-mandatory scrollbar-hide"
          @scroll="handleScroll"
      >
        <div ref="startSentinel" class="shrink-0 w-px h-px" aria-hidden="true" />
        <MusicCard
            v-for="item in slicedItems"
            :key="item.id"
            v-bind="item"
            class="flex-shrink-0 snap-start"
            :style="{ width: cardWidthStyle }"
            @click="handleCardClick"
            @play="handlePlayItem"
        />
      </div>
      <div ref="endSentinel" class="shrink-0 w-px h-px" aria-hidden="true" />

      <button
          type="button"
          class="absolute right-0 top-1/2 -translate-y-1/2 translate-x-1/2 z-10 h-11 w-11 rounded-full bg-white shadow-lg ring-1 ring-black/5 flex items-center justify-center text-gray-700 transition-opacity duration-300 opacity-0 pointer-events-none group-hover/list:opacity-100 group-hover/list:pointer-events-auto hover:scale-105 focus:outline-none"
          :class="{ 'pointer-events-none opacity-0': isAtEnd }"
          @click="() => scrollByStep('right')"
      >
        <ChevronRight class="w-5 h-5" />
      </button>
    </div>
    <div v-else class="px-6 sm:px-8 pb-7 text-gray-400 text-sm">
      内容为空
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { ChevronLeft, ChevronRight } from 'lucide-vue-next';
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
  },
  moreTo: {
    type: [Object, String],
    default: null
  }
});

const emit = defineEmits(['card-click', 'play-item']);

const scrollContainer = ref(null);
const listWrapper = ref(null);
const startSentinel = ref(null);
const endSentinel = ref(null);
const containerWidth = ref(0);
const isAtStart = ref(true);
const isAtEnd = ref(false);
let observer = null;

const visibleCount = computed(() => {
  const width = containerWidth.value || window.innerWidth;
  if (width >= 1536) return 7;
  if (width >= 1280) return 6;
  if (width >= 1024) return 5;
  if (width >= 768) return 4;
  if (width >= 640) return 3;
  return 2;
});

const gapPx = 20; // gap-5
const horizontalPadding = computed(() => (containerWidth.value > 640 ? 32 : 24));

const cardWidthNumber = computed(() => {
  const wrapperWidth = containerWidth.value || window.innerWidth;
  const available = Math.max(wrapperWidth - horizontalPadding.value * 2 - gapPx * (visibleCount.value - 1), 0);
  const width = available / visibleCount.value;
  return Math.min(Math.max(width, 150), 220);
});

const cardWidthStyle = computed(() => `${cardWidthNumber.value}px`);

const slicedItems = computed(() => props.items.slice());

const updateContainerWidth = () => {
  containerWidth.value = listWrapper.value?.clientWidth || window.innerWidth;
  nextTick(updateScrollState);
};

const updateScrollState = () => {
  const container = scrollContainer.value;
  if (!container) return;
  const maxScrollLeft = container.scrollWidth - container.clientWidth - 1;
  isAtStart.value = container.scrollLeft <= 0;
  isAtEnd.value = container.scrollLeft >= maxScrollLeft;
};

const cleanupObserver = () => {
  if (observer) {
    observer.disconnect();
    observer = null;
  }
};

const setupObserver = () => {
  const container = scrollContainer.value;
  if (!container) return;

  cleanupObserver();

  observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.target === startSentinel.value) {
            isAtStart.value = entry.isIntersecting;
          }
          if (entry.target === endSentinel.value) {
            isAtEnd.value = entry.isIntersecting;
          }
        });
      },
      {
        root: container,
        threshold: 1
      }
  );

  if (startSentinel.value) observer.observe(startSentinel.value);
  if (endSentinel.value) observer.observe(endSentinel.value);
};

const handleScroll = () => {
  updateScrollState();
};

const scrollByStep = (direction) => {
  const container = scrollContainer.value;
  if (!container) return;
  const step = (cardWidthNumber.value + gapPx) * visibleCount.value;
  const maxScroll = container.scrollWidth - container.clientWidth;
  const target = Math.min(
      Math.max(container.scrollLeft + (direction === 'left' ? -step : step), 0),
      maxScroll
  );

  container.scrollTo({
    left: target,
    behavior: 'smooth'
  });
};

onMounted(() => {
  updateContainerWidth();
  updateScrollState();
  nextTick(setupObserver);
  window.addEventListener('resize', updateContainerWidth);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateContainerWidth);
  cleanupObserver();
});

watch(() => props.items.length, () => {
  nextTick(() => {
    updateScrollState();
    setupObserver();
  });
});

const handleCardClick = (id) => {
  const item = props.items.find((i) => i.id === id);
  emit('card-click', item);
};

const handlePlayItem = (id) => {
  const item = props.items.find((i) => i.id === id);
  emit('play-item', item);
};
</script>

<style scoped>

</style>
