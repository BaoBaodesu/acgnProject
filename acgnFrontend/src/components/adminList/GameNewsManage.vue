<template>
  <div class="news-manage admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">游戏新闻管理</h3>
      </div>

      <div class="filter-bar">
        <el-input v-model="filters.keyword" placeholder="标题/摘要关键字" clearable style="width: 220px" />
        <el-select v-model="filters.status" placeholder="状态" clearable style="width: 140px">
          <el-option label="草稿" :value="0" />
          <el-option label="发布" :value="1" />
          <el-option label="下架" :value="2" />
        </el-select>
        <el-select
          v-model="filters.gameId"
          placeholder="关联游戏"
          clearable
          filterable
          style="width: 200px"
        >
          <el-option
            v-for="g in gameOptions"
            :key="g.id"
            :label="g.title"
            :value="g.id"
          />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
        <el-button type="success" :icon="Plus" @click="openCreateDialog">新增</el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="gameTitle" label="关联游戏" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.gameTitle || '-' }}</template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" min-width="170" />
        <el-table-column prop="updateTime" label="更新时间" min-width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button
              v-if="row.status !== 1"
              size="small"
              type="success"
              @click="changeStatus(row, 1)"
            >发布</el-button>
            <el-button
              v-else
              size="small"
              type="warning"
              @click="changeStatus(row, 2)"
            >下架</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="deleteRow(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          background
          layout="prev, pager, next, sizes, jumper"
          :total="pagination.total"
          v-model:page-size="pagination.size"
          v-model:current-page="pagination.page"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑新闻' : '新增新闻'" width="760px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="封面URL">
          <el-input v-model="form.coverUrl" placeholder="可选" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status">
            <el-option label="草稿" :value="0" />
            <el-option label="发布" :value="1" />
            <el-option label="下架" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联游戏">
          <el-select
            v-model="form.gameId"
            placeholder="选择游戏（可清空）"
            clearable
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="g in gameOptions"
              :key="g.id"
              :label="g.title"
              :value="g.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="可选" />
        </el-form-item>
        <el-form-item label="正文" prop="contentText">
          <el-input v-model="form.contentText" type="textarea" :rows="10" placeholder="请输入正文（markdown/纯文本）" />
        </el-form-item>
        <el-form-item label="来源名称">
          <el-input v-model="form.sourceName" placeholder="可选" />
        </el-form-item>
        <el-form-item label="来源链接">
          <el-input v-model="form.sourceUrl" placeholder="可选" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="form.author" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogCancel">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'
import {
  createGameNews,
  deleteGameNews,
  fetchGameNewsDetail,
  fetchGameNewsPage,
  updateGameNews,
  updateGameNewsStatus,
} from '@/api/admin/gameNewsAdminApi'
import { adminRequest } from '@/api/adminRequest'
import '@/assets/styles/admin-card.css'

function unwrapData(resp) {
  if (resp && typeof resp === 'object' && resp.data != null && !Array.isArray(resp.data)) {
    return resp.data
  }
  return resp
}

const loading = ref(false)
const gameOptions = ref([])
const tableData = ref([])

const filters = reactive({ keyword: '', status: null, gameId: '' })
const pagination = reactive({ page: 1, size: 10, total: 0 })

const dialogVisible = ref(false)
const isEdit = ref(false)
const currentId = ref(null)
const formRef = ref()

const form = reactive({
  title: '',
  coverUrl: '',
  status: 0,
  gameId: null,
  summary: '',
  contentText: '',
  sourceName: '',
  sourceUrl: '',
  author: '',
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  contentText: [{ required: true, message: '请输入正文', trigger: 'blur' }],
}

const statusLabel = (status) => ({ 0: '草稿', 1: '发布', 2: '下架' }[status] || '-')
const statusTagType = (status) => ({ 0: 'info', 1: 'success', 2: 'warning' }[status] || 'info')

const fetchList = async () => {
  loading.value = true
  try {
    const resp = await fetchGameNewsPage({
      page: pagination.page,
      size: pagination.size,
      keyword: filters.keyword || undefined,
      status: filters.status,
      gameId: filters.gameId ? Number(filters.gameId) : undefined,
    })
    tableData.value = resp?.records || []
    pagination.total = resp?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '获取新闻列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  fetchList()
}

const resetFilters = () => {
  filters.keyword = ''
  filters.status = null
  filters.gameId = null
  pagination.page = 1
  fetchList()
}

const fetchGameOptions = async () => {
  try {
    const resp = await adminRequest.get('/game/list', {
      params: { pageNo: 1, pageSize: 200 },
    })
    const body = unwrapData(resp)
    const list = body?.records ?? body?.list ?? []
    gameOptions.value = list.map((g) => ({ id: g.id, title: g.title || `游戏 ${g.id}` }))
  } catch (e) {
    gameOptions.value = []
  }
}

const resetForm = () => {
  formRef.value?.clearValidate()
  Object.assign(form, {
    title: '',
    coverUrl: '',
    status: 0,
    gameId: null,
    summary: '',
    contentText: '',
    sourceName: '',
    sourceUrl: '',
    author: '',
  })
}

const openCreateDialog = () => {
  isEdit.value = false
  currentId.value = null
  resetForm()
  dialogVisible.value = true
}

const openEditDialog = async (row) => {
  isEdit.value = true
  currentId.value = row.id
  try {
    const data = await fetchGameNewsDetail(row.id)
    resetForm()
    Object.assign(form, {
      title: data.title,
      coverUrl: data.coverUrl,
      status: data.status,
      gameId: data.gameId,
      summary: data.summary,
      contentText: data.contentText,
      sourceName: data.sourceName,
      sourceUrl: data.sourceUrl,
      author: data.author,
    })
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(error?.message || '获取详情失败')
  }
}

const handleDialogCancel = () => {
  dialogVisible.value = false
  resetForm()
}

const submitForm = () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    try {
      const payload = { ...form, gameId: form.gameId || null }
      if (isEdit.value && currentId.value) {
        await updateGameNews(currentId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await createGameNews(payload)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      fetchList()
    } catch (error) {
      ElMessage.error(error?.message || '保存失败')
    }
  })
}

const changeStatus = async (row, status) => {
  try {
    await updateGameNewsStatus(row.id, status)
    ElMessage.success('状态更新成功')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.message || '状态更新失败')
  }
}

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除新闻【${row.title}】吗？`, '提示', { type: 'warning' })
    await deleteGameNews(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

onMounted(() => {
  fetchGameOptions()
  fetchList()
})
</script>

<style scoped>
.news-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.card-title {
  font-size: 20px;
  font-weight: 600;
}

.filter-bar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0 4px;
}
</style>
