<template>
  <div class="music-manage">
    <h3 class="music-title">歌曲管理</h3>

    <div class="toolbar">
      <el-input
          v-model="trackKeyword"
          placeholder="搜索歌曲标题/艺人"
          clearable
          class="toolbar-input"
          @keyup.enter="fetchTracks"
      />
      <el-button type="primary" @click="fetchTracks">查询</el-button>
      <el-button @click="resetTrackFilters">重置</el-button>
      <el-button type="success" @click="openTrackDialog()">新增歌曲</el-button>
    </div>

    <el-table
        :data="trackList"
        border
        stripe
        v-loading="trackLoading"
    >
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column label="标题" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.title || row.name || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="艺人" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ formatArtistNames(row.artistName || row.artistNames || row.artist) || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="专辑" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.albumName || row.albumTitle || row.album || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="标签" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          {{ (row.tagNames || []).join('、') || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="时长" width="110">
        <template #default="{ row }">
          {{ formatDuration(row.durationSeconds || row.duration) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="trackStatusTagType(row.status)">
            {{ trackStatusLabelMap[row.status] || '未知' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="320" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="openTrackDialog(row)">编辑</el-button>
          <el-button type="info" size="small" @click="openUploadDialog(row)">上传音源</el-button>
          <el-button type="warning" size="small" @click="toggleTrackStatus(row)">
            {{ row.status === 1 ? '下架' : '上架' }}
          </el-button>
          <el-button type="danger" size="small" @click="handleTrackDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
          v-model:current-page="trackPage"
          v-model:page-size="trackPageSize"
          layout="prev, pager, next, jumper"
          :total="trackTotal"
          @current-change="fetchTracks"
      />
    </div>

    <el-dialog
        v-model="trackDialogVisible"
        :title="trackDialogMode === 'create' ? '新增歌曲' : '编辑歌曲'"
        width="720px"
        destroy-on-close
        :before-close="handleTrackDialogBeforeClose"
    >
      <el-form :model="trackForm" label-width="100px" class="music-form">
        <div class="form-grid">
          <el-form-item label="标题" class="full">
            <el-input v-model="trackForm.title" />
          </el-form-item>
          <el-form-item label="艺人">
            <el-input
                v-model="trackForm.artistName"
                placeholder="选择专辑后自动获取"
                disabled
            />
          </el-form-item>
          <el-form-item label="专辑">
            <el-select
                v-model="trackForm.albumId"
                filterable
                clearable
                placeholder="选择专辑"
                style="width: 100%"
            >
              <el-option
                  v-for="album in albumOptions"
                  :key="album.id"
                  :label="album.title"
                  :value="album.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="时长">
            <el-input :model-value="durationDisplay" placeholder="上传音源后自动获取" disabled />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="trackForm.status" placeholder="选择状态" style="width: 100%">
              <el-option
                  v-for="option in trackStatusOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="标签" class="full">
            <div class="tag-selector">
              <div class="selected-tags" v-if="trackForm.tagIds.length">
                <el-tag
                    v-for="tagId in trackForm.tagIds"
                    :key="tagId"
                    closable
                    @close="removeTrackTag(tagId)"
                >
                  {{ getTagName(tagId) }}
                </el-tag>
              </div>
              <div class="selected-tags empty" v-else>
                <span class="placeholder">未选择标签</span>
              </div>
              <el-button size="small" @click="openTagSelectorDialog">选择标签</el-button>
            </div>
          </el-form-item>
          <el-form-item label="描述" class="full">
            <el-input v-model="trackForm.description" type="textarea" rows="3" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="requestTrackDialogClose">取消</el-button>
        <el-button type="primary" :loading="trackSaving" @click="saveTrack">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="tagSelectorVisible"
        title="选择标签"
        width="480px"
        :close-on-click-modal="false"
    >
      <div class="tag-dialog-body">
        <el-checkbox-group v-model="tagSelection" :max="3" class="tag-checkbox-group">
          <el-checkbox v-for="tag in tagOptions" :key="tag.id" :label="tag.id">
            {{ tag.name }}
          </el-checkbox>
        </el-checkbox-group>
      </div>
      <template #footer>
        <div class="tag-dialog-footer">
          <span class="hint">最多选择 3 个标签</span>
          <div class="actions">
            <el-button @click="tagSelectorVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmTagSelection">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-dialog
        v-model="uploadDialogVisible"
        title="上传歌曲音源"
        width="520px"
        destroy-on-close
    >
      <div class="upload-hint">
        <div>歌曲：{{ uploadTarget?.title || uploadTarget?.name || '-' }}</div>
        <div class="upload-hint-text">建议先创建歌曲，再上传音源文件生成音源记录。</div>
      </div>
      <el-form label-width="110px" class="music-form">
        <el-form-item label="音质等级">
          <el-select v-model="masterLevel" placeholder="选择音质等级">
            <el-option v-for="option in masterLevelOptions" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="音频文件">
          <el-upload
              ref="uploadRef"
              drag
              :auto-upload="false"
              :file-list="uploadFileList"
              :http-request="performUploadRequest"
              :on-change="handleUploadChange"
              :on-remove="handleUploadRemove"
              accept="audio/*"
          >
            <el-icon><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽或点击上传音源</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploadLoading" @click="submitUpload">开始上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import {
  createAdminTrack,
  deleteAdminTrack,
  fetchAdminAlbums,
  fetchAdminTracks,
  fetchMusicTags,
  updateAdminTrack,
  uploadTrackSource,
} from '@/api/adminMusicApi'

// 歌曲数据
const trackKeyword = ref('')
const trackList = ref([])
const trackTotal = ref(0)
const trackPage = ref(1)
const trackPageSize = ref(10)
const trackLoading = ref(false)
const trackSaving = ref(false)

// 弹窗状态
const trackDialogVisible = ref(false)
const trackDialogMode = ref('create')
const trackForm = reactive({
  id: null,
  title: '',
  artistName: '',
  albumId: null,
  durationSeconds: null,
  description: '',
  status: 1,
  tagIds: [],
})

// 选项数据
const albumOptions = ref([])
const tagOptions = ref([])

// 标签选择
const tagSelectorVisible = ref(false)
const tagSelection = ref([])

// 上传状态
const uploadDialogVisible = ref(false)
const uploadTarget = ref(null)
const masterLevel = ref(null)
const masterLevelOptions = [
  { label: '标准 (128k AAC)', value: 1 },
  { label: '高品质 (256k AAC)', value: 2 },
  { label: '无损 (FLAC)', value: 3 },
  { label: 'Hi-Res', value: 4 },
]
const uploadLoading = ref(false)
const uploadFileList = ref([])
const uploadRef = ref(null)

const trackStatusOptions = [
  { label: '草稿', value: 0 },
  { label: '上架', value: 1 },
  { label: '下架', value: 2 },
]
const trackStatusLabelMap = { 0: '草稿', 1: '上架', 2: '下架' }

function trackStatusTagType(status) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  return 'info'
}

// 初始化
onMounted(() => {
  fetchTracks()
  fetchTagOptions()
  refreshAlbumOptions() // 预加载专辑用于下拉选择
})

// 辅助函数
const normalizeArtistList = (input) => {
  if (Array.isArray(input)) return input.map(item => String(item).trim()).filter(Boolean)
  if (typeof input !== 'string') return []
  return input.split(/[\\/|,，;；、]/).map(item => item.trim()).filter(Boolean)
}
const formatArtistNames = (input) => {
  const list = normalizeArtistList(input)
  return list.length ? list.join(' / ') : ''
}
const formatDuration = (seconds) => {
  const value = Number(seconds || 0)
  if (value <= 0) return '-'
  const mins = Math.floor(value / 60)
  const secs = Math.floor(value % 60)
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
}
const durationDisplay = computed(() => formatDuration(trackForm.durationSeconds))
const selectedAlbum = computed(() => albumOptions.value.find(album => album.id === trackForm.albumId))
const getTagName = (id) => {
  const tag = tagOptions.value.find(t => t.id === id)
  return tag ? tag.name : `Tag#${id}`
}

watch(
  () => trackForm.albumId,
  (albumId) => {
    if (!albumId) {
      if (trackDialogMode.value === 'create') {
        trackForm.artistName = ''
      }
      return
    }
    const album = albumOptions.value.find(item => item.id === albumId)
    trackForm.artistName = album?.artistName || ''
  },
)

// API 调用
async function fetchTracks() {
  trackLoading.value = true
  try {
    const { items, total } = await fetchAdminTracks({
      page: trackPage.value,
      pageSize: trackPageSize.value,
      keyword: trackKeyword.value || undefined,
    })
    trackList.value = items
    trackTotal.value = total
  } catch (error) {
    ElMessage.error(error?.message || '获取歌曲列表失败')
  } finally {
    trackLoading.value = false
  }
}
function resetTrackFilters() {
  trackKeyword.value = ''
  trackPage.value = 1
  fetchTracks()
}
async function fetchTagOptions() {
  try {
    const tags = await fetchMusicTags()
    tagOptions.value = Array.isArray(tags) ? tags : []
  } catch (error) {
    console.error('加载标签失败', error)
  }
}
async function refreshAlbumOptions() {
  try {
    const { items } = await fetchAdminAlbums({ page: 1, pageSize: 200 })
    albumOptions.value = items.map(item => ({
      id: item.id,
      title: item.title || item.name || '',
      coverUrl: item.coverUrl || item.cover || '',
      artistName: item.artistName || '',
    })).filter(item => item.title)
  } catch (error) {
    console.error('加载专辑选项失败', error)
  }
}

// 弹窗逻辑
function openTrackDialog(row) {
  if (row) {
    trackDialogMode.value = 'edit'
    const albumTitle = row.albumName || row.albumTitle || row.album || ''
    const matchedAlbum = row.albumId
        ? albumOptions.value.find(album => album.id === row.albumId)
        : albumOptions.value.find(album => album.title === albumTitle)

    Object.assign(trackForm, {
      id: row.id,
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artistNames || row.artist || ''),
      albumId: matchedAlbum?.id ?? null,
      durationSeconds: row.durationSeconds ?? row.duration ?? 0,
      description: row.description || row.summary || '',
      status: row.status ?? 1,
      tagIds: Array.isArray(row.tagIds) ? row.tagIds.slice() : [],
    })
  } else {
    trackDialogMode.value = 'create'
    Object.assign(trackForm, {
      id: null,
      title: '',
      artistName: '',
      albumId: null,
      durationSeconds: null,
      description: '',
      status: 1,
      tagIds: [],
    })
  }
  trackDialogVisible.value = true
}
function handleTrackDialogBeforeClose(done) {
  done()
}
function requestTrackDialogClose() {
  trackDialogVisible.value = false
}

// 标签操作
function openTagSelectorDialog() {
  tagSelection.value = [...trackForm.tagIds]
  tagSelectorVisible.value = true
}
function confirmTagSelection() {
  trackForm.tagIds = [...tagSelection.value]
  tagSelectorVisible.value = false
}
function removeTrackTag(id) {
  trackForm.tagIds = trackForm.tagIds.filter(tid => tid !== id)
}

// 保存逻辑
async function saveTrack() {
  trackSaving.value = true
  try {
    const album = selectedAlbum.value
    const coverUrl = album?.coverUrl || album?.cover || ''
    const artistName = album?.artistName || trackForm.artistName
    const payload = {
      title: trackForm.title,
      artistName: artistName || undefined, // 由专辑艺人自动填充
      albumId: trackForm.albumId,
      durationSeconds: trackForm.durationSeconds || undefined,
      coverUrl: coverUrl || undefined,
      description: trackForm.description,
      status: trackForm.status,
      tagIds: trackForm.tagIds,
    }
    if (trackDialogMode.value === 'create') {
      await createAdminTrack(payload)
      ElMessage.success('歌曲已创建')
    } else {
      await updateAdminTrack(trackForm.id, payload)
      ElMessage.success('歌曲已更新')
    }
    trackDialogVisible.value = false
    fetchTracks()
  } catch (error) {
    ElMessage.error(error?.message || '保存歌曲失败')
  } finally {
    trackSaving.value = false
  }
}

// 删除/状态/上传
async function handleTrackDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除歌曲「${row.title}」吗？`, '提示', { type: 'warning' })
    await deleteAdminTrack(row.id)
    ElMessage.success('歌曲已删除')
    fetchTracks()
  } catch (e) { /* cancel */ }
}
async function toggleTrackStatus(row) {
  const nextStatus = row.status === 1 ? 2 : 1
  await updateAdminTrack(row.id, { status: nextStatus })
  ElMessage.success('状态已更新')
  fetchTracks()
}
function openUploadDialog(row) {
  uploadTarget.value = row
  masterLevel.value = 1
  uploadFileList.value = []
  uploadDialogVisible.value = true
}
function handleUploadChange(file, fileList) {
  uploadFileList.value = fileList.slice(-1)
}
function handleUploadRemove() {
  uploadFileList.value = []
}
async function performUploadRequest(options) {
  if (!uploadTarget.value?.id) return
  uploadLoading.value = true
  try {
    await uploadTrackSource(uploadTarget.value.id, options.file, masterLevel.value)
    ElMessage.success('音源上传成功')
    uploadDialogVisible.value = false
  } catch (error) {
    ElMessage.error(error?.message || '音源上传失败')
  } finally {
    uploadLoading.value = false
  }
}
function submitUpload() {
  if (!uploadFileList.value.length) return ElMessage.warning('请先选择文件')
  uploadRef.value?.submit()
}
</script>

<style scoped>
.music-manage { padding: 16px 12px; }
.music-title { font-size: 20px; font-weight: 600; margin-bottom: 12px; }
.toolbar { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; align-items: center; }
.toolbar-input { width: 220px; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
.music-form { padding-right: 12px; }
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; }
.form-grid .full { grid-column: 1 / -1; }

.tag-selector { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; min-height: 32px; border: 1px solid #dcdfe6; border-radius: 4px; padding: 4px 11px; width: 100%; }
.selected-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.selected-tags.empty .placeholder { color: #909399; font-size: 13px; }
.tag-dialog-footer { display: flex; justify-content: space-between; align-items: center; }
.tag-dialog-footer .hint { color: #909399; font-size: 12px; }

.upload-hint { margin-bottom: 12px; color: #606266; font-size: 14px; }
.upload-hint-text { margin-top: 4px; color: #909399; font-size: 12px; }
</style>
