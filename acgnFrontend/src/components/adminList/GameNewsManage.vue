<template>
  <div class="news-manage">
    <h3 class="news-title">游戏新闻管理</h3>

    <div class="toolbar">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索标题/摘要关键词"
        clearable
        class="toolbar-input"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="filters.status" placeholder="选择状态" clearable class="toolbar-select">
        <el-option label="草稿" :value="0" />
        <el-option label="发布" :value="1" />
        <el-option label="下架" :value="2" />
      </el-select>
      <el-select
        v-model="filters.gameId"
        placeholder="关联游戏"
        clearable
        filterable
        class="toolbar-select toolbar-select-wide"
      >
        <el-option v-for="g in gameOptions" :key="g.id" :label="g.title" :value="g.id" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openCreateDialog">新增</el-button>
    </div>

    <el-table :data="tableData" border row-key="id" v-loading="loading" style="width: 100%">
      <el-table-column label="新闻信息" min-width="640">
        <template #default="{ row }">
          <div
            class="admin-card-row"
            :class="{ 'is-hover': hoverRowId === row.id }"
            @mouseenter="hoverRowId = row.id"
            @mouseleave="hoverRowId = null"
          >
            <div class="admin-card-thumb admin-card-thumb-16x9">
              <el-image
                v-if="resolveNewsCover(row)"
                :src="resolveNewsCover(row)"
                fit="cover"
                :preview-src-list="[resolveNewsCover(row)]"
                :preview-teleported="true"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">暂无封面</div>
                </template>
              </el-image>
              <div v-else class="admin-thumb-placeholder">暂无封面</div>
            </div>

            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.title">
                  {{ row.title || '未命名新闻' }}
                </div>
                <el-tag size="small" :type="statusTagType(row.status)">
                  {{ statusLabel(row.status) }}
                </el-tag>
              </div>

              <div class="admin-card-meta">
                <span>新闻 ID：{{ row.id }}</span>
              </div>
              <div class="admin-card-meta">
                <span>关联游戏：{{ row.gameTitle || '-' }}</span>
              </div>
              <div class="admin-card-meta">
                <span>发布时间：{{ row.publishTime || '-' }}</span>
                <span>更新时间：{{ row.updateTime || '-' }}</span>
              </div>
              <div class="admin-card-meta">
                <span>来源：{{ row.sourceName || '-' }}</span>
                <span>作者：{{ row.author || '-' }}</span>
              </div>

              <div
                class="admin-card-action-bar"
                :class="{
                  'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id,
                }"
              >
                <div class="admin-card-action-buttons">
                  <el-button
                    class="admin-card-action-btn"
                    type="primary"
                    size="small"
                    @click="openEditDialog(row)"
                  >
                    编辑信息
                  </el-button>
                  <el-button
                    class="admin-card-action-btn"
                    type="primary"
                    size="small"
                    plain
                    @click="openContentDialog(row)"
                  >
                    编辑正文
                  </el-button>
                  <el-button
                    v-if="row.status !== 1"
                    class="admin-card-action-btn"
                    type="success"
                    size="small"
                    @click="changeStatus(row, 1)"
                  >
                    发布
                  </el-button>
                  <el-button
                    v-else
                    class="admin-card-action-btn"
                    type="warning"
                    size="small"
                    @click="changeStatus(row, 2)"
                  >
                    下架
                  </el-button>
                  <el-button
                    class="admin-card-delete-btn"
                    type="danger"
                    size="small"
                    @click="deleteRow(row)"
                  >
                    删除
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :page-sizes="[6, 10, 20, 50]"
        layout="total, prev, pager, next, sizes, jumper"
        :total="pagination.total"
        :background="true"
        @current-change="fetchList"
        @size-change="fetchList"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑新闻' : '新增新闻'" width="760px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="news-form">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="封面（选填）">
          <CoverUploadCropper
            v-model="coverModel"
            :pending-file="form.pendingCoverFile"
            :uploader="uploadGameNewsCover"
            :aspect-ratios="coverAspectRatios"
            defer-upload
            @update:pending-file="val => form.pendingCoverFile = val"
          />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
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
            <el-option v-for="g in gameOptions" :key="g.id" :label="g.title" :value="g.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="可选" />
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

    <el-dialog
      v-model="contentDialogVisible"
      title="编辑正文"
      width="900px"
      destroy-on-close
      :before-close="handleContentDialogBeforeClose"
    >
      <GameNewsContentEditor
        v-model="contentForm.contentHtml"
        v-model:textValue="contentForm.contentText"
        :news-id="contentEditId"
        :news-title="form.title"
      />
      <template #footer>
        <el-button @click="handleContentDialogCloseClick">关闭</el-button>
        <el-button type="primary" @click="submitContent">保存正文</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createGameNews,
  deleteGameNews,
  fetchGameNewsDetail,
  fetchGameNewsPage,
  updateGameNews,
  updateGameNewsContent,
  updateGameNewsStatus,
} from '@/api/admin/gameNewsAdminApi'
import { adminRequest } from '@/api/adminRequest'
import CoverUploadCropper from '@/components/music/CoverUploadCropper.vue'
import { toAbsoluteUrl, uploadCover } from '@/api/animeApi.js'
import GameNewsContentEditor from '@/components/game/GameNewsContentEditor.vue'
import { useAdminSettings } from '@/js/adminSettings.js'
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
const hoverRowId = ref(null)

