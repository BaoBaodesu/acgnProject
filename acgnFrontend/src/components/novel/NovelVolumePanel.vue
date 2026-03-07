<template>
  <div class="space-y-3">
    <div class="flex items-center justify-between">
      <div class="text-sm text-gray-600">卷管理（{{ volumeList.length }}）</div>
      <div class="flex items-center gap-2">
        <el-button size="small" type="primary" @click="openAddVolumeDialog">添加卷</el-button>
        <el-button size="small" type="success" :disabled="volumeList.length === 0" @click="openUploadDialog()">上传卷文件</el-button>
        <el-button size="small" type="info" :disabled="volumeList.length === 0" :loading="refreshWordLoading" @click="onRefreshWordCounts">刷新字数</el-button>
      </div>
    </div>

    <el-card v-for="vol in volumeList" :key="vol.id" shadow="never" class="volume-card" :class="{ 'volume-card-unshelved': vol.isDeleted }">
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <div class="flex items-center gap-3">
            <img v-if="vol.coverUrl" :src="vol.coverUrl" class="h-12 w-10 rounded border object-cover" />
            <el-input v-model="vol.editTitle" size="small" style="width: 220px" />
            <el-tag size="small" :type="vol.sourceType === 1 ? 'success' : 'info'">{{ vol.sourceType === 1 ? 'EPUB' : '手动' }}</el-tag>
            <el-tag v-if="vol.isDeleted" size="small" type="info">已下架</el-tag>
            <span class="text-xs text-gray-500">章节 {{ vol.chapters.length }}</span>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <el-button size="small" @click="toggleFold(vol.id)">{{ collapsedIds.has(vol.id) ? '展开' : '折叠' }}</el-button>
            <el-button size="small" :type="vol.isDeleted ? 'success' : 'warning'" @click="toggleVolumeShelf(vol)">
              {{ vol.isDeleted ? '上架' : '下架' }}
            </el-button>
            <el-button size="small" type="primary" @click="renameVolume(vol)">重命名</el-button>
            <el-button size="small" type="success" @click="openUploadDialog(vol)">上传文件</el-button>
            <el-button size="small" type="primary" plain @click="createChapterInVolume(vol)">新建章节</el-button>
            <el-button size="small" type="danger" @click="confirmRemoveVolume(vol)">删除</el-button>
          </div>
        </div>
      </template>

      <el-table v-if="!collapsedIds.has(vol.id)" :data="vol.chapters" size="small" border>
        <el-table-column label="标题" min-width="180">
          <template #default="{ row }">
            <el-input v-model="row.title" size="small" @blur="renameChapter(row)" />
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="90" />
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ row.publishTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260">
          <template #default="{ row }">
            <el-button
              size="small"
              :type="row.publishTime ? 'warning' : 'success'"
              text
              @click="toggleChapterShelf(row)"
            >
              {{ row.publishTime ? '下架' : '上架' }}
            </el-button>
            <el-button size="small" type="warning" text @click="resendChapterNotify(row)">重发通知</el-button>
            <el-popconfirm title="删除章节？" @confirm="removeChapter(row)">
              <template #reference><el-button size="small" type="danger" text>删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="volumeDialogVisible" title="添加卷" width="420px" destroy-on-close @closed="onVolumeDialogClosed">
      <el-form label-width="90px">
        <el-form-item label="卷标题" required>
          <el-input v-model="volumeFormTitle" placeholder="请输入卷标题" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="volumeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmVolumeDialog">确认添加</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="uploadDialogVisible" title="上传卷文件" width="520px" destroy-on-close @closed="onUploadDialogClosed">
      <el-form label-width="90px">
        <el-form-item label="目标卷" required>
          <el-select v-model="uploadTargetVolumeId" placeholder="请选择卷" style="width: 100%">
            <el-option v-for="vol in volumeList" :key="vol.id" :label="vol.title || `卷 ${vol.id}`" :value="vol.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="上传文件" required>
          <el-upload
            drag
            :auto-upload="false"
            :limit="1"
            accept=".epub,.txt,.zip"
            :file-list="uploadFileList"
            :on-change="handleUploadFileChange"
            :on-remove="handleUploadFileRemove"
          >
            <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
            <div class="el-upload__tip">仅支持 .epub / .txt / .zip</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmUploadDialog">确认上传</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskDialogVisible" title="上传进度" width="420px" append-to-body>
      <el-progress :percentage="taskProgress" :status="taskStatus === 'FAILED' ? 'exception' : undefined" />
      <p class="mt-2 text-xs text-gray-500">{{ taskStatusText }}</p>
    </el-dialog>

    <el-dialog v-model="chapterCreateVisible" title="新建章节" width="480px" destroy-on-close @closed="onChapterCreateClosed">
      <el-form label-width="110px">
        <el-form-item label="章节标题" required>
          <el-input v-model="chapterCreateTitle" placeholder="例如：第一章" />
        </el-form-item>
        <el-form-item label="定时发布">
          <el-switch v-model="chapterCreateSchedule" :active-value="true" :inactive-value="false" />
        </el-form-item>
        <el-form-item v-if="chapterCreateSchedule" label="定时上架时间">
          <el-date-picker
            v-model="chapterCreateScheduledTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择上架时间"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterCreateVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmCreateChapter">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createVolumeAdmin,
  deleteChapter,
  deleteVolumeAdmin,
  getNovelChaptersAdmin,
  getNovelImportTaskStatus,
  getVolumesAdmin,
  refreshChapterWordCounts,
  publishChapter,
  unpublishChapter,
  resendNovelChapterNotify,
  startNovelImportTask,
  toAbsoluteUrl,
  updateChapter,
  updateVolumeAdmin,
} from '@/api/novelApi'

