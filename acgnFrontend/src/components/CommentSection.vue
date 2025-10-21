<template>
  <div class="comment-section">
    <div class="header">
      <h3 class="count">{{ total }} 条评论</h3>
      <el-select v-model="order" size="small" class="order">
        <el-option label="按热度" value="hot" />
        <el-option label="按时间" value="new" />
      </el-select>
    </div>

    <div class="editor">
      <el-avatar :size="40" :src="userAvatar || defaultAvatar" />
      <el-input
          v-model="content"
          type="textarea"
          :autosize="{minRows:2, maxRows:4}"
          placeholder="添加评论…"
          class="input"
      />
      <el-button type="primary" @click="submit" :disabled="!content.trim()">发布</el-button>
    </div>

    <el-divider />

    <el-skeleton v-if="loading" :rows="4" animated />
    <div v-else>
      <div v-for="c in list" :key="c.id" class="item">
        <el-avatar :size="36" :src="c.avatar || defaultAvatar" />
        <div class="body">
          <div class="meta">
            <span class="name">{{ c.username }}</span>
            <span class="time">{{ c.time }}</span>
          </div>
          <div class="text">{{ c.text }}</div>
          <div class="actions">
            <el-button text size="small">点赞 {{ c.likes }}</el-button>
            <el-button text size="small">回复</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'

const props = defineProps({
  total: { type: Number, default: 0 },
  userAvatar: String
})
const emit = defineEmits(['post'])

const defaultAvatar = '/avatar/default.png'
const order = ref('hot')
const content = ref('')
const loading = ref(false)
const list = ref([])

function submit(){
  const text = content.value.trim()
  if(!text) return
  emit('post', text)
  // 前端先插入一条
  list.value.unshift({
    id: Date.now(),
    username: '我',
    time: '刚刚',
    text,
    likes: 0
  })
  content.value = ''
}

async function load(){
  loading.value = true
  // 这里可替换为后端接口
  await new Promise(r => setTimeout(r, 200))
  list.value = [
    {id:1, username:'用户A', time:'1 天前', text:'好听', likes:12},
    {id:2, username:'用户B', time:'3 天前', text:'舞美很棒', likes:8}
  ]
  loading.value = false
}
onMounted(load)
watch(order, load)
</script>

<style scoped>
.header{ display:flex; align-items:center; gap:12px; }
.count{ font-size:18px; font-weight:600; }
.order{ margin-left:8px; }
.editor{ display:flex; gap:12px; align-items:flex-start; margin:12px 0; }
.input{ flex:1; }
.item{ display:flex; gap:12px; padding:12px 0; border-bottom:1px solid #f0f2f5; }
.body{ flex:1; }
.meta{ color:#909399; margin-bottom:4px; display:flex; gap:10px; }
.text{ white-space:pre-wrap; }
.actions{ margin-top:6px; }
</style>
