<template>
  <div class="game-manage">
    <h3 class="game-title">游戏列表管理</h3>

    <div class="toolbar">
      <el-button type="success" @click="openCreateDialog">新增游戏</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe row-key="id">
      <el-table-column prop="id" label="ID" width="180" class-name="game-id-column" />
      <el-table-column label="封面" width="120" align="center">
        <template #default="{ row }">
          <el-image
            v-if="resolveGameCover(row)"
            :src="resolveGameCover(row)"
            fit="cover"
            style="width: 80px; height: 80px; border-radius: 8px"
            :preview-src-list="[resolveGameCover(row)]"
            :preview-teleported="true"
          />
          <div v-else class="thumb-placeholder">暂无</div>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="游戏名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="releaseDate" label="发售日期" width="140" />
      <el-table-column label="平台" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ Array.isArray(row.platformNames) ? row.platformNames.join(' / ') : '' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)">{{ statusLabelMap[row.status] || '未知' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="viewCount" label="浏览" width="100" />
      <el-table-column prop="uploadTime" label="创建时间" min-width="170" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-space :size="8" wrap>
            <el-button size="small" type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button size="small" @click="openRelationDialog(row)">关联内容</el-button>
            <el-button size="small" type="warning" @click="toggleStatus(row)">
              {{ Number(row.status) === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button size="small" type="danger" @click="deleteRow(row)">删除</el-button>
          </el-space>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:page-size="pagination.pageSize"
        v-model:current-page="pagination.pageNum"
        layout="prev, pager, next, sizes, jumper"
        :total="pagination.total"
        @current-change="fetchList"
        @size-change="fetchList"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑游戏' : '新增游戏'"
      width="720px"
      destroy-on-close
      :before-close="handleDialogBeforeClose"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="game-form">
        <el-form-item label="游戏名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入游戏名称" />
        </el-form-item>

        <el-form-item label="简介">
          <el-input v-model="form.descrBrief" type="textarea" :rows="2" placeholder="游戏简介" />
        </el-form-item>

        <el-form-item label="封面" prop="coverUrl">
          <CoverUploadCropper
            v-model="coverModel"
            :pending-file="form.pendingCoverFile"
            :uploader="uploadGameCover"
            :aspect-ratios="coverAspectRatios"
            defer-upload
            @update:pending-file="val => form.pendingCoverFile = val"
          />
        </el-form-item>

        <el-form-item label="横幅封面">
          <el-input v-model="form.coverBannerUrl" placeholder="可选，横幅图链接" />
        </el-form-item>

        <el-form-item label="开发商">
          <el-input v-model="form.developer" placeholder="开发商名称" />
        </el-form-item>

        <el-form-item label="发行商">
          <el-input v-model="form.publisher" placeholder="发行商名称" />
        </el-form-item>

        <el-form-item label="发售日期">
          <el-date-picker
            v-model="form.releaseDate"
            type="date"
            placeholder="选择发售日期"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>

        <el-form-item label="支持平台">
          <el-select v-model="form.platformCodes" multiple placeholder="选择支持平台" filterable clearable style="width: 100%">
            <el-option v-for="item in platformOptions" :key="item.code" :label="item.name" :value="item.code" />
          </el-select>
        </el-form-item>

        <el-form-item label="标签">
          <el-select v-model="form.tagIds" multiple placeholder="选择标签" filterable clearable style="width: 100%">
            <el-option v-for="item in tagOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="requestDialogClose">取消</el-button>
        <el-button type="primary" @click="submitForm">确认</el-button>
      </template>
    </el-dialog>

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="5"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminRequest } from '@/api/adminRequest'
import { listTags } from '@/api/tag.js'
import CoverUploadCropper from '@/components/music/CoverUploadCropper.vue'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import { toAbsoluteUrl, uploadCover } from '@/api/animeApi.js'

const tableData = ref([])
const loading = ref(false)

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0,
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const currentId = ref(null)
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)
const formRef = ref()
const dialogSnapshot = ref('')

const form = reactive({
  title: '',
  descrBrief: '',
  coverUrl: '',
  pendingCoverFile: null,
  releaseDate: '',
  coverBannerUrl: '',
  developer: '',
  publisher: '',
  platformCodes: [],
  tagIds: [],
  status: 1,
})

const rules = {
  title: [{ required: true, message: '请输入游戏名称', trigger: 'blur' }],
  coverUrl: [{ required: true, message: '请上传封面', trigger: 'change' }],
}

const coverAspectRatios = [
  { label: '16:9', value: '16:9', ratio: 16 / 9, width: 1280, height: 720 },
  { label: '9:16', value: '9:16', ratio: 9 / 16, width: 1080, height: 1920 },
  { label: '3:4', value: '3:4', ratio: 3 / 4, width: 1200, height: 1600 },
  { label: 'A5', value: 'A5', ratio: 148 / 210, width: 1480, height: 2100 },
  { label: '1:1', value: '1:1', ratio: 1, width: 1080, height: 1080 },
  { label: '4:3', value: '4:3', ratio: 4 / 3, width: 1200, height: 900 },
]

const tagOptions = ref([])
const platformOptions = ref([])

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

const statusLabelMap = {
  0: '草稿',
  1: '上架',
  2: '下架',
}

const statusTagType = (status) => {
  const n = Number(status)
  if (n === 1) return 'success'
  if (n === 2) return 'info'
  return 'warning'
}

const resolveGameCover = (row) => {
  const url = row?.coverUrl || row?.cover || ''
  return url ? toAbsoluteUrl(url) : ''
}

