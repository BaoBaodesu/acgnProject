<template>
  <div class="music-manage space-y-4">
    <h3 class="list-title">音乐管理</h3>

    <div class="toolbar flex items-center gap-3 flex-wrap">
      <el-input
          v-model="keyword"
          placeholder="搜索歌曲或歌手"
          clearable
          style="width: 220px;"
          @keyup.enter="handleSearch"
      />
      <el-select
          v-model="statusFilter"
          clearable
          placeholder="状态"
          style="width: 140px;"
          @change="handleSearch"
      >
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <el-button type="success" @click="openCreateDialog">新增音乐</el-button>
    </div>

    <el-table
        :data="tableData"
        border
        stripe
        v-loading="loading"
        style="width: 100%;"
    >
      <el-table-column label="封面" width="120">
        <template #default="{ row }">
          <el-image :src="row.coverUrl" fit="cover" style="width: 72px; height: 72px" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="歌曲名" min-width="160" />
      <el-table-column label="艺人" min-width="160">
        <template #default="{ row }">
          {{ row.artist || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="album" label="专辑" min-width="140" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="viewCount" label="播放量" width="120" />
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
          <el-button type="warning" size="small" @click="openUploadDialog(row)">上传音源</el-button>
          <el-button type="danger" size="small" @click="confirmDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="flex justify-end">
      <el-pagination
          v-model:current-page="pageNo"
          v-model:page-size="pageSize"
          layout="prev, pager, next, sizes, total"
          :total="total"
          :page-sizes="[10, 20, 50]"
          @current-change="loadData"
          @size-change="handlePageSizeChange"
      />
    </div>

    <el-dialog v-model="editDialogVisible" :title="dialogTitle" width="520px" destroy-on-close>
      <el-form label-width="100px" class="space-y-3">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="请输入歌曲名" />
        </el-form-item>
        <el-form-item label="艺人">
          <el-input v-model="form.artistText" placeholder="艺人ID或名称，逗号分隔" />
        </el-form-item>
        <el-form-item label="所属专辑">
          <el-input v-model="form.albumId" placeholder="专辑ID" />
        </el-form-item>
        <el-form-item label="封面URL">
          <el-input v-model="form.coverUrl" placeholder="封面地址" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tagText" placeholder="标签ID，逗号分隔" />
        </el-form-item>
        <el-form-item label="时长(秒)">
          <el-input v-model.number="form.durationSeconds" type="number" placeholder="时长（秒）" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">上架</el-radio>
            <el-radio :label="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm">保存</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog v-model="uploadDialogVisible" title="上传音源" width="480px" destroy-on-close>
      <div class="space-y-4">
        <input type="file" accept="audio/*" @change="onFileChange" />
        <div v-if="uploadSources.length" class="space-y-2">
          <div class="text-gray-500 text-sm">已生成的音源：</div>
          <el-table :data="uploadSources" border size="small">
            <el-table-column prop="format" label="格式" width="120" />
            <el-table-column prop="bitrateKbps" label="码率" width="120" />
            <el-table-column prop="sizeBytes" label="大小" />
          </el-table>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="uploadDialogVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!uploadFile" @click="submitUpload">开始上传</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createTrack,
  deleteTrack,
  fetchAlbumPage,
  fetchMusicPage,
  fetchPlaylistPage,
  updateTrack,
  uploadTrackSource
} from '@/api/admin/musicAdmin'

const keyword = ref('')
const statusFilter = ref<number | undefined>()
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref<any[]>([])
const loading = ref(false)

const statusOptions = [
  { label: '全部', value: undefined },
  { label: '上架', value: 1 },
  { label: '下架', value: 0 }
]

const statusLabel = (status?: number) => {
  if (status === 1) return '上架'
  if (status === 0) return '下架'
  return '未知'
}

const editDialogVisible = ref(false)
const uploadDialogVisible = ref(false)
const uploadFile = ref<File | null>(null)
const uploadSources = ref<any[]>([])
const currentTrackId = ref<number | null>(null)
const dialogMode = ref<'create' | 'edit'>('create')

const form = reactive({
  id: null as number | null,
  title: '',
  artistText: '',
  albumId: '',
  coverUrl: '',
  tagText: '',
  durationSeconds: undefined as number | undefined,
  status: 1
})

const dialogTitle = computed(() => (dialogMode.value === 'create' ? '新增音乐' : '编辑音乐'))

async function loadData() {
  loading.value = true
  try {
    const res = await fetchMusicPage({
      keyword: keyword.value || undefined,
      status: statusFilter.value,
      pageNo: pageNo.value,
      pageSize: pageSize.value
    })
    if (res?.code && res.code !== 200) {
      throw new Error(res.message || '获取失败')
    }
    const page = res?.data || res
    tableData.value = page?.records || []
    total.value = page?.total || 0
  } catch (error: any) {
    ElMessage.error(error?.message || '获取音乐列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNo.value = 1
  loadData()
}

function handleReset() {
  keyword.value = ''
  statusFilter.value = undefined
  handleSearch()
}

function handlePageSizeChange(size: number) {
  pageSize.value = size
  pageNo.value = 1
  loadData()
}

function openCreateDialog() {
  dialogMode.value = 'create'
  Object.assign(form, {
    id: null,
    title: '',
    artistText: '',
    albumId: '',
    coverUrl: '',
    tagText: '',
    durationSeconds: undefined,
    status: 1
  })
  editDialogVisible.value = true
}

function openEditDialog(row: any) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: row.id,
    title: row.title,
    artistText: row.artist || '',
    albumId: row.album || '',
    coverUrl: row.coverUrl,
    tagText: '',
    durationSeconds: row.durationSeconds,
    status: row.status ?? 1
  })
  editDialogVisible.value = true
}

