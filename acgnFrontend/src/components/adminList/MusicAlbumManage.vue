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

    <el-table
        :data="albumList"
        border
        stripe
        v-loading="albumLoading"
        style="width: 100%; table-layout: fixed;"
        row-key="id"
    >
      <el-table-column label="专辑信息" min-width="720">
        <template #default="{ row }">
          <div
              class="admin-card-row"
              :class="{ 'is-hover': hoverRowId === row.id }"
              @mouseenter="hoverRowId = row.id"
              @mouseleave="hoverRowId = null"
          >
            <!-- 1:1 封面 -->
            <div class="admin-card-thumb admin-card-thumb-1x1">
              <el-image
                  v-if="resolveAlbumCover(row)"
                  :src="resolveAlbumCover(row)"
                  fit="cover"
                  :preview-src-list="[resolveAlbumCover(row)]"
                  :preview-teleported="true"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">无封面</div>
                </template>
              </el-image>
              <div v-else class="admin-thumb-placeholder">无封面</div>
            </div>

            <!-- 信息区域 -->
            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.title || row.name">
                  {{ row.title || row.name || '未命名专辑' }}
                </div>
                <el-tag :type="albumStatusTagType(row.status)">
                  {{ albumStatusLabelMap[row.status] || '未知' }}
                </el-tag>
              </div>

              <div class="admin-card-meta">
                <span>ID：{{ row.id }}</span>
                <span>艺人：{{ formatArtistNames(row.artistName || row.artist) || '-' }}</span>
                <span>歌曲数：{{ resolveTrackCount(row) }}</span>
                <span v-if="resolveTagText(row)">标签：{{ resolveTagText(row) }}</span>
                <span>
                  新发现：<el-switch
                    :model-value="!!row.isFeatured"
                    @change="val => toggleAlbumFeatured(row, val)"
                    size="small"
                    style="vertical-align: middle;"
                  />
                </span>
              </div>

              <!-- 操作按钮：同 ComicManage 的 hover 显示方式 -->
              <div class="admin-card-action-bar" :class="{ 'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id }">
                <div class="admin-card-action-buttons">
                  <el-button
                      class="admin-card-action-btn"
                      type="primary"
                      size="small"
                      @click="openAlbumDialog(row)"
                  >
                    编辑信息
                  </el-button>

                  <el-button
                      class="admin-card-action-btn"
                      type="primary"
                      size="small"
                      @click="openAlbumTrackDialog(row)"
                  >
                    歌曲管理
                  </el-button>

                  <el-button
                      class="admin-card-action-btn"
                      size="small"
                      @click="openRelationDialog(row)"
                  >
                    关联内容
                  </el-button>

                  <el-button
                      class="admin-card-action-btn"
                      type="primary"
                      size="small"
                      @click="toggleAlbumStatus(row)"
                  >
                    {{ row.status === 1 ? '下架' : '上架' }}
                  </el-button>

                  <el-button
                      class="admin-card-delete-btn"
                      size="small"
                      type="danger"
                      @click="handleAlbumDelete(row)"
                  >
                    删除
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
    </el-table>



    <div class="pagination">
      <span class="pagination-label">Jump to</span>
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
          <el-form-item label="艺人" class="full">
            <ArtistMultiSelect
                v-model="albumForm.artistIds"
                :initial-artists="selectedAlbumArtists"
                @change="onAlbumArtistsChange"
            />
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
          <el-form-item label="推荐到新发现">
            <el-switch v-model="albumForm.isFeatured" />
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
              <div class="selected-tags" v-if="tagSelection.length">
                <el-tag
                    v-for="tagName in tagSelection"
                    :key="tagName"
                    closable
                    @close="removeAlbumTag(tagName)"
                >
                  {{ tagName }}
                </el-tag>
              </div>
              <div class="selected-tags empty" v-else>
                <span class="placeholder">未选择标签</span>
              </div>
              <el-button size="small" @click="openTagSelectorDialog">选择标签</el-button>
            </div>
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
        <el-input
            v-model="tagSearchKeyword"
            placeholder="搜索标签名称"
            size="small"
            clearable
            class="tag-search-input"
            style="margin-bottom: 8px;"
        />
        <el-checkbox-group v-model="tempTagSelection" :max="4" class="tag-checkbox-group">
          <el-checkbox v-for="tag in filteredTagOptions" :key="tag.id" :label="tag.name">
            {{ tag.name }}
          </el-checkbox>
        </el-checkbox-group>
      </div>
      <template #footer>
        <div class="tag-dialog-footer">
          <span class="hint">最多选择 4 个标签</span>
          <div class="actions">
            <el-button @click="tagSelectorVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmTagSelection">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <AlbumTrackManageDialog
        v-model="albumTrackDialogVisible"
        :album-id="albumTrackDialogAlbumId"
        :album-title="albumTrackDialogAlbumTitle"
        @changed="handleAlbumTracksChanged"
    />

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="7"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminSettings } from '@/js/adminSettings.js'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import { toAbsoluteUrl } from '@/api/animeApi.js'
import {
  createAdminAlbum,
  deleteAdminAlbum,
  fetchAdminAlbums,
  fetchFeaturedAlbumsForDiscover,
  fetchMusicTags,
  normalizeCoverUrl,
  updateAdminAlbum,
  uploadMusicCover,
} from '@/api/adminMusicApi'
import CoverUploadCropper from '../music/CoverUploadCropper.vue'
import AlbumTrackManageDialog from '@/components/music/AlbumTrackManageDialog.vue'
import ArtistMultiSelect from '@/components/music/ArtistMultiSelect.vue'

