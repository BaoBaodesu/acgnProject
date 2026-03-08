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
        row-key="id"
        v-loading="trackLoading"
    >
      <el-table-column prop="id" label="ID" width="180" class-name="track-id-column" />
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
      <el-table-column label="歌词文件" min-width="220" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.lyricFileName || '-' }}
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
      <el-table-column label="操作" width="440" fixed="right">
        <template #default="{ row }">
          <el-space :size="8" wrap>
            <el-button type="primary" size="small" @click="openTrackDialog(row)">编辑</el-button>
            <el-button type="info" size="small" @click="openSourceDialog(row)">音源管理</el-button>
            <el-button type="info" size="small" @click="openLyricsDialog(row)">歌词上传</el-button>
            <el-button type="warning" size="small" @click="toggleTrackStatus(row)">
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button type="danger" size="small" @click="handleTrackDelete(row)">删除</el-button>
          </el-space>
        </template>
      </el-table-column>


    </el-table>

    <div class="pagination">
      <el-pagination
          v-model:current-page="trackPage"
          v-model:page-size="trackPageSize"
          layout="total, prev, pager, next, jumper"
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
            <ArtistMultiSelect
                v-model="trackForm.artistIds"
                :initial-artists="selectedArtists"
                @change="onArtistsChange"
            />
          </el-form-item>
          <el-form-item label="专辑">
            <AlbumSelectDialog
                v-model="trackForm.albumId"
                :selected-label="selectedAlbumLabel"
                @selected="onAlbumSelected"
            />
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
              <div class="selected-tags" v-if="albumTagNames.length">
                <el-tag v-for="tagName in albumTagNames" :key="tagName">
                  {{ tagName }}
                </el-tag>
              </div>
              <div class="selected-tags empty" v-else>
                <span class="placeholder">未关联专辑或专辑暂无标签</span>
              </div>
            </div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="requestTrackDialogClose">取消</el-button>
        <el-button type="primary" :loading="trackSaving" @click="saveTrack">保存</el-button>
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
          <el-input :model-value="uploadQualityLabel" disabled />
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
              :disabled="uploadLoading"
              accept="audio/*"
          >
            <el-icon><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽或点击上传音源</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="Progress" v-if="uploadProgress > 0 || uploadPolling">
          <el-progress
              :percentage="uploadProgress"
              :status="uploadProgressStatusType"
              :stroke-width="14"
              class="pg"
          />
          <div class="upload-status-text">{{ uploadStatusText || 'Uploading...' }}</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadDialogVisible = false" :disabled="uploadLoading">Cancel</el-button>
        <el-button type="primary" :loading="uploadLoading" :disabled="uploadLoading" @click="submitUpload">{{ uploadPolling ? 'Processing' : 'Start Upload' }}</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="lyricsDialogVisible"
        title="上传歌曲歌词"
        width="520px"
        destroy-on-close
    >
      <div class="upload-hint">
        <div>歌曲：{{ lyricsUploadTarget?.title || lyricsUploadTarget?.name || '-' }}</div>
        <div>艺人：{{ formatArtistNames(lyricsUploadTarget?.artistName || lyricsUploadTarget?.artistNames || lyricsUploadTarget?.artist) || '-' }}</div>
        <div>当前歌词文件：{{ lyricsUploadTarget?.lyricFileName || '暂无歌词文件' }}</div>
        <div class="upload-hint-text">仅支持标准 LRC 歌词文件，建议使用 UTF-8 编码。</div>
      </div>
      <el-form label-width="110px" class="music-form">
        <el-form-item label="歌词文件">
          <el-upload
              ref="lyricsUploadRef"
              drag
              :auto-upload="false"
              :file-list="lyricsUploadFileList"
              :http-request="performLyricsUploadRequest"
              :on-change="handleLyricsUploadChange"
              :on-remove="handleLyricsUploadRemove"
              :disabled="lyricsUploadLoading"
              accept=".lrc"
          >
            <el-icon><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽或点击上传歌词 (.lrc)</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lyricsDialogVisible = false" :disabled="lyricsUploadLoading">取消</el-button>
        <el-button type="primary" :loading="lyricsUploadLoading" :disabled="lyricsUploadLoading" @click="submitLyricsUpload">开始上传</el-button>
      </template>
    </el-dialog>

    <TrackSourceManageDialog
        v-model="sourceDialogVisible"
        :track-id="sourceDialogTrackId"
        :track-title="sourceDialogTrackTitle"
        @changed="fetchTracks"
    />

  </div>
</template>