const props = defineProps({ novelId: { type: [Number, String], required: true } })
const emit = defineEmits(['change'])

const volumeList = ref([])
const collapsedIds = reactive(new Set())

const taskDialogVisible = ref(false)
const taskProgress = ref(0)
const taskStatus = ref('PROCESSING')
const taskStatusText = ref('处理中...')

const volumeDialogVisible = ref(false)
const volumeFormTitle = ref('新卷')
const refreshWordLoading = ref(false)

const uploadDialogVisible = ref(false)
const uploadTargetVolumeId = ref(null)
const uploadFileList = ref([])
const uploadFile = ref(null)

const chapterCreateVisible = ref(false)
const chapterCreateTitle = ref('')
const chapterCreateSchedule = ref(false)
const chapterCreateScheduledTime = ref('')
const chapterCreateVolumeId = ref(null)

const ALLOWED_EXT = ['.epub', '.txt', '.zip']

function isAllowedFile(file) {
  const name = String(file?.name || '').toLowerCase()
  return ALLOWED_EXT.some(ext => name.endsWith(ext))
}

function encodePathSegments(path) {
  const clean = String(path || '').replace(/\\/g, '/').replace(/^\/+/, '')
  if (!clean) return ''
  return clean.split('/').map(seg => encodeURIComponent(seg)).join('/')
}

function toVolumeCoverUrl(novelId, volumeId, coverRelPath) {
  if (!coverRelPath) return ''
  const encoded = encodePathSegments(coverRelPath)
  const path = `/portal/novels/${novelId}/volumes/${volumeId}/res/${encoded}`
  return toAbsoluteUrl(path)
}

function asSuccess(res) {
  if (res === false) return false
  if (res && typeof res === 'object' && 'data' in res) return res.data !== false
  return true
}

async function loadData() {
  const [volRes, chapterRes] = await Promise.all([
    getVolumesAdmin(props.novelId),
    getNovelChaptersAdmin(props.novelId),
  ])
  const volumes = Array.isArray(volRes?.data) ? volRes.data : Array.isArray(volRes) ? volRes : []
  const chapters = Array.isArray(chapterRes?.items) ? chapterRes.items : []
  volumeList.value = volumes.map(v => ({
    ...v,
    editTitle: v.title,
    coverUrl: toVolumeCoverUrl(props.novelId, v.id, v.coverRelPath),
    isDeleted: v.isDeleted ?? v.is_deleted ?? 0,
    chapters: chapters.filter(c => c.volumeId === v.id),
  }))
}

async function initVolumePanel() {
  try {
    await refreshChapterWordCounts(props.novelId)
  } catch (error) {
    // 自动刷新失败只打日志，不打断页面加载
    console.error('自动刷新章节字数失败', error)
  }
  await loadData()
  emit('change')
}