async function submitForm() {
  const payload: any = {
    title: form.title,
    artistIds: parseNumberList(form.artistText),
    albumId: form.albumId ? Number(form.albumId) : undefined,
    coverUrl: form.coverUrl,
    durationSeconds: form.durationSeconds,
    tagIds: parseNumberList(form.tagText),
    status: form.status
  }
  try {
    if (dialogMode.value === 'create') {
      await createTrack(payload)
      ElMessage.success('创建成功')
    } else if (form.id) {
      await updateTrack(form.id, payload)
      ElMessage.success('更新成功')
    }
    editDialogVisible.value = false
    loadData()
  } catch (error: any) {
    ElMessage.error(error?.message || '保存失败')
  }
}

function openUploadDialog(row: any) {
  currentTrackId.value = row.id
  uploadSources.value = []
  uploadFile.value = null
  uploadDialogVisible.value = true
}

function onFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const files = target.files
  uploadFile.value = files && files.length ? files[0] : null
}

async function submitUpload() {
  if (!currentTrackId.value || !uploadFile.value) return
  try {
    const res = await uploadTrackSource(currentTrackId.value, uploadFile.value)
    if (res?.code && res.code !== 200) {
      throw new Error(res.message || '上传失败')
    }
    uploadSources.value = res?.data || res || []
    ElMessage.success('上传成功')
    loadData()
  } catch (error: any) {
    ElMessage.error(error?.message || '上传失败')
  }
}

async function confirmDelete(id: number) {
  try {
    await ElMessageBox.confirm('确认删除该歌曲吗？', '提示', { type: 'warning' })
    await deleteTrack(id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    if ((error as any)?.message) {
      ElMessage.error((error as any).message)
    }
  }
}

function parseNumberList(text: string) {
  if (!text) return []
  return text
      .split(',')
      .map(item => Number(item.trim()))
      .filter(num => Number.isFinite(num))
}

onMounted(() => {
  loadData()
  fetchPlaylistPage({ pageNo: 1, pageSize: 1 })
  fetchAlbumPage({ pageNo: 1, pageSize: 1 })
})
</script>

<style scoped>
.music-manage {
  padding: 16px;
}

.toolbar {
  background: #fff;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}
</style>
