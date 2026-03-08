<template>
  <el-dialog v-model="visible" width="920px" destroy-on-close @opened="loadSources">
    <template #header>
      <div class="dialog-header">
        <h3>音源管理</h3>
      </div>
    </template>

    <div class="info">
      <div>歌曲：{{ trackTitle || '-' }}</div>
    </div>

    <el-table :data="sourceList" border stripe v-loading="loading" row-key="id">
      <el-table-column prop="qualityLabel" label="音质" width="140" />
      <el-table-column prop="format" label="格式" width="100" />
      <el-table-column prop="bitrateKbps" label="码率(kbps)" width="120" />
      <el-table-column prop="sizeText" label="大小" width="120" />
      <el-table-column prop="durationText" label="时长" width="120" />
      <el-table-column prop="statusLabel" label="状态" width="110" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="setPrimary(row)">设为主音源</el-button>
          <el-button size="small" type="danger" @click="removeSource(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="upload-block">
      <el-upload
          ref="uploadRef"
          drag
          :auto-upload="false"
          :file-list="fileList"
          :http-request="doUpload"
          :on-change="onFileChange"
          :on-remove="onFileRemove"
          :disabled="uploading"
          accept="audio/*"
      >
        <div class="el-upload__text">拖拽或点击上传音源</div>
      </el-upload>

      <div v-if="uploadProgress > 0 || uploading || uploadDone" class="progress-section">
        <div class="progress-row">
          <span class="progress-label">上传进度</span>
          <el-progress
            :percentage="uploadProgress"
            :status="uploadProgress >= 100 ? 'success' : undefined"
            :stroke-width="12"
          />
        </div>
        <div class="progress-status">{{ uploadStatusText || '上传中...' }}</div>
        <div v-if="(uploadProgress >= 100 && uploading) || transcodeProgress > 0" class="progress-row transcode-row">
          <span class="progress-label">后台处理</span>
          <el-progress
            :percentage="transcodeProgress"
            :status="transcodeProgress >= 100 ? 'success' : undefined"
            :stroke-width="12"
          />
        </div>
        <div v-if="(uploadProgress >= 100 && uploading) || transcodeProgress > 0" class="progress-status">
          {{ transcodeProgress >= 100 ? '处理完成' : '转码处理中...' }}
        </div>
      </div>

      <div class="upload-actions">
        <el-button @click="clearFile" :disabled="uploading">清空</el-button>
        <el-button type="primary" :loading="uploading" :disabled="uploading" @click="submitUpload">开始上传</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchAdminTrackSources,
  startTrackSourceUploadTask,
  getTrackSourceUploadTaskStatus,
  deleteAdminTrackSource,
  setAdminTrackPrimarySource,
} from '@/api/adminMusicApi'

const QUALITY_LABELS = {
  1: '标准',
  2: '高品质',
  3: '无损',
  4: 'Hi-Res'
}

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  trackId: { type: [Number, String], default: null },
  trackTitle: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue', 'changed'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const loading = ref(false)
const sourceList = ref([])

const uploadRef = ref(null)
const fileList = ref([])
const uploading = ref(false)
const uploadProgress = ref(0)
const uploadStatusText = ref('')
const uploadDone = ref(false)
const transcodeProgress = ref(0)
let transcodeProgressTimer = null

function stopTranscodeProgressTimer() {
  if (transcodeProgressTimer) {
    clearInterval(transcodeProgressTimer)
    transcodeProgressTimer = null
  }
}

function resetUploadState() {
  fileList.value = []
  uploadProgress.value = 0
  uploadStatusText.value = ''
  uploadDone.value = false
  transcodeProgress.value = 0
  stopTranscodeProgressTimer()
}

watch(
  () => props.modelValue,
  (visibleNow) => {
    if (visibleNow) {
      // 每次打开对话框时重置上传区域，避免沿用上一首歌曲的状态
      resetUploadState()
    } else {
      stopTranscodeProgressTimer()
    }
  }
)

watch(
  () => props.trackId,
  () => {
    // 同一个对话框在不同歌曲之间切换时，清空上一次的上传状态
    if (visible.value) {
      resetUploadState()
    }
  }
)

onBeforeUnmount(() => {
  stopTranscodeProgressTimer()
})

