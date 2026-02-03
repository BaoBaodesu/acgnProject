<template>
  <div class="music-manage">
    <h3 class="music-title">专辑管理</h3>
    <div class="toolbar">
      <el-input
          v-model="albumKeyword"
          placeholder="搜索专辑名称"
          clearable
          class="toolbar-input"
          @keyup.enter="fetchAlbums"
      />
      <el-button type="primary" @click="fetchAlbums">查询</el-button>
      <el-button @click="resetAlbumFilters">重置</el-button>
      <el-button type="success" @click="openAlbumDialog()">新增专辑</el-button>
    </div>

    <el-table :data="albumList" border stripe v-loading="albumLoading">
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column label="封面" width="110" align="center">
        <template #default="{ row }">
          <el-image
              v-if="resolveAlbumCover(row)"
              :src="resolveAlbumCover(row)"
              fit="cover"
              style="width: 72px; height: 72px; border-radius: 6px"
              :preview-src-list="[resolveAlbumCover(row)]"
              :preview-teleported="true"
          />
          <div v-else class="thumb-placeholder">暂无</div>
        </template>
      </el-table-column>
      <el-table-column label="名称" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.name || row.title || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="艺人" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ formatArtistNames(row.artistName || row.artist) || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="歌曲数" width="120">
        <template #default="{ row }">
          {{ resolveTrackCount(row) }}
        </template>
      </el-table-column>
      <el-table-column label="标签" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ resolveTagText(row) || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="albumStatusTagType(row.status)">
            {{ albumStatusLabelMap[row.status] || '未知' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="openAlbumDialog(row)">编辑</el-button>
          <el-button type="warning" size="small" @click="toggleAlbumStatus(row)">
            {{ row.status === 1 ? '下架' : '上架' }}
          </el-button>
          <el-button type="danger" size="small" @click="handleAlbumDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
          v-model:current-page="albumPage"
          v-model:page-size="albumPageSize"
          layout="prev, pager, next, jumper"
          :total="albumTotal"
          @current-change="fetchAlbums"
      />
    </div>

    <el-dialog
        v-model="albumDialogVisible"
        :title="albumDialogMode === 'create' ? '新增专辑' : '编辑专辑'"
        width="760px"
        destroy-on-close
    >
      <el-form :model="albumForm" label-width="110px" class="music-form">
        <div class="form-grid">
          <el-form-item label="标题" class="full">
            <el-input v-model="albumForm.title" />
          </el-form-item>
          <el-form-item label="艺人">
            <el-input v-model="albumForm.artistName" placeholder="多个艺人用 / 隔开" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="albumForm.status" placeholder="选择状态" style="width: 100%">
              <el-option
                  v-for="option in albumStatusOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="封面链接" class="full">
            <CoverUploadCropper
                v-model="albumCoverModel"
                :pending-file="albumForm.pendingCoverFile"
                defer-upload
                @update:pending-file="val => albumForm.pendingCoverFile = val"
            />
          </el-form-item>
          <el-form-item label="标签" class="full">
            <div class="tag-selector">
              <div class="selected-tags" v-if="tagSelectionIds.length">
                <el-tag
                    v-for="tagId in tagSelectionIds"
                    :key="tagId"
                    closable
                    @close="removeAlbumTag(tagId)"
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
                v-model="albumForm.trackIds"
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
            <el-input v-model="albumForm.description" type="textarea" rows="3" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="albumDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAlbum">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tagSelectorVisible" title="选择标签" width="480px">
      <div class="tag-dialog-body">
        <el-checkbox-group v-model="tempTagSelectionIds" :max="3" class="tag-checkbox-group">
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
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { toAbsoluteUrl } from '@/api/animeApi.js'
import {
  createAdminAlbum,
  deleteAdminAlbum,
  fetchAdminAlbums,
  fetchAdminTracks,
  fetchMusicTags,
  normalizeCoverUrl,
  updateAdminAlbum,
  uploadMusicCover,
} from '@/api/adminMusicApi'
import CoverUploadCropper from '../music/CoverUploadCropper.vue'

const albumKeyword = ref('')
const albumList = ref([])
const albumTotal = ref(0)
const albumPage = ref(1)
const albumPageSize = ref(10)
const albumLoading = ref(false)

const albumDialogVisible = ref(false)
const albumDialogMode = ref('create')
const albumForm = reactive({
  id: null,
  title: '',
  artistName: '',
  description: '',
  coverUrl: '',
  pendingCoverFile: null,
  tags: [], // 存储字符串数组
  trackIds: [],
  status: 1,
})

const tagOptions = ref([])
const tagSelectorVisible = ref(false)
const tagSelectionIds = ref([])
const tempTagSelectionIds = ref([])
const trackOptions = ref([])

const albumStatusOptions = [
  { label: '草稿', value: 0 },
  { label: '上架', value: 1 },
  { label: '下架', value: 2 },
]
const albumStatusLabelMap = { 0: '草稿', 1: '上架', 2: '下架' }

const albumCoverModel = computed({
  get: () => {
    if (!albumForm.coverUrl) return ''
    if (albumForm.coverUrl.startsWith('blob:') || albumForm.coverUrl.startsWith('data:')) return albumForm.coverUrl
    return toAbsoluteUrl(albumForm.coverUrl)
  },
  set: (value) => { albumForm.coverUrl = value },
})

onMounted(() => {
  fetchAlbums()
  fetchTagOptions()
  refreshTrackOptions()
})

function albumStatusTagType(status) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  return 'info'
}
const resolveAlbumCover = (row) => toAbsoluteUrl(row?.coverUrl || row?.cover || '')
function resolveTrackCount(row) {
  if (typeof row.trackCount === 'number') return row.trackCount
  if (Array.isArray(row.trackIds)) return row.trackIds.length
  return 0
}
const parseTags = (value) => {
  if (Array.isArray(value)) return value
  if (typeof value !== 'string') return []
  return value.split(/[\\/|,，;；、]/).map(item => item.trim()).filter(Boolean)
}
const resolveTagText = (row) => {
  const list = parseTags(row?.tags || row?.tagNames || row?.label)
  return list.join('、')
}
function getTagName(id) {
  const t = tagOptions.value.find(o => o.id === id)
  return t ? t.name : id
}
const normalizeArtistList = (input) => {
  if (Array.isArray(input)) return input.map(item => String(item).trim()).filter(Boolean)
  if (typeof input !== 'string') return []
  return input.split(/[\\/|,，;；、]/).map(item => item.trim()).filter(Boolean)
}
const formatArtistNames = (input) => {
  const list = normalizeArtistList(input)
  return list.length ? list.join(' / ') : ''
}
const normalizeArtistInput = (value) => {
  const list = normalizeArtistList(value)
  return list.join(' / ')
}

function syncTagsToIds(tagNames) {
  const ids = []
  const names = parseTags(tagNames)
  names.forEach(name => {
    const t = tagOptions.value.find(o => o.name === name)
    if (t) ids.push(t.id)
  })
  tagSelectionIds.value = ids
}
function syncIdsToTags() {
  const names = []
  tagSelectionIds.value.forEach(id => {
    const t = tagOptions.value.find(o => o.id === id)
    if (t) names.push(t.name)
  })
  albumForm.tags = names
}

async function fetchAlbums() {
  albumLoading.value = true
  try {
    const { items, total } = await fetchAdminAlbums({
      page: albumPage.value,
      pageSize: albumPageSize.value,
      keyword: albumKeyword.value || undefined,
    })
    albumList.value = items
    albumTotal.value = total
  } catch (e) {} finally { albumLoading.value = false }
}
function resetAlbumFilters() {
  albumKeyword.value = ''
  albumPage.value = 1
  fetchAlbums()
}
async function fetchTagOptions() {
  try { tagOptions.value = await fetchMusicTags() || [] } catch (e) {}
}
async function refreshTrackOptions() {
  try {
    const { items } = await fetchAdminTracks({ page: 1, pageSize: 200 })
    trackOptions.value = items.map(item => ({
      id: item.id,
      label: `${item.title || '未命名'}${item.artistName ? ' - ' + item.artistName : ''}`,
    }))
  } catch (e) {}
}

function openAlbumDialog(row) {
  if (row) {
    albumDialogMode.value = 'edit'
    Object.assign(albumForm, {
      id: row.id,
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artist || ''),
      description: row.description || row.summary || '',
      coverUrl: row.coverUrl || row.cover || '',
      pendingCoverFile: null,
      tags: parseTags(row.tags || row.tagNames || row.label),
      trackIds: Array.isArray(row.trackIds) ? row.trackIds.slice() : [],
      status: row.status ?? 1,
    })
    syncTagsToIds(row.tags || row.label)
  } else {
    albumDialogMode.value = 'create'
    Object.assign(albumForm, {
      id: null,
      title: '',
      artistName: '',
      description: '',
      coverUrl: '',
      pendingCoverFile: null,
      tags: [],
      trackIds: [],
      status: 1,
    })
    tagSelectionIds.value = []
  }
  albumDialogVisible.value = true
}

