<template>
  <div class="space-y-4">
    <div class="flex items-center justify-between">
      <h3 class="text-base font-semibold">卷管理</h3>
      <el-upload :show-file-list="false" accept=".epub" :auto-upload="false" :on-change="onImportNew">
        <el-button type="primary">导入新卷 EPUB</el-button>
      </el-upload>
    </div>

    <el-card v-for="vol in volumes" :key="vol.id" class="mb-3">
      <div class="flex items-start justify-between gap-3">
        <div class="flex gap-3">
          <img v-if="vol.coverUrl" :src="vol.coverUrl" class="w-14 h-20 object-cover rounded border" alt="cover" />
          <div>
            <div class="flex items-center gap-2">
              <el-input v-model="vol.editTitle" size="small" style="width:220px" />
              <el-button size="small" @click="renameVolume(vol)">重命名</el-button>
              <el-tag size="small" :type="vol.sourceType === 1 ? 'success' : 'info'">{{ vol.sourceType === 1 ? 'EPUB' : '手动' }}</el-tag>
            </div>
            <div class="text-xs text-gray-500 mt-2">章节数：{{ vol.chapters.length }}</div>
          </div>
        </div>
        <div class="flex items-center gap-2">
          <el-upload v-if="vol.sourceType === 1" :show-file-list="false" accept=".epub" :auto-upload="false" :on-change="(f)=>onReimport(vol,f)">
            <el-button size="small" type="primary" plain>重新导入</el-button>
          </el-upload>
          <el-popconfirm title="确认删除该卷及其章节？" @confirm="removeVolume(vol)">
            <template #reference><el-button size="small" type="danger" plain>删除卷</el-button></template>
          </el-popconfirm>
          <el-button text @click="toggleCollapse(vol.id)">{{ collapsedIds.has(vol.id) ? '展开章节' : '收起章节' }}</el-button>
        </div>
      </div>

      <el-table v-if="!collapsedIds.has(vol.id)" :data="vol.chapters" size="small" class="mt-3" border>
        <el-table-column prop="chapterIndex" label="#" width="70" />
        <el-table-column label="标题">
          <template #default="{ row }">
            <el-input v-model="row.editTitle" size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="90" />
        <el-table-column prop="publishTime" label="发布时间" width="180" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="saveChapterTitle(row)">保存</el-button>
            <el-popconfirm title="确认删除章节？" @confirm="removeChapter(row)">
              <template #reference><el-button size="small" type="danger" plain>删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="progressVisible" title="导入中" width="420px" :close-on-click-modal="false">
      <el-progress :percentage="progress" />
      <div class="text-xs text-gray-500 mt-2">{{ progressText }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { deleteChapter, deleteVolumeAdmin, getNovelChaptersAdmin, getNovelImportTaskStatus, getVolumesAdmin, reimportEpubToVolume, startNovelImportTask, updateChapter, updateVolumeAdmin } from '@/api/novelApi'

const props = defineProps({ novelId: { type: [Number, String], required: true } })
const emit = defineEmits(['change'])

const volumes = ref([])
const collapsedIds = reactive(new Set())
const progressVisible = ref(false)
const progress = ref(0)
const progressText = ref('准备中...')

const loadVolumes = async () => {
  const [volRes, chRes] = await Promise.all([getVolumesAdmin(props.novelId), getNovelChaptersAdmin(props.novelId)])
  const volList = Array.isArray(volRes?.data) ? volRes.data : Array.isArray(volRes) ? volRes : []
  const chapters = chRes?.items || []
  const byVol = new Map()
  chapters.forEach(c => {
    const key = c.volumeId
    if (!byVol.has(key)) byVol.set(key, [])
    byVol.get(key).push({ ...c, editTitle: c.title })
  })
  volumes.value = volList.map(v => ({
    ...v,
    editTitle: v.title,
    coverUrl: v.coverRelPath ? `/portal/novels/${props.novelId}/volumes/${v.id}/res/${v.coverRelPath}` : '',
    chapters: byVol.get(v.id) || [],
  }))
}

const renameVolume = async (vol) => {
  await updateVolumeAdmin(props.novelId, vol.id, { title: vol.editTitle })
  ElMessage.success('卷标题已更新')
  await loadVolumes()
  emit('change')
}

const removeVolume = async (vol) => {
  await deleteVolumeAdmin(props.novelId, vol.id)
  ElMessage.success('卷已删除')
  await loadVolumes()
  emit('change')
}

const saveChapterTitle = async (chapter) => {
  await updateChapter(props.novelId, chapter.id, { title: chapter.editTitle })
  ElMessage.success('章节已更新')
  await loadVolumes()
  emit('change')
}

const removeChapter = async (chapter) => {
  await deleteChapter(chapter.id)
  ElMessage.success('章节已删除')
  await loadVolumes()
  emit('change')
}

const toggleCollapse = (id) => {
  if (collapsedIds.has(id)) collapsedIds.delete(id)
  else collapsedIds.add(id)
}

const pollTask = async (taskId) => {
  progressVisible.value = true
  progress.value = 20
  while (true) {
    const data = await getNovelImportTaskStatus(taskId)
    progress.value = Math.max(20, data?.progress || 20)
    progressText.value = data?.status || 'PROCESSING'
    if (data?.status === 'COMPLETED') {
      progress.value = 100
      progressText.value = '导入完成'
      break
    }
    if (data?.status === 'FAILED') {
      throw new Error(data?.error || '导入失败')
    }
    await new Promise(r => setTimeout(r, 1200))
  }
  progressVisible.value = false
  await loadVolumes()
  emit('change')
}

const onImportNew = async (file) => {
  const res = await startNovelImportTask(props.novelId, { file: file.raw })
  const taskId = res?.data?.taskId || res?.taskId
  if (!taskId) return
  await pollTask(taskId)
}

const onReimport = async (vol, file) => {
  const res = await reimportEpubToVolume(props.novelId, vol.id, file.raw)
  const taskId = res?.data?.taskId || res?.taskId
  if (!taskId) return
  await pollTask(taskId)
}

onMounted(loadVolumes)
</script>
