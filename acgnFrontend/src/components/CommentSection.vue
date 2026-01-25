<template>
  <div class="comment-section">
    <!-- 顶部：总数 + 排序 -->
    <div class="header">
      <h3 class="count">{{ total }} 条评论</h3>

      <el-select
        v-if="enableOrder"
        v-model="orderValue"
        size="small"
        class="order"
        @change="onOrderChange"
      >
        <el-option label="按热度" value="hot" />
        <el-option label="按时间" value="new" />
      </el-select>
    </div>

    <!-- 编辑区 -->
    <div v-if="enableInput" class="editor">
      <el-avatar :size="40" :src="resolveAvatar(userAvatar)" />
      <el-input
        v-model="content"
        type="textarea"
        :autosize="{ minRows: 2, maxRows: 4 }"
        :placeholder="placeholder"
        class="input"
      />
      <el-button
        type="primary"
        :disabled="!content.trim()"
        @click="handleSubmit"
      >
        发布
      </el-button>
    </div>

    <el-divider />

    <!-- 骨架屏 -->
    <el-skeleton v-if="loading" :rows="4" animated />

    <!-- 评论列表 -->
    <div v-else>
      <div
        v-for="item in comments"
        :key="item.id"
        class="item"
      >
        <el-avatar :size="36" :src="resolveAvatar(item.avatar)" />
        <div class="body">
          <div class="meta">
            <span class="name">{{ item.username }}</span>
            <span class="time">{{ item.timeText }}</span>
            <el-tag
              v-if="item.pinned"
              type="warning"
              size="small"
            >
              置顶
            </el-tag>
          </div>

          <div class="text">
            {{ item.content }}
          </div>

          <div class="actions">
            <el-button
              text
              size="small"
              @click="handleLike(item.id)"
            >
              {{ item.likedByCurrentUser ? '已赞' : '点赞' }}
              <span v-if="item.likeCount">&nbsp;{{ item.likeCount }}</span>
            </el-button>

            <el-button
              text
              size="small"
              @click="handleDislike(item.id)"
            >
              {{ item.dislikedByCurrentUser ? '已踩' : '踩' }}
              <span v-if="item.dislikeCount">&nbsp;{{ item.dislikeCount }}</span>
            </el-button>

            <el-button
              text
              size="small"
              @click="handleReply(item.id)"
            >
              回复
            </el-button>

            <span
              v-if="item.replyCount"
              class="reply-count"
            >
              {{ item.replyCount }} 条回复
            </span>
          </div>
        </div>
      </div>

      <!-- 加载更多 -->
      <div
        v-if="showLoadMore"
        ref="loadMoreRef"
        class="load-more"
      >
        <el-button
          text
          size="small"
          @click="handleLoadMore"
        >
          加载更多
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { BASE_URL } from '@/api/request'
import defaultAvatar from '@/assets/avatar.png'

const props = defineProps({
  total: { type: Number, default: 0 },
  comments: {
    type: Array,
    default: () => []
  },
  loading: { type: Boolean, default: false },
  order: {
    type: String,
    default: 'hot'
  },
  userAvatar: String,
  enableInput: {
    type: Boolean,
    default: true
  },
  enableOrder: {
    type: Boolean,
    default: true
  },
  placeholder: {
    type: String,
    default: '添加评论…'
  },
  showLoadMore: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits([
  'update:order',
  'submit',
  'like',
  'dislike',
  'reply',
  'load-more'
])

const resolveAvatar = (avatar) => {
  if (!avatar) return defaultAvatar
  if (/^https?:\/\//i.test(avatar)) return avatar
  if (avatar.startsWith('/')) return `${BASE_URL}${avatar}`
  return `${BASE_URL}/${avatar}`
}
const content = ref('')
const orderValue = computed({
  get: () => props.order,
  set: (val) => emit('update:order', val)
})

const loadMoreRef = ref(null)
let observer = null

function onOrderChange(val) {
  emit('update:order', val)
}

function handleSubmit() {
  const text = content.value.trim()
  if (!text) return
  emit('submit', text)
  content.value = ''
}

function handleLike(id) {
  emit('like', id)
}

function handleDislike(id) {
  emit('dislike', id)
}

function handleReply(id) {
  emit('reply', id)
}

function handleLoadMore() {
  if (props.loading) return
  emit('load-more')
}

function setupObserver() {
  if (!loadMoreRef.value) return
  if (observer) observer.disconnect()

  observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        handleLoadMore()
      }
    })
  })

  observer.observe(loadMoreRef.value)
}

onMounted(() => {
  if (props.showLoadMore) {
    nextTick(setupObserver)
  }
})

watch(
  () => props.showLoadMore,
  (val) => {
    if (val) {
      nextTick(setupObserver)
    } else if (observer) {
      observer.disconnect()
    }
  }
)

onBeforeUnmount(() => {
  if (observer) {
    observer.disconnect()
  }
})
</script>

<style scoped>
.comment-section {
  width: 100%;
}

.header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.count {
  font-size: 18px;
  font-weight: 600;
}

.order {
  margin-left: 8px;
}

.editor {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  margin: 12px 0;
}

.input {
  flex: 1;
}

.item {
  display: flex;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f2f5;
}

.body {
  flex: 1;
}

.meta {
  color: #909399;
  margin-bottom: 4px;
  display: flex;
  gap: 10px;
  align-items: center;
}

.name {
  font-weight: 500;
  color: #303133;
}

.text {
  white-space: pre-wrap;
}

.actions {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.reply-count {
  font-size: 12px;
  color: #909399;
}

.load-more {
  padding: 8px 0;
  text-align: center;
}
</style>
