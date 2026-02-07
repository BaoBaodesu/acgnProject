<template>
  <div class="inline-flex items-center p-1 bg-gray-100/80 rounded-lg select-none">
    <button
        v-for="tab in tabs"
        :key="tab.key"
        @click="handleSelect(tab.key)"
        class="relative px-4 py-1.5 text-sm font-medium rounded-md transition-all duration-200 focus:outline-none"
        :class="[
        modelValue === tab.key
          ? 'bg-white text-gray-900 shadow-sm'
          : 'text-gray-500 hover:text-gray-700 hover:bg-gray-200/50'
      ]"
    >
      {{ tab.label }}
    </button>
  </div>
</template>

<script setup>
import { computed } from 'vue';
const props = defineProps({
  modelValue: {
    type: String,
    required: true
  },
  tabs: {
    type: Array,
    default: () => ([
      { key: 'recent', label: '最近添加' },
      { key: 'artists', label: '艺人' },
      { key: 'albums', label: '专辑' },
      { key: 'playlists', label: '播放列表' },
    ])
  }
});

const emit = defineEmits(['update:modelValue']);

const tabs = computed(() => props.tabs);

const handleSelect = (key) => {
  emit('update:modelValue', key);
};
</script>