async function loadSources() {
  if (!props.trackId) return
  loading.value = true
  try {
    const { items } = await fetchAdminTrackSources(props.trackId)
    sourceList.value = (items || []).map(s => ({
      id: s.id,
      qualityLabel: QUALITY_LABELS[s.qualityLevel] || s.qualityLevel || '-',
      format: s.format || '-',
      bitrateKbps: s.bitrateKbps ?? '-',
      sizeText: formatSize(s.sizeBytes),
      durationText: formatDuration(s.durationSeconds),
      statusLabel: s.isPrimary === 1 ? '主音源' : '普通',
    }))
  } catch (e) {
    ElMessage.error('加载音源失败')
  } finally {
    loading.value = false
  }
}

function onFileChange(file, files) {
  fileList.value = files.slice(-1)
}
function onFileRemove() {
  resetUploadState()
}
function clearFile() {
  if (uploading.value) return
  resetUploadState()
}

async function doUpload(options) {
  if (!props.trackId) return
  uploading.value = true
  uploadProgress.value = 0
  uploadStatusText.value = '上传中...'
  uploadDone.value = false
  transcodeProgress.value = 0
  stopTranscodeProgressTimer()
  try {
    const taskResp = await startTrackSourceUploadTask(
      props.trackId,
      options.file,
      undefined,
      (p) => {
        uploadProgress.value = p
        if (p >= 100) {
          uploadStatusText.value = '上传完成，后台处理中...'
          transcodeProgress.value = 0
          if (!transcodeProgressTimer) {
            let n = 0
            transcodeProgressTimer = setInterval(() => {
              n += 1
              if (transcodeProgress.value < 90) {
                transcodeProgress.value = Math.min(90, 10 + n * 8)
              }
            }, 400)
          }
        }
      }
    )
    const taskId = taskResp?.taskId || taskResp?.id
    if (taskId) {
      let completed = false
      for (let i = 0; i < 900; i += 1) {
        const status = await getTrackSourceUploadTaskStatus(taskId)
        if (status?.progress != null) {
          transcodeProgress.value = Math.max(transcodeProgress.value, Number(status.progress) || 0)
        }
        if (status?.status === 'COMPLETED') {
          completed = true
          break
        }
        if (status?.status === 'FAILED') {
          throw new Error(status?.error || '上传处理失败')
        }
        await new Promise(resolve => setTimeout(resolve, 2000))
      }
      if (!completed) {
        throw new Error('后台处理超时，请稍后刷新查看结果')
      }
    }
    stopTranscodeProgressTimer()
    transcodeProgress.value = 100
    uploadStatusText.value = '上传完成'
    uploadDone.value = true
    ElMessage.success('上传成功')
    await loadSources()
    emit('changed')
  } catch (e) {
    stopTranscodeProgressTimer()
    transcodeProgress.value = 0
    ElMessage.error(e?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

function submitUpload() {
  if (!fileList.value.length) return ElMessage.warning('请先选择文件')
  uploadRef.value?.submit()
}

async function removeSource(row) {
  try {
    await ElMessageBox.confirm('确认删除该音源吗？', '提示', { type: 'warning' })
    await deleteAdminTrackSource(row.id)
    ElMessage.success('已删除')
    await loadSources()
    emit('changed')
  } catch (e) {}
}

async function setPrimary(row) {
  try {
    await setAdminTrackPrimarySource(props.trackId, row.id)
    ElMessage.success('已设置主音源')
    await loadSources()
    emit('changed')
  } catch (e) {
    ElMessage.error('设置失败')
  }
}

function formatDuration(seconds) {
  const total = Number(seconds || 0)
  if (!total) return '-'
  const mins = Math.floor(total / 60)
  const secs = Math.floor(total % 60)
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

function formatSize(bytes) {
  const b = Number(bytes || 0)
  if (!b) return '-'
  if (b < 1024) return `${b} B`
  const kb = b / 1024
  if (kb < 1024) return `${kb.toFixed(1)} KB`
  const mb = kb / 1024
  if (mb < 1024) return `${mb.toFixed(1)} MB`
  const gb = mb / 1024
  return `${gb.toFixed(2)} GB`
}
</script>

<style scoped>
.dialog-header { display: flex; justify-content: space-between; align-items: center; padding: 0 8px; }
.info { margin: 8px 0 12px; color: #606266; }
.upload-block { margin-top: 14px; }
.progress-section { margin-top: 14px; padding: 12px; background: #f5f7fa; border-radius: 8px; }
.progress-row { display: flex; align-items: center; gap: 12px; }
.progress-row .progress-label { width: 80px; font-size: 13px; color: #606266; }
.progress-row :deep(.el-progress) { flex: 1; }
.progress-status { font-size: 12px; color: #909399; margin-top: 4px; margin-bottom: 8px; }
.progress-row.transcode-row { margin-top: 10px; }
.upload-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 10px; }
</style>
