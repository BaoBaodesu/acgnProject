<template>
  <div class="space-y-3">
    <div class="flex items-center justify-between">
      <div class="text-sm text-gray-600">卷管理（{{ volumeList.length }}）</div>
      <div class="flex items-center gap-2">
        <el-button size="small" type="primary" @click="createNewVolume">添加卷</el-button>
        <el-upload :auto-upload="false" :show-file-list="false" accept=".epub,.txt,.zip" :on-change="onUploadToNewVolume" :disabled="volumeList.length === 0">
          <el-button size="small" type="success" :disabled="volumeList.length === 0">上传小说文件到新卷</el-button>
        </el-upload>
      </div>
    </div>

    <el-card v-for="vol in volumeList" :key="vol.id" shadow="never" class="volume-card">
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <div class="flex items-center gap-3">
            <img v-if="vol.coverUrl" :src="vol.coverUrl" class="h-12 w-10 rounded border object-cover" />
            <el-input v-model="vol.editTitle" size="small" style="width: 220px" />
            <el-tag size="small" :type="vol.sourceType === 1 ? 'success' : 'info'">{{ vol.sourceType === 1 ? 'EPUB' : '手动' }}</el-tag>
            <span class="text-xs text-gray-500">章节 {{ vol.chapters.length }}</span>
          </div>
          <div class="flex items-center gap-2">
            <el-button size="small" @click="toggleFold(vol.id)">{{ collapsedIds.has(vol.id) ? '展开' : '折叠' }}</el-button>
            <el-button size="small" type="primary" @click="renameVolume(vol)">重命名</el-button>
            <el-upload :auto-upload="false" :show-file-list="false" accept=".epub,.txt,.zip" :on-change="(f)=>onUploadToVolume(vol, f)">
              <el-button size="small" type="success">上传小说文件</el-button>
            </el-upload>
            <el-button size="small" type="primary" plain @click="createChapterInVolume(vol)">新建章节</el-button>
            <el-popconfirm title="确认删除该卷及章节？" @confirm="removeVolume(vol)">
              <template #reference><el-button size="small" type="danger">删除</el-button></template>
            </el-popconfirm>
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
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-popconfirm title="删除章节？" @confirm="removeChapter(row)">
              <template #reference><el-button size="small" type="danger" text>删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="taskDialogVisible" title="上传进度" width="420px" append-to-body>
      <el-progress :percentage="taskProgress" :status="taskStatus === 'FAILED' ? 'exception' : undefined" />
      <p class="mt-2 text-xs text-gray-500">{{ taskStatusText }}</p>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createVolumeAdmin,
  deleteChapter,
  deleteVolumeAdmin,
  getNovelChaptersAdmin,
  getNovelImportTaskStatus,
  getVolumesAdmin,
  startNovelImportTask,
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

const loadData = async () => {
  const [volRes, chapterRes] = await Promise.all([getVolumesAdmin(props.novelId), getNovelChaptersAdmin(props.novelId)])
  const volumes = Array.isArray(volRes?.data) ? volRes.data : Array.isArray(volRes) ? volRes : []
  const chapters = Array.isArray(chapterRes?.items) ? chapterRes.items : []
  volumeList.value = volumes.map(v => ({
    ...v,
    editTitle: v.title,
    coverUrl: v.coverRelPath ? `/portal/novels/${props.novelId}/volumes/${v.id}/res/${v.coverRelPath}` : '',
    chapters: chapters.filter(c => c.volumeId === v.id),
  }))
}

const pollTask = async (taskId) => {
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

const uploadByPayload = async (payload, successText) => {
  const res = await startNovelImportTask(props.novelId, payload)
  const taskId = res?.data?.taskId || res?.taskId
  await pollTask(taskId)
  ElMessage.success(successText)
}

const createNewVolume = async () => {
  try {
    await createVolumeAdmin(props.novelId, { title: '新卷' })
    ElMessage.success('卷已创建')
    await loadData()
    emit('change')
  } catch (error) {
    console.error('创建卷失败', error)
    ElMessage.error(error?.message || '创建卷失败')
  }
}

const onUploadToNewVolume = async (uploadFile) => {
  if (volumeList.value.length === 0) {
    ElMessage.warning('请先创建卷')
    return
  }
  try {
    // 先创建新卷
    const newVolumeRes = await createVolumeAdmin(props.novelId, { title: '新卷' })
    const newVolumeId = newVolumeRes?.data?.id ?? newVolumeRes?.data ?? newVolumeRes
    if (!newVolumeId) {
      throw new Error('创建新卷失败')
    }
    // 然后上传文件到新卷
    await uploadByPayload({ file: uploadFile.raw, volumeId: newVolumeId }, '新卷上传完成')
  } catch (error) {
    console.error('上传到新卷失败', error)
    ElMessage.error(error?.message || '上传到新卷失败')
  }
}

const onUploadToVolume = async (vol, uploadFile) => {
  await uploadByPayload({ file: uploadFile.raw, volumeId: vol.id }, '卷内上传完成')
}

const renameVolume = async (vol) => {
  await updateVolumeAdmin(props.novelId, vol.id, { title: vol.editTitle })
  ElMessage.success('卷标题已更新')
  await loadData()
  emit('change')
}

const removeVolume = async (vol) => {
  await deleteVolumeAdmin(props.novelId, vol.id)
  ElMessage.success('卷已删除')
  await loadData()
  emit('change')
}

const createChapterInVolume = async (vol) => {
  const nextInVolume = (Array.isArray(vol.chapters) ? vol.chapters.length : 0) + 1
  await updateChapter(props.novelId, null, {
    title: `第${nextInVolume}章`,
    volumeId: vol.id,
    chapterInVolume: nextInVolume,
    isVip: false,
    wordCount: 0,
  })
  ElMessage.success('章节已创建')
  await loadData()
  emit('change')
}

const renameChapter = async (row) => {
  await updateChapter(props.novelId, row.id, {
    title: row.title,
    wordCount: row.wordCount,
    isVip: row.isVip,
    publishTime: row.publishTime,
    volumeId: row.volumeId,
    chapterInVolume: row.chapterInVolume,
  })
}

const removeChapter = async (row) => {
  await deleteChapter(row.id)
  ElMessage.success('章节已删除')
  await loadData()
  emit('change')
}

const toggleFold = (id) => {
  if (collapsedIds.has(id)) collapsedIds.delete(id)
  else collapsedIds.add(id)
}

onMounted(loadData)
</script>
