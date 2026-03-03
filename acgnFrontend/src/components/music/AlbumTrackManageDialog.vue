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

    <el-dialog v-model="addDialogVisible" title="添加歌曲" width="640px" destroy-on-close class="add-track-dialog">
      <div class="add-track-toolbar">
        <el-input
            v-model="addTrackKeyword"
            placeholder="搜索歌曲/艺人"
            clearable
            @keyup.enter="loadAvailableTracks"
        />
        <el-button type="primary" @click="loadAvailableTracks">查询</el-button>
      </div>
      <div class="add-track-list-wrap">
        <div v-loading="addTrackLoading" class="add-track-list">
          <el-checkbox-group v-model="selectedTrackIds">
            <div
                v-for="track in addTrackOptions"
                :key="track.id"
                class="add-track-item"
            >
              <el-checkbox :label="track.id">
                <span class="add-track-label">{{ track.label }}</span>
              </el-checkbox>
            </div>
          </el-checkbox-group>
          <div v-if="!addTrackLoading && addTrackOptions.length === 0" class="add-track-empty">暂无可选歌曲，可修改搜索条件后查询</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="addTrackSubmitting" @click="confirmAddTracks">确认添加</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import Sortable from 'sortablejs'
import { ElMessage, ElMessageBox } from 'element-plus'

// 你需要在 adminMusicApi 里补这些接口（下面第 4 节给）
import {
  fetchAdminAlbumTracks,
  updateAdminAlbumTrackOrder,
  removeAdminAlbumTrack,
  fetchAdminTracks,
  updateAdminAlbumTracks,
} from '@/api/adminMusicApi'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  albumId: { type: [Number, String], default: null },
  albumTitle: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const loading = ref(false)
const trackList = ref([])
const tableRef = ref(null)
let sortable = null
const addDialogVisible = ref(false)
const addTrackKeyword = ref('')
const addTrackOptions = ref([])
const addTrackLoading = ref(false)
const addTrackSubmitting = ref(false)
const selectedTrackIds = ref([])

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
      id: String(t.id ?? t.contentId),
      title: t.title || t.name || '-',
      artistName: t.artistName || t.primaryArtistName || t.artist || '-',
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
  } catch (e) {}
}

function openAddTrack() {
  if (!props.albumId) return
  addDialogVisible.value = true
  selectedTrackIds.value = []
  addTrackKeyword.value = ''
  loadAvailableTracks()
}

async function loadAvailableTracks() {
  addTrackLoading.value = true
  try {
    const { items } = await fetchAdminTracks({
      keyword: addTrackKeyword.value,
      pageNo: 1,
      pageSize: 50,
    })
    const existingIds = new Set(trackList.value.map(t => t.id))
    const toTrackId = (t) => (t.id != null && t.id !== '' ? String(t.id) : (t.contentId != null ? String(t.contentId) : ''))
    addTrackOptions.value = (items || [])
      .filter(t => {
        const id = toTrackId(t)
        return id && !existingIds.has(id)
      })
      .map(t => ({
        id: toTrackId(t),
        label: `${t.title || '未命名歌曲'}${t.artistName ? ` - ${t.artistName}` : ''}`,
      }))
  } catch (e) {
    ElMessage.error('加载歌曲列表失败')
  } finally {
    addTrackLoading.value = false
  }
}

async function confirmAddTracks() {
  if (!props.albumId) return
  if (!selectedTrackIds.value.length) {
    return ElMessage.warning('请选择要添加的歌曲')
  }
  addTrackSubmitting.value = true
  try {
    const mergedIds = Array.from(new Set([
      ...trackList.value.map(t => t.id),
      ...selectedTrackIds.value.map(id => String(id)),
    ]))
    await updateAdminAlbumTracks(props.albumId, mergedIds)
    ElMessage.success('已添加歌曲')
    addDialogVisible.value = false
    await loadTracks()
    await initSortable()
  } catch (e) {
    ElMessage.error('添加歌曲失败')
  } finally {
    addTrackSubmitting.value = false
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
.add-track-toolbar { display: flex; gap: 10px; margin-bottom: 12px; }
.add-track-list-wrap { max-height: 320px; overflow: hidden; display: flex; flex-direction: column; }
.add-track-list { overflow-y: auto; padding: 4px 0; min-height: 120px; }
.add-track-item { padding: 8px 12px; border-bottom: 1px solid #ebeef5; }
.add-track-item:hover { background: #f5f7fa; }
.add-track-label { font-size: 13px; color: #303133; }
.add-track-empty { padding: 24px; text-align: center; color: #909399; font-size: 13px; }
</style>