const { getSettings } = useAdminSettings()
const adminSettings = getSettings()

const filters = reactive({ keyword: '', status: null, gameId: null })
const pagination = reactive({ page: 1, size: 6, total: 0 })

const dialogVisible = ref(false)
const contentDialogVisible = ref(false)
const isEdit = ref(false)
const currentId = ref(null)
const contentEditId = ref(null)
const formRef = ref()

const contentForm = reactive({ contentText: '', contentHtml: '' })
const originalContent = reactive({ contentText: '', contentHtml: '' })

const coverAspectRatios = [
  { label: '16:9', value: '16:9', ratio: 16 / 9, width: 1280, height: 720 },
  { label: '9:16', value: '9:16', ratio: 9 / 16, width: 1080, height: 1920 },
  { label: '3:4', value: '3:4', ratio: 3 / 4, width: 1200, height: 1600 },
  { label: 'A5', value: 'A5', ratio: 148 / 210, width: 1480, height: 2100 },
  { label: '1:1', value: '1:1', ratio: 1, width: 1080, height: 1080 },
  { label: '4:3', value: '4:3', ratio: 4 / 3, width: 1200, height: 900 },
]

const form = reactive({
  title: '',
  coverUrl: '',
  pendingCoverFile: null,
  status: 0,
  gameId: null,
  summary: '',
  contentText: '',
  contentHtml: '',
  sourceName: '',
  sourceUrl: '',
  author: '',
})

const coverModel = computed({
  get: () => {
    if (!form.coverUrl) return ''
    if (form.coverUrl.startsWith('blob:') || form.coverUrl.startsWith('data:')) return form.coverUrl
    return toAbsoluteUrl(form.coverUrl)
  },
  set: (value) => {
    form.coverUrl = value
  },
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

const statusLabel = (status) => ({ 0: '草稿', 1: '发布', 2: '下架' }[status] || '-')
const statusTagType = (status) => ({ 0: 'info', 1: 'success', 2: 'warning' }[status] || 'info')

async function uploadGameNewsCover(file) {
  const res = await uploadCover({
    file,
    type: 'game-news',
    refId: currentId.value || undefined,
    title: form.title || 'game-news-cover',
  })
  return res?.data || ''
}

const resolveNewsCover = (row) => {
  const url = row?.coverUrl || row?.cover || ''
  return url ? toAbsoluteUrl(url) : ''
}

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
    const raw = resp?.data ?? resp
    const list = raw?.records ?? resp?.records ?? []
    const total = typeof raw?.total === 'number' ? raw.total : (resp?.total ?? 0)
    tableData.value = list.map((item) => ({
      ...item,
      coverUrl: item?.coverUrl || item?.cover || '',
    }))
    pagination.total = total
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
  } catch (_) {
    gameOptions.value = []
  }
}