function openTagSelectorDialog() {
  tempTagSelectionIds.value = [...tagSelectionIds.value]
  tagSelectorVisible.value = true
}
function confirmTagSelection() {
  tagSelectionIds.value = [...tempTagSelectionIds.value]
  syncIdsToTags()
  tagSelectorVisible.value = false
}
function removeAlbumTag(id) {
  tagSelectionIds.value = tagSelectionIds.value.filter(x => x !== id)
  syncIdsToTags()
}

async function saveAlbum() {
  const trimmedTitle = albumForm.title?.trim()
  if (!trimmedTitle) return ElMessage.warning('请输入专辑标题')

  let coverUrl = albumForm.coverUrl
  if (albumForm.pendingCoverFile) {
    try {
      coverUrl = normalizeCoverUrl(await uploadMusicCover(albumForm.pendingCoverFile))
      albumForm.pendingCoverFile = null
    } catch (e) { return ElMessage.error('封面上传失败') }
  }

  const payload = {
    title: trimmedTitle,
    artistName: normalizeArtistInput(albumForm.artistName),
    description: albumForm.description,
    coverUrl: normalizeCoverUrl(coverUrl),
    label: albumForm.tags?.length ? albumForm.tags.join(',') : '',
    trackIds: albumForm.trackIds,
    status: albumForm.status,
  }

  try {
    if (albumDialogMode.value === 'create') {
      await createAdminAlbum(payload)
      ElMessage.success('创建成功')
    } else {
      await updateAdminAlbum(albumForm.id, payload)
      ElMessage.success('更新成功')
    }
    albumDialogVisible.value = false
    fetchAlbums()
  } catch (e) { ElMessage.error(e?.message || '保存失败') }
}

async function handleAlbumDelete(row) {
  try {
    await ElMessageBox.confirm(`删除专辑「${row.title}」?`, '提示', { type: 'warning' })
    await deleteAdminAlbum(row.id)
    ElMessage.success('已删除')
    fetchAlbums()
  } catch (e) {}
}
async function toggleAlbumStatus(row) {
  const next = row.status === 1 ? 2 : 1
  await updateAdminAlbum(row.id, { status: next })
  ElMessage.success('状态已更新')
  fetchAlbums()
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
.thumb-placeholder { width: 72px; height: 72px; border: 1px dashed #dcdfe6; display: flex; align-items: center; justify-content: center; color: #909399; font-size: 12px; border-radius: 6px; }
.inline-button { margin-left: 12px; }
</style>