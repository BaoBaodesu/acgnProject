<template>
  <div class="music-manage">
    <h3 class="music-title">歌单管理</h3>

    <el-tabs v-model="activeScope" class="scope-tabs" @tab-change="handleScopeChange">
      <el-tab-pane
          v-for="tab in playlistScopeTabs"
          :key="tab.value"
          :label="tab.label"
          :name="tab.value"
      />
    </el-tabs>

    <div class="toolbar">
      <el-input
          v-model="playlistKeyword"
          placeholder="搜索歌单名称"
          clearable
          class="toolbar-input"
          @keyup.enter="fetchPlaylists"
      />
      <el-input
          v-model="ownerKeyword"
          placeholder="搜索归属用户"
          clearable
          class="toolbar-input"
          @keyup.enter="fetchPlaylists"
      />
      <el-input
          v-model="ownerId"
          placeholder="用户ID"
          clearable
          class="toolbar-input"
          @keyup.enter="fetchPlaylists"
      />
      <el-select v-model="playlistTypeFilter" placeholder="歌单类型" clearable class="toolbar-select">
        <el-option
            v-for="option in playlistTypeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
        />
      </el-select>
      <el-button type="primary" @click="fetchPlaylists">查询</el-button>
      <el-button @click="resetPlaylistFilters">重置</el-button>
      <el-button v-if="!isUserScope" type="success" @click="openPlaylistDialog()">新增歌单</el-button>
    </div>

    <el-table
        :data="playlistList"
        border
        stripe
        row-key="id"
        v-loading="playlistLoading"
    >
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column label="名称" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.name || row.title || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="歌曲数" width="120">
        <template #default="{ row }">
          {{ resolveTrackCount(row) }}
        </template>
      </el-table-column>
      <el-table-column label="类型" width="120">
        <template #default="{ row }">
          {{ playlistTypeLabelMap[row.type] || '未知' }}
        </template>
      </el-table-column>
      <el-table-column label="归属用户" min-width="180">
        <template #default="{ row }">
          <div>{{ row.ownerName || '-' }}</div>
          <div class="muted">ID: {{ row.ownerId ?? '-' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="描述" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.description || row.summary || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="标签" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ resolveTagText(row) || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="playlistStatusTagType(row.status)">
            {{ playlistStatusLabelMap[row.status] || '未知' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="新发现" width="90" align="center">
        <template #default="{ row }">
          <el-switch
              :model-value="!!row.isFeatured"
              @change="val => toggleFeatured(row, val)"
              size="small"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button v-if="!isUserScope" type="primary" size="small" @click="openPlaylistDialog(row)">编辑</el-button>
          <el-button type="warning" size="small" @click="togglePlaylistStatus(row)">
            {{ row.status === 0 ? '下架' : '上架' }}
          </el-button>
          <el-button type="danger" size="small" @click="handlePlaylistDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
          v-model:current-page="playlistPage"
          v-model:page-size="playlistPageSize"
          layout="prev, pager, next, jumper"
          :total="playlistTotal"
          @current-change="fetchPlaylists"
      />
    </div>

    <el-dialog
        v-model="playlistDialogVisible"
        :title="playlistDialogMode === 'create' ? '新增歌单' : '编辑歌单'"
        width="760px"
        destroy-on-close
    >
      <el-form :model="playlistForm" label-width="110px" class="music-form">
        <div class="form-grid">
          <el-form-item label="名称" class="full">
            <el-input v-model="playlistForm.name" />
          </el-form-item>
          <el-form-item label="封面链接" class="full">
            <CoverUploadCropper
                v-model="playlistCoverModel"
                :pending-file="playlistForm.pendingCoverFile"
                defer-upload
                @update:pending-file="val => playlistForm.pendingCoverFile = val"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="playlistForm.status" placeholder="选择状态" style="width: 100%">
              <el-option
                  v-for="option in playlistStatusOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="推荐到新发现">
            <el-switch v-model="playlistForm.isFeatured" />
          </el-form-item>
          <el-form-item label="标签" class="full">
            <div class="tag-selector">
              <div class="selected-tags" v-if="tagSelectionIds.length">
                <el-tag
                    v-for="tagId in tagSelectionIds"
                    :key="tagId"
                    closable
                    @close="removePlaylistTag(tagId)"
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
          <el-form-item label="绑定歌曲" class="full">
            <el-select
                v-model="playlistForm.trackIds"
                multiple
                filterable
                collapse-tags
                :max-collapse-tags="3"
                placeholder="选择歌曲"
                style="width: calc(100% - 100px)"
            >
              <el-option
                  v-for="track in trackOptions"
                  :key="track.id"
                  :label="track.label"
                  :value="track.id"
              />
            </el-select>
            <el-button class="inline-button" @click="refreshTrackOptions">刷新歌曲</el-button>
          </el-form-item>
          <el-form-item label="描述" class="full">
            <el-input v-model="playlistForm.description" type="textarea" rows="3" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="playlistDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePlaylist">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tagSelectorVisible" title="选择标签" width="480px">
      <div class="tag-dialog-body">
        <el-input
            v-model="tagSearchKeyword"
            placeholder="搜索标签名称"
            size="small"
            clearable
            class="tag-search-input"
            style="margin-bottom: 8px;"
        />
        <el-checkbox-group v-model="tempTagSelectionIds" :max="3" class="tag-checkbox-group">
          <el-checkbox v-for="tag in filteredTagOptions" :key="tag.id" :label="tag.id">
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
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { toAbsoluteUrl } from '@/api/animeApi.js'
import {
  createAdminPlaylist,
  deleteAdminPlaylist,
  fetchAdminPlaylists,
  fetchAdminTracks,
  fetchMusicTags,
  saveAdminPlaylistTracks,
  updateAdminPlaylist,
  uploadMusicCover,
} from '@/api/adminMusicApi'
import CoverUploadCropper from '../music/CoverUploadCropper.vue'

const playlistKeyword = ref('')
const activeScope = ref('all')
const ownerKeyword = ref('')
const ownerId = ref('')
const playlistTypeFilter = ref('')
const playlistList = ref([])
const playlistTotal = ref(0)
const playlistPage = ref(1)
const playlistPageSize = ref(10)
const playlistLoading = ref(false)

const playlistDialogVisible = ref(false)
const playlistDialogMode = ref('create')
const playlistForm = reactive({
  id: null,
  name: '',
  description: '',
  coverUrl: '',
  pendingCoverFile: null,
  tags: [],
  trackIds: [],
  status: 0,
  isFeatured: false,
})

// 标签逻辑（ID与名称转换）
const tagOptions = ref([])
const tagSelectorVisible = ref(false)
const tagSelectionIds = ref([]) // 当前表单选中的ID列表
const tempTagSelectionIds = ref([]) // 弹窗中临时的ID列表
const tagSearchKeyword = ref('')

const trackOptions = ref([])

const playlistStatusOptions = [
  { label: '上架', value: 0 },
  { label: '下架', value: 1 },
]
const playlistStatusLabelMap = { 0: '上架', 1: '下架' }
const playlistScopeTabs = [
  { label: '全部', value: 'all' },
  { label: '系统歌单', value: 'system' },
  { label: '用户歌单', value: 'user' },
]
const playlistTypeOptions = [
  { label: '官方推荐', value: 0 },
  { label: '用户创建', value: 1 },
  { label: '专题精选', value: 2 },
]
const playlistTypeLabelMap = {
  0: '官方推荐',
  1: '用户创建',
  2: '专题精选',
}
const isUserScope = computed(() => activeScope.value === 'user')

const filteredTagOptions = computed(() => {
  const kw = tagSearchKeyword.value.trim().toLowerCase()
  if (!kw) return tagOptions.value
  return tagOptions.value.filter(tag => (tag.name || '').toLowerCase().includes(kw))
})

const playlistCoverModel = computed({
  get: () => {
    if (!playlistForm.coverUrl) return ''
    if (playlistForm.coverUrl.startsWith('blob:') || playlistForm.coverUrl.startsWith('data:')) return playlistForm.coverUrl
    return toAbsoluteUrl(playlistForm.coverUrl)
  },
  set: (value) => { playlistForm.coverUrl = value },
})

onMounted(() => {
  fetchPlaylists()
  fetchTagOptions()
  refreshTrackOptions()
})

function playlistStatusTagType(status) {
  return status === 1 ? 'warning' : 'success'
}
function resolveTrackCount(row) {
  if (typeof row.trackCount === 'number') return row.trackCount
  if (Array.isArray(row.trackIds)) return row.trackIds.length
  return 0
}
const parseTags = (value) => {
  if (Array.isArray(value)) return value.map(item => String(item).trim()).filter(Boolean)
  if (typeof value !== 'string') return []
  return value.split(/[\\/|,，;；、]/).map(item => item.trim()).filter(Boolean)
}
const resolveTagText = (row) => {
  const list = parseTags(row?.tags || row?.tagNames || row?.tagText)
  return list.join('、')
}
function getTagName(id) {
  const t = tagOptions.value.find(o => o.id === id)
  return t ? t.name : id
}

// 标签相关：将名称转换为 ID 列表
function syncTagsToIds(tagNames) {
  const ids = []
  const names = parseTags(tagNames)
  names.forEach(name => {
    const t = tagOptions.value.find(o => o.name === name)
    if (t) ids.push(t.id)
  })
  tagSelectionIds.value = ids
}
// 标签相关：将 ID 列表转回名称数组
function syncIdsToTags() {
  const names = []
  tagSelectionIds.value.forEach(id => {
    const t = tagOptions.value.find(o => o.id === id)
    if (t) names.push(t.name)
  })
  playlistForm.tags = names
}

async function fetchPlaylists() {
  playlistLoading.value = true
  try {
    const { items, total } = await fetchAdminPlaylists({
      page: playlistPage.value,
      pageSize: playlistPageSize.value,
      keyword: playlistKeyword.value || undefined,
      scope: activeScope.value === 'all' ? undefined : activeScope.value,
      ownerKeyword: ownerKeyword.value || undefined,
      ownerId: ownerId.value ? ownerId.value : undefined,
      type: playlistTypeFilter.value !== '' ? playlistTypeFilter.value : undefined,
    })
    const safeItems = Array.isArray(items) ? items : []
    const safeTotal = Number(total ?? safeItems.length)
    playlistList.value = safeItems
    playlistTotal.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : safeItems.length
  } catch (err) { ElMessage.error('获取列表失败') }
  finally { playlistLoading.value = false }
}
function resetPlaylistFilters() {
  playlistKeyword.value = ''
  ownerKeyword.value = ''
  ownerId.value = ''
  playlistTypeFilter.value = ''
  activeScope.value = 'all'
  playlistPage.value = 1
  fetchPlaylists()
}
function handleScopeChange() {
  playlistPage.value = 1
  fetchPlaylists()
}

async function fetchTagOptions() {
  try { tagOptions.value = await fetchMusicTags() || [] } catch (e) {}
}

async function refreshTrackOptions() {
  try {
    const { items } = await fetchAdminTracks({ page: 1, pageSize: 200 })
    trackOptions.value = items.map(item => ({
      id: String(item.id),
      label: `${item.title || '未命名'}${item.artistName ? ' - ' + item.artistName : ''}`,
    }))
  } catch (e) {}
}

function openPlaylistDialog(row) {
  if (row) {
    playlistDialogMode.value = 'edit'
    Object.assign(playlistForm, {
      id: String(row.id),
      name: row.name || row.title || '',
      description: row.description || row.summary || '',
      coverUrl: row.coverUrl || row.cover || '',
      pendingCoverFile: null,
      tags: parseTags(row.tags),
      trackIds: Array.isArray(row.trackIds) ? row.trackIds.map(id => String(id)) : [],
      status: row.status ?? 0,
      isFeatured: !!row.isFeatured,
    })
    syncTagsToIds(row.tags)
  } else {
    playlistDialogMode.value = 'create'
    Object.assign(playlistForm, {
      id: null,
      name: '',
      description: '',
      coverUrl: '',
      pendingCoverFile: null,
      tags: [],
      trackIds: [],
      status: 0,
      isFeatured: false,
    })
    tagSelectionIds.value = []
  }
  playlistDialogVisible.value = true
}

function openTagSelectorDialog() {
  tempTagSelectionIds.value = [...tagSelectionIds.value]
  tagSelectorVisible.value = true
}
function confirmTagSelection() {
  tagSelectionIds.value = [...tempTagSelectionIds.value]
  syncIdsToTags() // 同步回 form.tags
  tagSelectorVisible.value = false
}
function removePlaylistTag(id) {
  tagSelectionIds.value = tagSelectionIds.value.filter(x => x !== id)
  syncIdsToTags()
}

async function savePlaylist() {
  // 封面上传
  let coverUrl = playlistForm.coverUrl
  if (playlistForm.pendingCoverFile) {
    try {
      coverUrl = await uploadMusicCover(playlistForm.pendingCoverFile)
      playlistForm.pendingCoverFile = null
    } catch (e) { return ElMessage.error('封面上传失败') }
  }

  const payload = {
    name: playlistForm.name,
    description: playlistForm.description,
    coverUrl: coverUrl,
    tags: playlistForm.tags,
    trackIds: playlistForm.trackIds,
    status: playlistForm.status,
    isFeatured: playlistForm.isFeatured,
  }
  const tracksPayload = (playlistForm.trackIds || []).map((id, i) => ({ contentId: id, sortOrder: i + 1 }))

  try {
    if (playlistDialogMode.value === 'create') {
      const pid = await createAdminPlaylist(payload)
      await saveAdminPlaylistTracks(pid, tracksPayload)
      ElMessage.success('创建成功')
    } else {
      await updateAdminPlaylist(playlistForm.id, payload)
      await saveAdminPlaylistTracks(playlistForm.id, tracksPayload)
      ElMessage.success('更新成功')
    }
    playlistDialogVisible.value = false
    fetchPlaylists()
  } catch (e) { ElMessage.error(e?.message || '保存失败') }
}

async function handlePlaylistDelete(row) {
  try {
    await ElMessageBox.confirm(`删除歌单「${row.name}」?`, '提示', { type: 'warning' })
    await deleteAdminPlaylist(row.id)
    ElMessage.success('已删除')
    fetchPlaylists()
  } catch (e) {}
}
async function togglePlaylistStatus(row) {
  const next = row.status === 0 ? 1 : 0
  await updateAdminPlaylist(row.id, { status: next })
  ElMessage.success('状态已更新')
  fetchPlaylists()
}
async function toggleFeatured(row, val) {
  try {
    await updateAdminPlaylist(row.id, { isFeatured: val })
    ElMessage.success(val ? '已推荐到新发现' : '已取消推荐')
    fetchPlaylists()
  } catch (e) { ElMessage.error('操作失败') }
}
</script>

<style scoped>
/* 与 MusicTrackManage 共用大部分样式 */
.music-manage { padding: 16px 12px; }
.music-title { font-size: 20px; font-weight: 600; margin-bottom: 12px; }
.scope-tabs { margin-bottom: 12px; }
.toolbar { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; align-items: center; }
.toolbar-input { width: 220px; }
.toolbar-select { width: 160px; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
.music-form { padding-right: 12px; }
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; }
.form-grid .full { grid-column: 1 / -1; }
.muted { color: #909399; font-size: 12px; }
.tag-selector { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; min-height: 32px; border: 1px solid #dcdfe6; border-radius: 4px; padding: 4px 11px; width: 100%; }
.selected-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.selected-tags.empty .placeholder { color: #909399; font-size: 13px; }
.tag-dialog-footer { display: flex; justify-content: space-between; align-items: center; }
.tag-dialog-footer .hint { color: #909399; font-size: 12px; }
.inline-button { margin-left: 12px; }
</style>
