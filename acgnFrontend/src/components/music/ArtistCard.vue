<template>
  <div
      class="group flex flex-col items-center w-44 p-4 bg-white rounded-2xl border border-gray-100 shadow-sm transition-all duration-300 hover:shadow-lg hover:-translate-y-1 cursor-pointer select-none"
      @click="handleClick"
  >
    <div class="relative w-32 h-32 mb-3">
      <img
          v-if="artist.avatarUrl"
          :src="artist.avatarUrl"
          :alt="artist.name"
          class="w-full h-full rounded-full object-cover shadow-sm group-hover:shadow-md transition-shadow duration-300 bg-gray-100"
          loading="lazy"
      />

      <div
          v-else
          class="w-full h-full rounded-full bg-gradient-to-br from-slate-100 to-slate-200 flex items-center justify-center text-slate-400 shadow-inner"
      >
        <span v-if="initials" class="text-2xl font-bold tracking-widest opacity-60">
          {{ initials }}
        </span>
        <User v-else class="w-10 h-10 opacity-50" />
      </div>
    </div>

    <div class="flex flex-col items-center w-full text-center space-y-1">
      <h3
          class="text-[0.95rem] font-bold text-gray-900 truncate w-full px-1 group-hover:text-red-600 transition-colors"
          :title="artist.name"
      >
        {{ artist.name }}
      </h3>

      <p
          v-if="artist.description"
          class="text-xs text-gray-500 w-full line-clamp-2 leading-relaxed px-1 h-8"
          :title="artist.description"
      >
        {{ artist.description }}
      </p>
      <div v-else class="h-8"></div>
    </div>

  </div>
</template>

<script setup>
import { computed } from 'vue';
import { User } from 'lucide-vue-next';

const props = defineProps({
  artist: {
    type: Object,
    required: true,
    // 预期结构: { id, name, avatarUrl?, description? }
  }
});

const emit = defineEmits(['click']);

// 处理点击
const handleClick = () => {
  emit('click', props.artist);
};

// 计算兜底的名称首字母 (用于没有图片时显示)
const initials = computed(() => {
  const name = props.artist.name || '';
  // 取前两个字符并转大写，适用于中英文
  return name.slice(0, 2).toUpperCase();
});
</script>