<script setup>
import { onMounted, reactive, ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import AlbumSelectDialog from '@/components/music/AlbumSelect.vue'
import {
  createAdminTrack,
  deleteAdminTrack,
  fetchAdminAlbums,
  fetchAdminTracks,
  fetchTrackArtists,
  getTrackSourceUploadTaskStatus,
  startTrackSourceUploadTask,
  updateAdminTrack,
  uploadTrackLyrics,
  uploadTrackSource,
} from '@/api/adminMusicApi'
import TrackSourceManageDialog from '@/components/music/TrackSourceManageDialog.vue'
import ArtistMultiSelect from '@/components/music/ArtistMultiSelect.vue'

const sourceDialogVisible = ref(false)
const sourceDialogTrackId = ref(null)
const sourceDialogTrackTitle = ref('')

function openSourceDialog(row) {
  sourceDialogTrackId.value = row?.id != null ? String(row.id) : null
  sourceDialogTrackTitle.value = row.title || row.name || ''
  sourceDialogVisible.value = true
}

// 歌曲数据
const trackKeyword = ref('')
const trackList = ref([])
const trackTotal = ref(0)
const trackPage = ref(1)
const trackPageSize = ref(20)
const trackLoading = ref(false)
const trackSaving = ref(false)

// 弹窗状态
const trackDialogVisible = ref(false)
const trackDialogMode = ref('create')
const selectedArtists = ref([])
const trackForm = reactive({
  id: null,
  title: '',
  artistName: '',
  artistIds: [],
  albumId: null,
  albumTitle: '',
  durationSeconds: null,
  description: '',
  status: 1,
  tagNames: [],
})

// 选项数据
const albumOptions = ref([])

// 上传状态
const uploadDialogVisible = ref(false)
const uploadTarget = ref(null)
const uploadQualityLabel = ref('自动识别')
const qualityLabelMap = {
  1: '标准 (128k AAC)',
  2: '高品质(256k AAC)',
  3: '无损 (FLAC)',
  4: 'Hi-Res',
}
const uploadLoading = ref(false)
const uploadFileList = ref([])
const uploadRef = ref(null)
const uploadProgress = ref(0)
const uploadStatusText = ref('')
const uploadPolling = ref(false)
let uploadCancelled = false
const lyricsDialogVisible = ref(false)
const lyricsUploadTarget = ref(null)
const lyricsUploadLoading = ref(false)
const lyricsUploadFileList = ref([])
const lyricsUploadRef = ref(null)

const uploadProgressStatusType = computed(() => {
  if (uploadStatusText.value && /failed|error|失败|错误/i.test(uploadStatusText.value)) return 'exception'
  if (uploadProgress.value >= 100 && !uploadPolling.value) return 'success'
  return undefined
})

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

// 初始加载
onMounted(() => {
  fetchTracks()
  refreshAlbumOptions() // 预加载专辑用于下拉选择
})

// 辅助函数
const normalizeArtistList = (input) => {
  if (Array.isArray(input)) return input.map(item => String(item).trim()).filter(Boolean)
  if (typeof input !== 'string') return []
  return input.split(/[\\/|,，；、]/).map(item => item.trim()).filter(Boolean)
}
const normalizeTagList = (input) => {
  if (Array.isArray(input)) return input.map(item => String(item).trim()).filter(Boolean)
  if (typeof input !== 'string') return []
  return input.split(/[\\/|,，；、]/).map(item => item.trim()).filter(Boolean)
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
const selectedAlbumTitle = computed(() => selectedAlbum.value?.title || '')
const albumTagNames = computed(() => {
  if (selectedAlbum.value?.tags?.length) {
    return selectedAlbum.value.tags
  }
  return trackForm.tagNames || []
})

const selectedAlbumLabel = computed(() => {
  return selectedAlbum.value?.title || trackForm.albumTitle || ''
})

function onArtistsChange(artists) {
  selectedArtists.value = Array.isArray(artists) ? artists : []
  trackForm.artistName = selectedArtists.value.map(item => item.name).filter(Boolean).join(' / ')
}

function onAlbumSelected(album) {
  if (!album?.id) return

  // 1) 缓存 albumOptions，保持 selectedAlbum/albumTagNames/saveTrack 继续可用
  const albumId = String(album.id)
  const exists = albumOptions.value.some(a => a.id === albumId)
  if (!exists) {
    albumOptions.value.unshift({
      id: albumId,
      title: album.title || '',
      coverUrl: album.coverUrl || '',
      artistName: album.artistName || '',
      tags: normalizeTagList(album.tags || []),
    })
  }

  // 2) 同步显示标题、艺人、标签（你界面里标签是“展示用”，这里同步更直观）
  trackForm.albumId = albumId
  trackForm.albumTitle = album.title || ''
  if (!trackForm.artistIds?.length) {
    trackForm.artistName = album.artistName || ''
  }
  trackForm.tagNames = Array.isArray(album.tags) ? album.tags.slice() : []
}


watch(
  () => trackForm.albumId,
  (albumId) => {
    if (!albumId) {
      trackForm.albumTitle = ''
      if (trackDialogMode.value === 'create') {
        trackForm.artistName = ''
      }
      return
    }
    const album = albumOptions.value.find(item => item.id === albumId)
    if (!trackForm.artistIds?.length) {
      trackForm.artistName = album?.artistName || ''
    }
    trackForm.albumTitle = album?.title || trackForm.albumTitle
  },
)

// API 璋冪敤
async function fetchTracks() {
  trackLoading.value = true
  try {
    const { items, total } = await fetchAdminTracks({
      pageNo: trackPage.value,
      page: trackPage.value,
      pageSize: trackPageSize.value,
      keyword: trackKeyword.value || undefined,
    })
    const safeItems = Array.isArray(items) ? items : []
    const safeTotal = Number(total ?? safeItems.length)
    trackList.value = safeItems
    trackTotal.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : safeItems.length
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
async function refreshAlbumOptions() {
  try {
    const { items } = await fetchAdminAlbums({ page: 1, pageSize: 200 })
    albumOptions.value = items.map(item => ({
      id: String(item.id),
      title: item.title || item.name || '',
      coverUrl: item.coverUrl || item.cover || '',
      artistName: item.artistName || '',
      tags: normalizeTagList(item.tags || item.label),
    })).filter(item => item.title)
  } catch (error) {
    console.error('加载专辑选项失败', error)
  }
}

// 弹窗逻辑
async function openTrackDialog(row) {
  selectedArtists.value = []
  if (row) {
    trackDialogMode.value = 'edit'
    const albumTitle = row.albumName || row.albumTitle || row.album || ''
    const matchedAlbum = row.albumId
      ? albumOptions.value.find(album => album.id === String(row.albumId))
      : albumOptions.value.find(album => album.title === albumTitle)

    Object.assign(trackForm, {
      id: String(row.id),
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artistNames || row.artist || ''),
      artistIds: [],
      albumId: matchedAlbum?.id ?? (row.albumId != null ? String(row.albumId) : null),
      albumTitle: albumTitle,
      durationSeconds: row.durationSeconds ?? row.duration ?? 0,
      description: row.description || row.summary || '',
      status: row.status ?? 1,
      tagNames: Array.isArray(row.tagNames) ? row.tagNames.slice() : [],
    })
  } else {
    trackDialogMode.value = 'create'
    Object.assign(trackForm, {
      id: null,
      title: '',
      artistName: '',
      artistIds: [],
      albumId: null,
      albumTitle: '',
      durationSeconds: null,
      description: '',
      status: 1,
      tagNames: [],
    })
  }
  trackDialogVisible.value = true
  if (row?.id) {
    try {
      const { items } = await fetchTrackArtists(row.id)
      const artists = (items || []).map(item => ({
        id: item.id,
        name: item.name,
        avatarUrl: item.avatarUrl,
        description: item.description,
      }))
      selectedArtists.value = artists
      trackForm.artistIds = artists.map(item => item.id)
      if (artists.length) {
        trackForm.artistName = artists.map(item => item.name).filter(Boolean).join(' / ')
      }
    } catch (error) {
      selectedArtists.value = []
    }
  }
}
function handleTrackDialogBeforeClose(done) {
  done()
}
function requestTrackDialogClose() {
  trackDialogVisible.value = false
}

// 保存逻辑
async function saveTrack() {
  trackSaving.value = true
  try {
    const album = selectedAlbum.value
    const coverUrl = album?.coverUrl || album?.cover || ''
    const artistName = trackForm.artistName || album?.artistName
    const payload = {
      title: trackForm.title,
      artistName: artistName || undefined,
      artistIds: trackForm.artistIds,
      albumId: trackForm.albumId,
      durationSeconds: trackForm.durationSeconds || undefined,
      coverUrl: coverUrl || undefined,
      description: trackForm.description,
      status: trackForm.status,
    }
    if (trackDialogMode.value === 'create') {
      await createAdminTrack(payload)
      trackPage.value = 1
      ElMessage.success('歌曲已创建')
    } else {
      await updateAdminTrack(trackForm.id, payload)
      ElMessage.success('歌曲已更新')
    }
    trackDialogVisible.value = false
    await fetchTracks()
  } catch (error) {
    ElMessage.error(error?.message || '保存歌曲失败')
  } finally {
    trackSaving.value = false
  }
}

// 删除/状态上传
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
  uploadCancelled = false
  uploadTarget.value = row
  uploadQualityLabel.value = '自动识别'
  uploadFileList.value = []
  uploadProgress.value = 0
  uploadStatusText.value = ''
  uploadPolling.value = false
  uploadDialogVisible.value = true
}
function openLyricsDialog(row) {
  lyricsUploadTarget.value = row || null
  lyricsUploadFileList.value = []
  lyricsDialogVisible.value = true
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
  uploadProgress.value = 0
  uploadStatusText.value = ''
  uploadPolling.value = false
  uploadCancelled = false
  try {
    const taskResp = await startTrackSourceUploadTask(uploadTarget.value.id, options.file, undefined, (progress) => {
      uploadProgress.value = progress
    })
    let sources = Array.isArray(taskResp) ? taskResp : []
    const taskId = taskResp?.taskId || taskResp?.id
    uploadStatusText.value = 'Upload completed. Backend processing...'
    if (taskId) {
      uploadPolling.value = true
      let completed = false
      for (let i = 0; i < 900; i += 1) {
        if (uploadCancelled) return
        const status = await getTrackSourceUploadTaskStatus(taskId)
        if (status?.progress != null) {
          uploadProgress.value = Math.max(uploadProgress.value, status.progress)
        }
        if (status?.status === 'COMPLETED') {
          sources = Array.isArray(status?.sources) ? status.sources : []
          uploadProgress.value = 100
          uploadStatusText.value = 'Processing completed'
          completed = true
          break
        }
        if (status?.status === 'FAILED') {
          throw new Error(status?.error || 'Audio upload failed')
        }
        uploadStatusText.value = 'Backend processing...'
        await new Promise(resolve => setTimeout(resolve, 2000))
      }
      if (!completed) {
        throw new Error('Backend processing timeout, please refresh and retry')
      }
      uploadPolling.value = false
    } else {
      if (!sources.length) {
        sources = await uploadTrackSource(uploadTarget.value.id, options.file)
      }
      uploadProgress.value = 100
      uploadStatusText.value = 'Processing completed'
    }
    const masterLevelCode = Array.isArray(sources) && sources.length
      ? sources[0]?.qualityLevel
      : null
    const levelLabel = masterLevelCode ? (qualityLabelMap[masterLevelCode] || '自动识别') : '自动识别'
    uploadQualityLabel.value = levelLabel
    ElMessage.success(`音源上传成功${levelLabel ? `（${levelLabel}）` : ''}`)
    uploadDialogVisible.value = false
  } catch (error) {
    uploadStatusText.value = error?.message || 'Upload failed'
    ElMessage.error(error?.message || '音源上传失败')
  } finally {
    uploadLoading.value = false
    uploadPolling.value = false
  }
}
function submitUpload() {
  if (!uploadFileList.value.length) return ElMessage.warning('请先选择文件')
  uploadRef.value?.submit()
}

function handleLyricsUploadChange(file, fileList) {
  lyricsUploadFileList.value = fileList.slice(-1)
}

function handleLyricsUploadRemove() {
  lyricsUploadFileList.value = []
}

async function performLyricsUploadRequest(options) {
  if (!lyricsUploadTarget.value?.id) {
    ElMessage.error('缺少歌曲 ID')
    return
  }
  lyricsUploadLoading.value = true
  try {
    const savedFileName = await uploadTrackLyrics(lyricsUploadTarget.value.id, options.file)
    await fetchTracks()
    // 保留弹窗不关闭，便于继续查看/更新歌词；仅刷新当前列表与文件名展示
    lyricsUploadFileList.value = []
    ElMessage.success(savedFileName ? `歌词上传成功：${savedFileName}` : '歌词上传成功')
  } catch (error) {
    ElMessage.error(error?.message || '歌词上传失败')
  } finally {
    lyricsUploadLoading.value = false
  }
}

function submitLyricsUpload() {
  if (!lyricsUploadFileList.value.length) {
    ElMessage.warning('请先选择歌词文件')
    return
  }
  lyricsUploadRef.value?.submit()
}

watch(() => uploadDialogVisible.value, (visible) => {
  if (!visible) {
    uploadCancelled = true
    uploadPolling.value = false
    uploadLoading.value = false
  }
})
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
.pg { margin-top: 8px; }
.upload-status-text { margin-top: 6px; font-size: 12px; color: #909399; }

.music-manage :deep(.track-id-column .cell) {
  white-space: nowrap;
  word-break: keep-all;
}
</style>
<!-- END_MARK -->
