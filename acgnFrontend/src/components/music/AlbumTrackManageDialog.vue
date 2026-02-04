<template>
  <el-dialog
      v-model="visible"
      width="920px"
      destroy-on-close
      :close-on-click-modal="true"
      @opened="onOpened"
      @closed="onClosed"
  >
    <template #header>
      <div class="dialog-header">
        <h3>专辑歌曲管理</h3>
        <el-button type="text" @click="visible = false">关闭</el-button>
      </div>
    </template>

    <div class="toolbar">
      <div class="title">{{ albumTitle || '-' }}</div>
      <el-button type="primary" @click="openAddTrack">添加歌曲</el-button>
    </div>

    <el-table
        ref="tableRef"
        :data="trackList"
        border
        stripe
        row-key="id"
        v-loading="loading"
    >
      <el-table-column width="56" label="">
        <template #default>
          <span class="drag-handle">≡</span>
        </template>
      </el-table-column>

      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column prop="artistName" label="艺人" min-width="180" show-overflow-tooltip />
      <el-table-column prop="duration" label="时长" width="110" />

      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="removeTrack(row)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="hint">
      拖动左侧把手调整顺序，松开后会自动保存。
    </div>

    <el-dialog v-model="addDialogVisible" title="添加歌曲" width="560px" append-to-body>
      <div class="add-track-body">
        <el-input
            v-model="trackKeyword"
            placeholder="搜索歌曲标题/艺人"
            clearable
            @input="loadTrackOptions"
        />
        <el-select
            v-model="selectedTrackIds"
            multiple
            filterable
            collapse-tags
            :max-collapse-tags="4"
            :loading="trackLoading"
            placeholder="选择要添加的歌曲"
            style="width: 100%; margin-top: 12px"
        >
          <el-option
              v-for="track in trackOptions"
              :key="track.id"
              :label="track.label"
              :value="track.id"
          />
        </el-select>
      </div>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingTracks" @click="confirmAddTracks">确认添加</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import Sortable from 'sortablejs'
import { ElMessage, ElMessageBox } from 'element-plus'

// 你需要在 adminMusicApi 里补这些接口（下面第 4 节给）
import { fetchAdminAlbumTracks, fetchAdminTracks, updateAdminAlbumTrackOrder, removeAdminAlbumTrack } from '@/api/adminMusicApi'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  albumId: { type: [Number, String], default: null },
  albumTitle: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue', 'changed'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const loading = ref(false)
const trackList = ref([])
const tableRef = ref(null)
let sortable = null
const addDialogVisible = ref(false)
const trackOptions = ref([])
const selectedTrackIds = ref([])
const trackKeyword = ref('')
const trackLoading = ref(false)
const savingTracks = ref(false)

watch(
    () => props.albumId,
    () => {
      if (visible.value) loadTracks()
    },
)

async function onOpened() {
  await loadTracks()
  await initSortable()
}

function onClosed() {
  trackList.value = []
  destroySortable()
}

function destroySortable() {
  if (sortable) {
    sortable.destroy()
    sortable = null
  }
}

async function loadTracks() {
  if (!props.albumId) return
  loading.value = true
  try {
    const { items } = await fetchAdminAlbumTracks(props.albumId)
    trackList.value = (items || []).map(t => ({
      id: t.id ?? t.contentId,
      title: t.title || t.name || '-',
      artistName: t.artistName || t.artistNames || '-',
      duration: t.durationSeconds ? formatDuration(t.durationSeconds) : '-',
    }))
  } catch (e) {
    ElMessage.error('加载专辑歌曲失败')
  } finally {
    loading.value = false
  }
}

async function initSortable() {
  await nextTick()
  destroySortable()

  const tbody = tableRef.value?.$el?.querySelector('.el-table__body-wrapper tbody')
  if (!tbody) return

  sortable = new Sortable(tbody, {
    animation: 150,
    handle: '.drag-handle',
    onEnd: async (evt) => {
      const { oldIndex, newIndex } = evt
      if (oldIndex == null || newIndex == null || oldIndex === newIndex) return

      const moved = trackList.value.splice(oldIndex, 1)[0]
      trackList.value.splice(newIndex, 0, moved)

      await saveOrder()
    },
  })
}

async function saveOrder() {
  if (!props.albumId) return
  try {
    const orderedIds = trackList.value.map(t => t.id)
    await updateAdminAlbumTrackOrder(props.albumId, orderedIds)
    ElMessage.success('顺序已保存')
    emit('changed')
  } catch (e) {
    ElMessage.error('保存顺序失败')
  }
}

async function removeTrack(row) {
  if (!props.albumId) return
  try {
    await ElMessageBox.confirm(`确认从专辑移除歌曲「${row.title}」吗？`, '提示', { type: 'warning' })
    await removeAdminAlbumTrack(props.albumId, row.id)
    ElMessage.success('已移除')
    await loadTracks()
    await initSortable()
    emit('changed')
  } catch (e) {}
}

function openAddTrack() {
  selectedTrackIds.value = trackList.value.map(item => item.id).filter(Boolean)
  addDialogVisible.value = true
  loadTrackOptions()
}

async function loadTrackOptions() {
  if (!addDialogVisible.value) return
  trackLoading.value = true
  try {
    const { items } = await fetchAdminTracks({
      page: 1,
      pageSize: 200,
      keyword: trackKeyword.value || undefined,
    })
    trackOptions.value = (items || []).map(item => ({
      id: item.id,
      label: `${item.title || '未命名'}${item.artistName ? ' - ' + item.artistName : ''}`,
    }))
  } catch (e) {
    ElMessage.error('加载歌曲列表失败')
  } finally {
    trackLoading.value = false
  }
}

async function confirmAddTracks() {
  if (!props.albumId) return
  const existing = trackList.value.map(item => item.id)
  const merged = Array.from(new Set([...existing, ...selectedTrackIds.value]))
  if (!merged.length) {
    return ElMessage.warning('请先选择歌曲')
  }
  savingTracks.value = true
  try {
    await updateAdminAlbumTrackOrder(props.albumId, merged)
    ElMessage.success('歌曲已添加')
    addDialogVisible.value = false
    trackKeyword.value = ''
    selectedTrackIds.value = []
    await loadTracks()
    await initSortable()
    emit('changed')
  } catch (e) {
    ElMessage.error('添加歌曲失败')
  } finally {
    savingTracks.value = false
  }
}

function formatDuration(seconds) {
  const s = Number(seconds || 0)
  if (s <= 0) return '-'
  const m = Math.floor(s / 60)
  const r = Math.floor(s % 60)
  return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
}
</script>

<style scoped>
.dialog-header { display: flex; justify-content: space-between; align-items: center; padding: 0 8px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin: 10px 0 12px; }
.toolbar .title { font-weight: 600; color: #303133; }
.drag-handle { cursor: grab; user-select: none; font-size: 18px; color: #909399; padding: 0 6px; display: inline-block; }
.hint { margin-top: 10px; color: #909399; font-size: 12px; }
.add-track-body { display: flex; flex-direction: column; gap: 8px; }
</style>