async function pollTask(taskId) {
  if (!taskId) throw new Error('缺少任务ID')
  taskDialogVisible.value = true
  taskStatus.value = 'PROCESSING'
  taskProgress.value = 0
  taskStatusText.value = '处理中...'
  try {
    for (let i = 0; i < 120; i += 1) {
      const info = await getNovelImportTaskStatus(taskId)
      taskProgress.value = info?.progress || 0
      taskStatus.value = info?.status || 'PROCESSING'
      taskStatusText.value = info?.error || info?.status || '处理中...'
      if (taskStatus.value === 'COMPLETED') {
        await loadData()
        emit('change')
        return
      }
      if (taskStatus.value === 'FAILED') {
        throw new Error(info?.error || '上传失败')
      }
      await new Promise(r => setTimeout(r, 1200))
    }
    throw new Error('处理超时，请稍后刷新查看结果')
  } finally {
    taskDialogVisible.value = false
  }
}

async function uploadByPayload(payload, successText) {
  const res = await startNovelImportTask(props.novelId, payload)
  const taskId = res?.data?.taskId || res?.taskId
  await pollTask(taskId)
  ElMessage.success(successText)
}

function openAddVolumeDialog() {
  volumeFormTitle.value = '新卷'
  volumeDialogVisible.value = true
}

function onVolumeDialogClosed() {
  volumeFormTitle.value = '新卷'
}

async function confirmVolumeDialog() {
  const title = (volumeFormTitle.value || '').trim()
  if (!title) {
    ElMessage.warning('请填写卷标题')
    return
  }
  try {
    const res = await createVolumeAdmin(props.novelId, { title })
    const volumeId = res?.data?.id ?? res?.data ?? res
    if (!volumeId) throw new Error('创建卷失败')
    volumeDialogVisible.value = false
    ElMessage.success('卷已创建')
    await loadData()
    emit('change')
  } catch (error) {
    ElMessage.error(error?.message || '创建卷失败')
  }
}

function openUploadDialog(vol) {
  if (volumeList.value.length === 0) {
    ElMessage.warning('请先添加卷')
    return
  }
  uploadTargetVolumeId.value = vol?.id ?? volumeList.value[0]?.id ?? null
  uploadFile.value = null
  uploadFileList.value = []
  uploadDialogVisible.value = true
}

function onUploadDialogClosed() {
  uploadTargetVolumeId.value = null
  uploadFile.value = null
  uploadFileList.value = []
}

function handleUploadFileChange(file, fileList) {
  const raw = file?.raw
  if (!raw) return
  if (!isAllowedFile(raw)) {
    ElMessage.warning('仅支持 .epub / .txt / .zip 文件')
    uploadFile.value = null
    uploadFileList.value = []
    return
  }
  uploadFile.value = raw
  uploadFileList.value = fileList.slice(-1)
}

function handleUploadFileRemove() {
  uploadFile.value = null
  uploadFileList.value = []
}

async function confirmUploadDialog() {
  if (!uploadTargetVolumeId.value) {
    ElMessage.warning('请选择目标卷')
    return
  }
  if (!uploadFile.value) {
    ElMessage.warning('请先选择上传文件')
    return
  }
  try {
    await uploadByPayload(
      { file: uploadFile.value, volumeId: uploadTargetVolumeId.value },
      '卷文件上传完成',
    )
    uploadDialogVisible.value = false
  } catch (error) {
    ElMessage.error(error?.message || '上传失败')
  }
}

async function renameVolume(vol) {
  await updateVolumeAdmin(props.novelId, vol.id, { title: vol.editTitle })
  ElMessage.success('卷标题已更新')
  await loadData()
  emit('change')
}

async function toggleVolumeShelf(vol) {
  const shelved = !!vol.isDeleted
  try {
    await updateVolumeAdmin(props.novelId, vol.id, { shelved })
    ElMessage.success(shelved ? '已上架' : '已下架')
    await loadData()
    emit('change')
  } catch (error) {
    ElMessage.error(error?.message || '操作失败')
  }
}

function confirmRemoveVolume(vol) {
  ElMessageBox.confirm(
    '确认永久删除该卷？将删除该卷下所有章节、章节内容及卷目录文件，且不可恢复。',
    '删除卷',
    {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    },
  )
    .then(() => removeVolume(vol))
    .catch(() => {})
}

