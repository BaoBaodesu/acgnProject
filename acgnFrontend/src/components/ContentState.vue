<template>
  <div class="content-state">
    <el-skeleton
        v-if="loading"
        :rows="skeletonRows"
        :animated="animated"
        style="width: 100%;"
    />

    <div v-else-if="errorMessage" class="error-box">
      <el-result
          icon="error"
          :title="errorTitle"
          :sub-title="errorMessage"
      >
        <template #extra>
          <el-button type="primary" @click="onRetry">{{ retryText }}</el-button>
        </template>
      </el-result>
    </div>

    <el-empty
        v-else-if="empty"
        :description="emptyDescription"
        class="empty-state"
    />

    <slot v-else />
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  loading: {
    type: Boolean,
    default: false
  },
  error: {
    type: [String, Object],
    default: null
  },
  empty: {
    type: Boolean,
    default: false
  },
  emptyDescription: {
    type: String,
    default: '暂无数据'
  },
  skeletonRows: {
    type: Number,
    default: 4
  },
  animated: {
    type: Boolean,
    default: true
  },
  retryText: {
    type: String,
    default: '重试'
  },
  errorTitle: {
    type: String,
    default: '加载失败'
  }
})

const emit = defineEmits(['retry'])

const errorMessage = computed(() => {
  if (!props.error) return ''
  if (typeof props.error === 'string') return props.error
  if (props.error instanceof Error) return props.error.message || '未知错误'
  if (typeof props.error === 'object') return props.error.message || JSON.stringify(props.error)
  return String(props.error)
})

function onRetry() {
  emit('retry')
}
</script>

<style scoped>
.content-state {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.error-box {
  background-color: #fff;
  border-radius: 8px;
  padding: 16px;
}

.empty-state {
  margin-top: 20px;
}
</style>