const { getSettings } = useAdminSettings()
const adminSettings = getSettings()

const albumTrackDialogVisible = ref(false)
const albumTrackDialogAlbumId = ref(null)
const albumTrackDialogAlbumTitle = ref('')
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)

function openRelationDialog(row) {
  relationTargetId.value = row?.id != null ? String(row.id) : null
  relationDialogVisible.value = true
}

function openAlbumTrackDialog(row) {
  albumTrackDialogAlbumId.value = row?.id != null ? String(row.id) : null
  albumTrackDialogAlbumTitle.value = row.title || row.name || ''
  albumTrackDialogVisible.value = true
}

const hoverRowId = ref(null)
const albumKeyword = ref('')
const albumList = ref([])
const albumTotal = ref(0)
const albumPage = ref(1)
const albumPageSize = ref(10)
const albumLoading = ref(false)

const albumDialogVisible = ref(false)
const albumDialogMode = ref('create')
const selectedAlbumArtists = ref([])
const albumForm = reactive({
  id: null,
  title: '',
  artistName: '',
  artistIds: [],
  description: '',
  coverUrl: '',
  pendingCoverFile: null,
  tags: [],
  trackIds: [],
  status: 1,
  isFeatured: false,
})

const tagOptions = ref([])
const tagSelectorVisible = ref(false)
const tagSelection = ref([])
const tempTagSelection = ref([])
const tagSearchKeyword = ref('')

const albumStatusOptions = [
  { label: '草稿', value: 0 },
  { label: '上架', value: 1 },
  { label: '下架', value: 2 },
]
const albumStatusLabelMap = { 0: '草稿', 1: '上架', 2: '下架' }

const filteredTagOptions = computed(() => {
  const kw = tagSearchKeyword.value.trim().toLowerCase()
  if (!kw) return tagOptions.value
  return tagOptions.value.filter(tag => (tag.name || '').toLowerCase().includes(kw))
})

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
})

function handleAlbumTracksChanged() {
  fetchAlbums()
}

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

function onAlbumArtistsChange(artists) {
  selectedAlbumArtists.value = Array.isArray(artists) ? artists : []
  albumForm.artistName = selectedAlbumArtists.value.map(item => item.name).filter(Boolean).join(' / ')
}

function syncTagsToSelection(tagNames) {
  tagSelection.value = parseTags(tagNames)
  albumForm.tags = [...tagSelection.value]
}