function unwrapData(resp) {
  if (resp && typeof resp === 'object' && 'data' in resp && resp.data && !Array.isArray(resp.data)) {
    return resp.data
  }
  return resp
}

async function uploadGameCover(file) {
  const res = await uploadCover({ file, type: 'game', title: form.title || 'game-cover' })
  return res?.data || ''
}

const fetchList = async () => {
  loading.value = true
  try {
    const resp = await adminRequest.get('/game/list', {
      params: {
        pageNo: pagination.pageNum,
        pageSize: pagination.pageSize,
      },
    })
    const body = unwrapData(resp)
    tableData.value = (body?.records || body?.list || []).map((item) => ({
      ...item,
      coverUrl: item?.coverUrl || item?.cover || '',
    }))
    pagination.total = Number(body?.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '获取游戏列表失败')
  } finally {
    loading.value = false
  }
}

const fetchPlatforms = async () => {
  try {
    const res = await adminRequest.get('/game/platform/list')
    const body = unwrapData(res)
    platformOptions.value = Array.isArray(body) ? body : []
  } catch (error) {
    console.error('加载游戏平台失败', error)
    platformOptions.value = []
  }
}

const fetchTags = async () => {
  try {
    const res = await listTags()
    const list = Array.isArray(res) ? res : []
    tagOptions.value = list
      .map((it) => {
        if (it && typeof it === 'object') {
          return { id: it.id, name: it.name || it.label || String(it.id) }
        }
        return null
      })
      .filter(Boolean)
  } catch (error) {
    console.error('加载标签失败', error)
  }
}

const resetForm = () => {
  formRef.value?.clearValidate()
  Object.assign(form, {
    title: '',
    descrBrief: '',
    coverUrl: '',
    pendingCoverFile: null,
    releaseDate: '',
    coverBannerUrl: '',
    developer: '',
    publisher: '',
    platformCodes: [],
    tagIds: [],
    status: 1,
  })
}

const buildDialogSnapshot = () => JSON.stringify({ form: { ...form } })
const markDialogSnapshot = () => {
  dialogSnapshot.value = buildDialogSnapshot()
}
const isDialogDirty = () => dialogVisible.value && dialogSnapshot.value && buildDialogSnapshot() !== dialogSnapshot.value

const openCreateDialog = () => {
  isEdit.value = false
  currentId.value = null
  resetForm()
  dialogVisible.value = true
  markDialogSnapshot()
}

const openRelationDialog = (row) => {
  relationTargetId.value = row.id
  relationDialogVisible.value = true
}

const openEditDialog = async (row) => {
  isEdit.value = true
  currentId.value = row.id
  try {
    const detailResp = await adminRequest.get(`/game/${row.id}`)
    const detail = unwrapData(detailResp)
    Object.assign(form, {
      title: detail?.title || row.title || '',
      descrBrief: detail?.descrBrief || row.descrBrief || '',
      coverUrl: detail?.coverUrl || row.coverUrl || '',
      pendingCoverFile: null,
      coverBannerUrl: detail?.coverBannerUrl || '',
      developer: detail?.developer || '',
      publisher: detail?.publisher || '',
      platformCodes: Array.isArray(detail?.platformCodes) ? detail.platformCodes : [],
      releaseDate: detail?.releaseDate || row.releaseDate || '',
      tagIds: Array.isArray(detail?.tagIds) ? detail.tagIds : [],
      status: detail?.status ?? row.status ?? 1,
    })
  } catch (error) {
    ElMessage.error(error?.message || '获取游戏详情失败')
    return
  }
  dialogVisible.value = true
  markDialogSnapshot()
}

const handleDialogBeforeClose = (done) => {
  if (!isDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
    .then(() => done())
    .catch(() => {})
}

const requestDialogClose = () => {
  if (!isDialogDirty()) {
    dialogVisible.value = false
    resetForm()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
    .then(() => {
      dialogVisible.value = false
      resetForm()
    })
    .catch(() => {})
}

const submitForm = () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    try {
      let coverUrl = form.coverUrl
      if (form.pendingCoverFile) {
        coverUrl = await uploadGameCover(form.pendingCoverFile)
        form.coverUrl = coverUrl
        form.pendingCoverFile = null
      }

      const payload = {
        ...form,
        coverUrl: coverUrl || '',
      }
      delete payload.pendingCoverFile

      if (isEdit.value && currentId.value) {
        await adminRequest.put(`/game/${currentId.value}`, payload)
        ElMessage.success('更新成功')
      } else {
        await adminRequest.post('/game', payload)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      resetForm()
      dialogSnapshot.value = ''
      fetchList()
    } catch (error) {
      ElMessage.error(error?.message || '提交失败')
    }
  })
}

const toggleStatus = async (row) => {
  const targetStatus = Number(row.status) === 1 ? 2 : 1
  try {
    await adminRequest.patch(`/game/${row.id}/status`, { status: targetStatus })
    ElMessage.success('状态已更新')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.message || '更新状态失败')
  }
}

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除《${row.title}》吗？`, '提示', { type: 'warning' })
    await adminRequest.delete(`/game/${row.id}`)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

onMounted(() => {
  fetchList()
  fetchPlatforms()
  fetchTags()
})

watch(() => dialogVisible.value, (visible) => {
  if (!visible) {
    dialogSnapshot.value = ''
  }
})
</script>

<style scoped>
.game-manage {
  padding: 16px 12px;
}

.game-title {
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

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.game-form {
  padding-right: 12px;
}

.thumb-placeholder {
  width: 80px;
  height: 80px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
}

.game-manage :deep(.game-id-column .cell) {
  white-space: nowrap;
  word-break: keep-all;
}
</style>
