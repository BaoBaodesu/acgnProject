<template>
  <el-dialog v-model="visible" width="920px" destroy-on-close @opened="loadSources">
    <template #header>
      <div class="dialog-header">
        <h3>音源管理</h3>
        <el-button type="text" @click="visible = false">关闭</el-button>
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
          accept="audio/*"
      >
        <div class="el-upload__text">拖拽或点击上传音源</div>
      </el-upload>

      <div class="upload-actions">
        <el-button @click="clearFile">清空</el-button>
        <el-button type="primary" :loading="uploading" @click="submitUpload">开始上传</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchAdminTrackSources,
  uploadTrackSource,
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
  fileList.value = []
}
function clearFile() {
  fileList.value = []
}

async function doUpload(options) {
  if (!props.trackId) return
  uploading.value = true
  try {
    await uploadTrackSource(props.trackId, options.file)
    ElMessage.success('上传成功')
    await loadSources()
    emit('changed')
    visible.value = false
  } catch (e) {
    ElMessage.error('上传失败')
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
.upload-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 10px; }
</style>