async function fetchAlbums() {
  albumLoading.value = true
  try {
    const { items, total } = await fetchAdminAlbums({
      pageNo: albumPage.value,
      page: albumPage.value,
      pageSize: albumPageSize.value,
      keyword: albumKeyword.value || undefined,
    })
    const safeItems = Array.isArray(items) ? items : []
    const safeTotal = Number(total ?? safeItems.length)
    albumList.value = safeItems
    albumTotal.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : safeItems.length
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

function openAlbumDialog(row) {
  selectedAlbumArtists.value = []
  if (row) {
    albumDialogMode.value = 'edit'
    const rawArtistIds = Array.isArray(row.artistIds) && row.artistIds.length
      ? row.artistIds.map(id => (id != null ? Number(id) : id)).filter(id => id != null)
      : (row.primaryArtistId != null ? [row.primaryArtistId] : [])
    const artistIds = [...new Set(rawArtistIds)]
    const artistNames = normalizeArtistList(row.artistName || row.artist || '')
    // 使用名称列表还原展示顺序，优先使用真实 ID，数量不够时使用临时 ID 仅用于前端展示
    selectedAlbumArtists.value = artistNames.map((name, index) => {
      const realId = artistIds[index] != null ? artistIds[index] : artistIds[0]
      const displayId = realId != null ? realId : `album-${row.id || 'unknown'}-artist-${index}`
      return {
        id: displayId,
        name,
      }
    })
    Object.assign(albumForm, {
      id: String(row.id),
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artist || ''),
      // 仅向后端提交真实的艺人 ID，避免临时 ID 导致解析失败
      artistIds: artistIds,
      description: row.description || row.summary || '',
      coverUrl: row.coverUrl || row.cover || '',
      pendingCoverFile: null,
      tags: parseTags(row.tags || row.tagNames || row.label),
      status: row.status ?? 1,
      isFeatured: !!row.isFeatured,
    })
    syncTagsToSelection(row.tags || row.label)
  } else {
    albumDialogMode.value = 'create'
    Object.assign(albumForm, {
      id: null,
      title: '',
      artistName: '',
      artistIds: [],
      description: '',
      coverUrl: '',
      pendingCoverFile: null,
      tags: [],
      status: 1,
      isFeatured: false,
    })
    tagSelection.value = []
    const defaultMusicTag = tagOptions.value.find(tag => tag.name === '音乐')
    if (defaultMusicTag) {
      tagSelection.value = [defaultMusicTag.name]
      albumForm.tags = [defaultMusicTag.name]
    }
  }
  albumDialogVisible.value = true
}

function openTagSelectorDialog() {
  tempTagSelection.value = [...tagSelection.value]
  tagSelectorVisible.value = true
}
function confirmTagSelection() {
  tagSelection.value = [...tempTagSelection.value]
  albumForm.tags = [...tagSelection.value]
  tagSelectorVisible.value = false
}
function removeAlbumTag(name) {
  tagSelection.value = tagSelection.value.filter(x => x !== name)
  albumForm.tags = [...tagSelection.value]
}

async function saveAlbum() {
  const trimmedTitle = albumForm.title?.trim()
  if (!trimmedTitle) return ElMessage.warning('请输入专辑标题')

  let coverUrl = albumForm.coverUrl
  if (albumForm.pendingCoverFile) {
    try {
      coverUrl = normalizeCoverUrl(await uploadMusicCover(albumForm.pendingCoverFile))
      if (!coverUrl) {
        return ElMessage.error('封面上传失败：未获取到封面地址')
      }
      albumForm.pendingCoverFile = null
      albumForm.coverUrl = coverUrl
    } catch (e) {
      return ElMessage.error(e?.message || '封面上传失败')
    }
  }

  const payload = {
    title: trimmedTitle,
    artistName: normalizeArtistInput(albumForm.artistName),
    artistIds: albumForm.artistIds,
    description: albumForm.description,
    coverUrl: normalizeCoverUrl(coverUrl),
    label: albumForm.tags?.length ? albumForm.tags.join(',') : '',
    status: albumForm.status,
    isFeatured: albumForm.isFeatured,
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
async function toggleAlbumFeatured(row, val) {
  // 关闭新发现：直接下架当前专辑的推荐标记
  if (!val) {
    try {
      await updateAdminAlbum(row.id, { isFeatured: false })
      ElMessage.success('已取消推荐')
      fetchAlbums()
    } catch (e) {
      ElMessage.error(e?.message || '操作失败')
    }
    return
  }

  try {
    const { items } = await fetchFeaturedAlbumsForDiscover()
    const currentFeatured = Array.isArray(items) ? items : []
    const alreadyFeatured = currentFeatured.some(item => String(item.id) === String(row.id))

    // 已经在新发现中的专辑，再次打开开关时只做一次同步调用
    if (alreadyFeatured) {
      await updateAdminAlbum(row.id, { isFeatured: true })
      ElMessage.success('已推荐到新发现')
      fetchAlbums()
      return
    }

    // 当前新发现专辑不足 2 个，直接加入
    if (currentFeatured.length < 2) {
      await updateAdminAlbum(row.id, { isFeatured: true })
      ElMessage.success('已推荐到新发现')
      fetchAlbums()
      return
    }

    // 已有 2 个新发现专辑，提示是否替换最早的那一个
    const oldAlbum = currentFeatured[0]
    const oldTitle = oldAlbum?.title || oldAlbum?.name || oldAlbum?.id
    const newTitle = row.title || row.name || row.id

    await ElMessageBox.confirm(
      `是否要将「${oldTitle}」从新发现展示中下架，并将「${newTitle}」加入新发现？`,
      '提示',
      { type: 'warning' },
    )

    if (oldAlbum?.id != null) {
      await updateAdminAlbum(oldAlbum.id, { isFeatured: false })
    }
    await updateAdminAlbum(row.id, { isFeatured: true })
    ElMessage.success('已替换新发现专辑')
    fetchAlbums()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
    // 刷新列表以还原开关状态
    fetchAlbums()
  }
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
.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
}
.pagination-label {
  font-size: 13px;
  color: #909399;
}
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