const resetForm = () => {
  formRef.value?.clearValidate()
  Object.assign(form, {
    title: '',
    coverUrl: '',
    pendingCoverFile: null,
    status: 0,
    gameId: null,
    summary: '',
    contentText: '',
    contentHtml: '',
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
      title: data.title || '',
      coverUrl: data.coverUrl || '',
      pendingCoverFile: null,
      status: data.status ?? 0,
      gameId: data.gameId ?? null,
      summary: data.summary || '',
      contentText: data.contentText || '',
      contentHtml: data.contentHtml || '',
      sourceName: data.sourceName || '',
      sourceUrl: data.sourceUrl || '',
      author: data.author || '',
    })
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(error?.message || '获取详情失败')
  }
}

const openContentDialog = async (row) => {
  contentEditId.value = row.id
  try {
    const data = await fetchGameNewsDetail(row.id)
    contentForm.contentText = data.contentText || ''
    contentForm.contentHtml = data.contentHtml || ''
    originalContent.contentText = contentForm.contentText
    originalContent.contentHtml = contentForm.contentHtml
    contentDialogVisible.value = true
  } catch (error) {
    ElMessage.error(error?.message || '获取正文失败')
  }
}

const submitContent = async () => {
  if (contentEditId.value == null) return
  try {
    await updateGameNewsContent(contentEditId.value, {
      contentText: contentForm.contentText || '',
      contentHtml: contentForm.contentHtml || '',
    })
    ElMessage.success('正文已保存')
    contentDialogVisible.value = false
    fetchList()
  } catch (error) {
    ElMessage.error(error?.message || '保存正文失败')
  }
}

const handleContentDialogBeforeClose = (done) => {
  const text = (contentForm.contentText || '').trim()
  const html = (contentForm.contentHtml || '').trim()
  const originalText = (originalContent.contentText || '').trim()
  const originalHtml = (originalContent.contentHtml || '').trim()
  const hasAnyContent = text.length > 0 || html.length > 0
  const changed = text !== originalText || html !== originalHtml
  if (hasAnyContent || changed) {
    ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        done()
      })
      .catch(() => {})
  } else {
    done()
  }
}

const handleContentDialogCloseClick = () => {
  handleContentDialogBeforeClose(() => {
    contentDialogVisible.value = false
  })
}

const handleDialogCancel = () => {
  dialogVisible.value = false
  contentDialogVisible.value = false
  resetForm()
}

const submitForm = () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    try {
      let coverUrl = form.coverUrl
      if (form.pendingCoverFile) {
        coverUrl = await uploadGameNewsCover(form.pendingCoverFile)
        form.coverUrl = coverUrl
        form.pendingCoverFile = null
      }

      const payload = {
        ...form,
        coverUrl: coverUrl || '',
        gameId: form.gameId || null,
      }
      delete payload.pendingCoverFile

      if (isEdit.value && currentId.value) {
        await updateGameNews(currentId.value, payload)
        ElMessage.success('更新成功')
      } else {
        await createGameNews(payload)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      contentDialogVisible.value = false
      resetForm()
      fetchList()
    } catch (error) {
      ElMessage.error(error?.message || '保存失败')
    }
  })
}

const changeStatus = async (row, status) => {
  try {
    await updateGameNewsStatus(row.id, status)
    ElMessage.success('状态已更新')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.message || '状态更新失败')
  }
}

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除新闻《${row.title}》吗？`, '提示', { type: 'warning' })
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
  padding: 16px 12px;
}

.news-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}

.toolbar-input {
  width: 220px;
}

.toolbar-select {
  width: 140px;
}

.toolbar-select-wide {
  width: 220px;
}

.pagination-wrap {
  margin-top: 16px;
  min-height: 36px;
  display: flex;
  justify-content: flex-end;
  align-items: center;
}

.news-form {
  padding-right: 12px;
}

.news-manage :deep(.news-id-column .cell) {
  white-space: nowrap;
  word-break: keep-all;
}
</style>