async function removeVolume(vol) {
  try {
    const res = await deleteVolumeAdmin(props.novelId, vol.id)
    if (!asSuccess(res)) throw new Error('删除失败')
    ElMessage.success('卷已删除')
    await loadData()
    emit('change')
  } catch (error) {
    ElMessage.error(error?.message || '删除卷失败')
  }
}

function openChapterCreateDialog(vol) {
  const nextInVolume = (Array.isArray(vol.chapters) ? vol.chapters.length : 0) + 1
  chapterCreateVolumeId.value = vol.id
  chapterCreateTitle.value = `第${nextInVolume}章`
  chapterCreateSchedule.value = false
  chapterCreateScheduledTime.value = ''
  chapterCreateVisible.value = true
}

function onChapterCreateClosed() {
  chapterCreateVolumeId.value = null
  chapterCreateTitle.value = ''
  chapterCreateSchedule.value = false
  chapterCreateScheduledTime.value = ''
}

async function confirmCreateChapter() {
  const title = (chapterCreateTitle.value || '').trim()
  if (!title) {
    ElMessage.warning('请填写章节标题')
    return
  }
  const vol = volumeList.value.find(v => v.id === chapterCreateVolumeId.value)
  if (!vol) {
    ElMessage.warning('卷不存在')
    return
  }
  const nextInVolume = (Array.isArray(vol.chapters) ? vol.chapters.length : 0) + 1
  const payload = {
    title,
    volumeId: vol.id,
    chapterInVolume: nextInVolume,
    isVip: 0,
    wordCount: 0,
  }
  if (chapterCreateSchedule.value && chapterCreateScheduledTime.value) {
    payload.scheduledPublishTime = chapterCreateScheduledTime.value
  }
  try {
    await updateChapter(Number(props.novelId), null, payload)
    chapterCreateVisible.value = false
    ElMessage.success('章节已创建')
    await loadData()
    emit('change')
  } catch (e) {
    ElMessage.error(e?.message || '创建章节失败')
  }
}

async function createChapterInVolume(vol) {
  openChapterCreateDialog(vol)
}

async function resendChapterNotify(row) {
  try {
    await resendNovelChapterNotify(row.id)
    ElMessage.success('章节更新通知已重发')
  } catch (e) {
    ElMessage.error(e?.message || '重发通知失败')
  }
}

async function renameChapter(row) {
  await updateChapter(props.novelId, row.id, {
    title: row.title,
    wordCount: row.wordCount,
    isVip: row.isVip,
    publishTime: row.publishTime,
    volumeId: row.volumeId,
    chapterInVolume: row.chapterInVolume,
  })
}

async function removeChapter(row) {
  await deleteChapter(row.id)
  ElMessage.success('章节已删除')
  await loadData()
  emit('change')
}

async function toggleChapterShelf(row) {
  const wasPublished = !!row.publishTime
  try {
    if (wasPublished) {
      await unpublishChapter(row.id)
      row.publishTime = null
      ElMessage.success('已下架，用户端将不可见')
    } else {
      await publishChapter(row.id)
      row.publishTime = new Date().toISOString()
      ElMessage.success('已上架')
    }
    await loadData()
    emit('change')
  } catch (error) {
    ElMessage.error(error?.message || '操作失败')
  }
}

async function onRefreshWordCounts() {
  refreshWordLoading.value = true
  try {
    await refreshChapterWordCounts(props.novelId)
    ElMessage.success('字数已刷新')
    await loadData()
    emit('change')
  } catch (error) {
    ElMessage.error(error?.message || '刷新字数失败')
  } finally {
    refreshWordLoading.value = false
  }
}

function toggleFold(id) {
  if (collapsedIds.has(id)) collapsedIds.delete(id)
  else collapsedIds.add(id)
}

onMounted(initVolumePanel)
</script>

<style scoped>
.volume-card :deep(.el-card__header) {
  padding: 10px 14px;
}
.volume-card-unshelved {
  opacity: 0.85;
}
.volume-card-unshelved :deep(.el-card__header) {
  background: var(--el-fill-color-light);
}
</style>
