<template>
  <div class="tag-manage">
    <div class="header">
      <h3 class="title">标签维护</h3>
      <div class="actions">
        <el-button type="primary" @click="openCreateDialog">新增标签</el-button>
        <el-button @click="refreshTags" :loading="loading">刷新</el-button>
      </div>
    </div>

    <el-table
        :data="tags"
        border
        stripe
        v-loading="loading"
        style="width: 100%"
    >
      <el-table-column prop="id" label="ID" width="200" show-overflow-tooltip />
      <el-table-column prop="name" label="标签名称" min-width="180" />
      <el-table-column label="创建时间" min-width="200">
        <template #default="{ row }">
          <span>{{ formatTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEditDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogMode === 'create' ? '新增标签' : '编辑标签'"
        width="420px"
    >
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称">
          <el-input
              v-model="form.name"
              placeholder="请输入标签名称"
              maxlength="20"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitDialog">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { listTags, createTag, updateTag, deleteTag } from '@/api/tag.js'

const tags = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const form = reactive({
  id: null,
  name: '',
})

function formatTime(value) {
  if (!value) return ''
  if (Array.isArray(value)) {
    const [year, month = 1, day = 1, hour = 0, minute = 0, second = 0] = value
    const date = new Date(year, month - 1, day, hour, minute, second)
    return dayjs(date).format('YYYY-MM-DD HH:mm')
  }
  if (value instanceof Date) {
    return dayjs(value).format('YYYY-MM-DD HH:mm')
  }
  const str = String(value)
  const parsed = dayjs(str)
  if (parsed.isValid()) {
    return parsed.format('YYYY-MM-DD HH:mm')
  }
  return str
}

async function fetchTags() {
  loading.value = true
  try {
    const res = await listTags()
    const list = Array.isArray(res) ? res : []
    tags.value = list
  } catch (error) {
    console.error('获取标签列表失败', error)
    ElMessage.error(error?.message || '获取标签列表失败')
  } finally {
    loading.value = false
  }
}

function refreshTags() {
  fetchTags()
}

function openCreateDialog() {
  dialogMode.value = 'create'
  form.id = null
  form.name = ''
  dialogVisible.value = true
}

function openEditDialog(row) {
  dialogMode.value = 'edit'
  form.id = row.id
  form.name = row.name
  dialogVisible.value = true
}

async function submitDialog() {
  if (!form.name || !form.name.trim()) {
    ElMessage.warning('请输入标签名称')
    return
  }
  saving.value = true
  try {
    const payload = { name: form.name.trim() }
    if (dialogMode.value === 'create') {
      await createTag(payload)
      ElMessage.success('创建成功')
    } else {
      await updateTag(form.id, payload)
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    fetchTags()
  } catch (error) {
    console.error('保存标签失败', error)
    const message = error?.response?.data?.message || error?.message || '保存失败'
    ElMessage.error(message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除标签「${row.name}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteTag(row.id)
    ElMessage.success('删除成功')
    fetchTags()
  } catch (error) {
    console.error('删除标签失败', error)
    const message = error?.response?.data?.message || error?.message || '删除失败'
    ElMessage.error(message)
  }
}

onMounted(() => {
  fetchTags()
})
</script>

<style scoped>
.tag-manage {
  padding: 12px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.title {
  font-size: 20px;
  font-weight: 600;
  margin: 0;
}

.actions {
  display: flex;
  gap: 8px;
}
</style>
