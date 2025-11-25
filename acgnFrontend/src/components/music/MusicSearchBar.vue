<template>
  <div class="relative w-full max-w-md group">
    <div class="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none">
      <Search class="h-4 w-4 text-gray-400 group-focus-within:text-red-500 transition-colors" />
    </div>

    <input
        type="text"
        :value="modelValue"
        @input="handleInput"
        @keydown.enter="handleEnter"
        :placeholder="placeholder"
        class="block w-full pl-10 pr-8 py-2 bg-gray-100 border-none rounded-lg text-sm text-gray-900 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-red-500/20 focus:bg-white transition-all"
    />

    <div
        v-if="modelValue"
        class="absolute inset-y-0 right-0 pr-2 flex items-center"
    >
      <button
          @click="handleClear"
          class="p-1 text-gray-400 hover:text-gray-600 hover:bg-gray-200 rounded-full transition-colors focus:outline-none"
      >
        <X class="h-3 w-3" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue';
import { Search, X } from 'lucide-vue-next';

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: '搜索'
  }
});

const emit = defineEmits(['update:modelValue', 'search']);

// 处理输入更新
const handleInput = (event) => {
  emit('update:modelValue', event.target.value);
};

// 处理回车搜索
const handleEnter = () => {
  if (props.modelValue.trim()) {
    emit('search', props.modelValue);
  }
};

// 清空搜索
const handleClear = () => {
  emit('update:modelValue', '');
  // 可选：清空时是否触发一次空搜索或重置，视需求而定
};
</script>

