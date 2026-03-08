<template>
  <div class="anime-manage">
    <h3 class="list-title">番剧管理</h3>
    <div class="toolbar">
      <el-input
          v-model="keyword"
          placeholder="搜索番剧名称"
          clearable
          style="width: 220px;"
          @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-select v-model="statusFilter" placeholder="状态" clearable style="width: 140px;" @change="handleSearch">
        <el-option v-for="item in statusOptions" :key="item.value" :value="item.value" :label="item.label" />
      </el-select>
      <el-input v-model="regionFilter" placeholder="地区筛选" clearable style="width: 160px;" @keyup.enter="handleSearch" />
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openCreateDialog">添加番剧</el-button>
    </div>

    <el-table
        :data="tableData"
        v-loading="isLoading"
        style="width: 100%;"
        row-key="id"
    >
      <el-table-column label="番剧信息" min-width="640">
        <template #default="{ row }">
          <div
              class="admin-card-row"
              :class="{ 'is-hover': hoverRowId === row.id }"
              @mouseenter="hoverRowId = row.id"
              @mouseleave="hoverRowId = null"
          >
            <!-- 16:9 封面 -->
            <div class="admin-card-thumb admin-card-thumb-16x9">
              <el-image
                  :src="row.cover"
                  fit="cover"
                  :preview-src-list="row.cover ? [row.cover] : []"
                  :preview-teleported="true"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">无封面</div>
                </template>
              </el-image>
            </div>

            <!-- 信息部分 -->
            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.title">
                  {{ row.title || '未命名番剧' }}
                </div>
                <el-tag size="small" :type="statusTagType(row.status)">
                  {{ animeStatusMap[row.status] || '未知状态' }}
                </el-tag>
              </div>

              <div class="admin-card-meta">
                <span>番剧 ID：{{ row.id }}</span>
              </div>
              <div class="admin-card-meta">
                <span>类型：{{ row.type || '-' }}</span>
                <span>地区：{{ row.region || '-' }}</span>
                <span>总集数：{{ row.totalEpisodes ?? 0 }}</span>
              </div>
              <div class="admin-card-meta">
                <span>首播日期：{{ row.releaseDate || '-' }}</span>
              </div>

              <!-- 操作按钮 -->
              <div
                  class="admin-action-bar"
                  :class="{ 'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id }"
              >
                <div class="admin-action-buttons">
                  <el-button class="admin-action-btn" type="primary" size="small" @click="openEditDialog(row)">
                    编辑信息
                  </el-button>
                  <el-button
                    class="admin-action-btn"
                    type="success"
                    size="small"
                    :loading="shelfUpdatingId === row.id"
                    :disabled="shelfUpdatingId === row.id"
                    v-show="row.status === 0 || row.status === 3"
                    @click="setAnimeShelfStatus(row, 1)"
                  >
                    上架
                  </el-button>
                  <el-button
                    class="admin-action-btn"
                    type="warning"
                    size="small"
                    :loading="shelfUpdatingId === row.id"
                    :disabled="shelfUpdatingId === row.id"
                    v-show="row.status === 1 || row.status === 2"
                    @click="setAnimeShelfStatus(row, 3)"
                  >
                    下架
                  </el-button>
                  <el-button class="admin-action-btn" size="small" @click="openRelationDialog(row)">
                    关联内容
                  </el-button>
                  <el-button class="admin-stats-btn" type="primary" size="small" @click="openStats(row)">
                    查看统计
                  </el-button>
                  <el-button class="admin-delete-btn" size="small" type="danger" @click="deleteAnimeRow(row)">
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
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          layout="prev, pager, next, jumper"
          :total="total"
      />
    </div>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogMode === 'create' ? '添加番剧' : '编辑番剧'"
        width="720px"
        destroy-on-close
        :before-close="handleDialogBeforeClose"
    >
      <el-form :model="form" label-width="110px">
        <div class="form-grid">
          <el-form-item label="展示标题">
            <el-input v-model="form.title" placeholder="用于内容表标题" />
          </el-form-item>
          <el-form-item label="封面" class="full">
            <div class="cover-upload">
              <div
                  class="cover-box"
                  :class="{ 'cover-box-dragover': isDragover }"
                  @click="openCoverCropper"
                  @dragover.prevent="isDragover = true"
                  @dragleave.prevent="isDragover = false"
                  @drop.prevent="onCoverDrop"
              >
                <img v-if="coverPreview" :src="coverPreview" alt="cover" class="cover-preview" />
                <div v-else class="cover-placeholder">
                  <div style="font-size:32px;">+</div>
                  <div style="font-size:12px;color:#909399;margin-top:4px;">点击选择或拖拽图片到此处</div>
                </div>
              </div>
              <div class="cover-actions">
                <el-button size="small" @click.prevent="triggerCoverSelect">选择图片</el-button>
                <el-button size="small" text v-if="coverPreview || form.coverUrl" @click.prevent="clearCover">清除</el-button>
              </div>
              <div class="cover-hint">建议上传16:9图片，点击预览可重新裁剪</div>
              <input
                  ref="coverFileInputRef"
                  type="file"
                  accept="image/*"
                  class="hidden-file"
                  @change="onCoverFileChange"
              />
            </div>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="地区">
            <el-input v-model="form.region" />
          </el-form-item>
          <el-form-item label="中文标题">
            <el-input v-model="form.titleCn" />
          </el-form-item>
          <el-form-item label="日文标题">
            <el-input v-model="form.titleJp" />
          </el-form-item>
          <el-form-item label="英文标题">
            <el-input v-model="form.titleEn" />
          </el-form-item>
          <el-form-item label="番剧类型">
            <el-select v-model="form.type" placeholder="选择番剧类型" style="width: 100%">
              <el-option
                  v-for="item in animeTypeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="总集数">
            <el-input-number v-model="form.totalEpisodes" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="首播日期">
            <el-date-picker
                v-model="form.releaseDate"
                type="date"
                placeholder="选择日期"
                @change="handleDateChange"
            />
          </el-form-item>
          <el-form-item label="更新计划" class="full">
            <div class="schedule-editor">
              <div
                  v-for="(item, index) in form.weeklySchedules"
                  :key="`anime-schedule-${index}`"
                  class="schedule-row"
              >
                <el-select v-model="item.weekday" placeholder="周几" style="width: 100px;">
                  <el-option
                      v-for="opt in weekdayOptions"
                      :key="opt.value"
                      :label="opt.label"
                      :value="opt.value"
                  />
                </el-select>
                <el-time-picker
                    v-model="item.timeOfDay"
                    placeholder="时间"
                    value-format="HH:mm:ss"
                    format="HH:mm"
                    style="width: 120px;"
                />
                <el-switch v-model="item.status" :active-value="1" :inactive-value="0" />
                <el-input v-model="item.remark" placeholder="备注" />
                <el-button text type="danger" @click="removeScheduleRow(index)">移除</el-button>
              </div>
              <el-button size="small" @click="addScheduleRow">添加更新</el-button>
              <div class="schedule-hint">支持配置每周更新日与预计更新时间。</div>
            </div>
          </el-form-item>
          <el-form-item label="导演">
            <el-input v-model="form.director" />
          </el-form-item>
          <el-form-item label="制作">
            <el-input v-model="form.producer" />
          </el-form-item>
          <el-form-item label="动画公司">
            <el-input v-model="form.studio" />
          </el-form-item>
          <el-form-item label="主要角色">
            <el-input v-model="form.mainCharacters" type="textarea" rows="2" />
          </el-form-item>
          <el-form-item label="主要CV">
            <el-input v-model="form.mainCv" type="textarea" rows="2" />
          </el-form-item>
          <el-form-item label="标签">
            <div class="tag-selector">
              <div class="selected-tags" v-if="selectedTags.length">
                <el-tag
                    v-for="tag in selectedTags"
                    :key="tag.id"
                    closable
                    @close="removeSelectedTag(tag.id)"
                >
                  {{ tag.name }}
                </el-tag>
              </div>
              <div class="selected-tags empty" v-else>
                <span class="placeholder">未选择标签</span>
              </div>
              <el-button size="small" @click="openTagSelectorDialog">选择标签</el-button>
            </div>
          </el-form-item>
          <el-form-item label="简介" class="full">
            <el-input v-model="form.summary" type="textarea" rows="4" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="requestDialogClose">取消</el-button>
        <el-button type="primary" @click="saveAnime">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="coverCropperVisible"
        title="裁剪封面"
        width="720px"
        :close-on-click-modal="false"
        @closed="onCoverDialogClosed"
    >
      <div class="cover-dialog-toolbar">
        <el-button @click="triggerCoverSelect">选择图片</el-button>
      </div>
      <div v-if="coverCropperPreviewUrl" class="cover-cropper-wrap">
        <img
            ref="coverCropperImgRef"
            :src="coverCropperPreviewUrl"
            alt="cover-crop"
            class="cover-cropper-img"
            @load="initCoverCropper"
        />
      </div>
      <div v-else class="cover-cropper-placeholder">请选择一张图片进行裁剪</div>
      <template #footer>
        <el-button @click="cancelCoverCrop">取消</el-button>
        <el-button type="primary" @click="confirmCoverCrop">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="tagSelectorVisible"
        title="选择标签"
        width="480px"
        :close-on-click-modal="false"
    >
      <div class="tag-dialog-body">
        <el-input
            v-model="tagSearchKeyword"
            placeholder="搜索标签名称"
            size="small"
            clearable
            class="tag-search-input"
            style="margin-bottom: 8px;"
        />
        <el-skeleton :loading="tagLoading" animated :rows="4">
          <template #default>
            <el-empty description="暂无标签" v-if="!filteredTagOptions.length && !tagLoading" />
            <el-checkbox-group
                v-else
                v-model="tagSelection"
                :max="4"
                class="tag-checkbox-group"
            >
              <el-checkbox
                  v-for="tag in filteredTagOptions"
                  :key="tag.id"
                  :label="tag.id"
              >
                {{ tag.name }}
              </el-checkbox>
            </el-checkbox-group>
          </template>
        </el-skeleton>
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

    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="1"
      :content-title="statsTargetTitle"
    />

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="1"
    />
  </div>
</template>

<script setup>
import { computed, ref, reactive, watch, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAnimeList,
  getAnimeDetail,
  createAnime,
  updateAnime,
  deleteAnimeAdmin,
  getContentMeta,
  uploadCover,
  toAbsoluteUrl,
  getAnimeWeeklySchedule,
  updateAnimeWeeklySchedule,
} from '@/api/animeApi.js'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import { useAdminSettings } from '@/js/adminSettings.js'
import '@/assets/styles/admin-card.css'
import dayjs from 'dayjs'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import { listTags } from '@/api/tag.js'

const keyword = ref('')
const statusFilter = ref()
const regionFilter = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const isLoading = ref(false)

const hoverRowId = ref(null)
const shelfUpdatingId = ref(null)
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)
const { getSettings } = useAdminSettings()
const adminSettings = getSettings()

const animeStatusMap = { 0: '草稿', 1: '上架', 2: '上架', 3: '下架' }

function statusTagType(status) {
  if (status === 1 || status === 2) return 'success'
  if (status === 3) return 'warning'
  return 'info'
}

function openStats(row) {
  statsTargetId.value = row.id
  statsTargetTitle.value = row.title ?? ''
  statsDrawerVisible.value = true
}

function openRelationDialog(row) {
  relationTargetId.value = row.id
  relationDialogVisible.value = true
}

async function setAnimeShelfStatus(row, newStatus) {
  const actionText = newStatus === 1 ? '上架' : '下架'
  try {
    shelfUpdatingId.value = row.id
    const [detail, meta] = await Promise.all([
      getAnimeDetail(row.id),
      getContentMeta(row.id),
    ])
    const base = detail
    const anime = {
      id: row.id,
      titleCn: base?.titleCn ?? '',
      titleJp: base?.titleJp ?? '',
      titleEn: base?.titleEn ?? '',
      region: base?.region ?? '',
      type: base?.type ?? '',
      totalEpisodes: base?.totalEpisodes ?? 0,
      releaseDate: base?.releaseDate ?? null,
    }
    const detailEntity = {
      animeId: row.id,
      summary: base?.summary ?? '',
      director: base?.director ?? '',
      producer: base?.producer ?? '',
      studio: base?.studio ?? '',
      mainCharacters: base?.mainCharacters ?? '',
      mainCv: base?.mainCv ?? '',
    }
    const tagList = detail?.tagObjects ?? meta?.tagObjects ?? []
    const tags = tagList.map(t => ({ id: t.id, name: t.name }))
    const dto = {
      anime,
      detail: detailEntity,
      title: meta?.title ?? base?.title ?? row.title ?? '',
      coverUrl: meta?.raw?.coverUrl ?? meta?.coverUrl ?? '',
      status: newStatus,
      tags,
    }
    await updateAnime(row.id, dto)
    row.status = newStatus
    ElMessage.success(`${actionText}成功`)
  } catch (error) {
    ElMessage.error(error?.message ?? `${actionText}失败`)
  } finally {
    shelfUpdatingId.value = null
  }
}

const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '上架', value: 1 },
  { label: '下架', value: 3 },
]
const animeTypeOptions = [
  { label: 'TV', value: 'TV' },
  { label: 'OVA', value: 'OVA' },
  { label: '剧场版', value: 'MOVIE' },
]
const dialogVisible = ref(false)
const dialogMode = ref('create')
const dialogSnapshot = ref('')
const form = reactive({
  id: null,
  title: '',
  coverUrl: '',
  status: 1,
  region: '',
  titleCn: '',
  titleJp: '',
  titleEn: '',
  type: '',
  totalEpisodes: 0,
  releaseDate: '',
  summary: '',
  director: '',
  producer: '',
  studio: '',
  mainCharacters: '',
  mainCv: '',
  tagIds: [],
  weeklySchedules: [],
})

const coverPreview = ref('')
const coverBlob = ref(null)
let coverObjectUrl = ''
const isDragover = ref(false)

let animeDropObjectUrl = ''
function onCoverDrop(e) {
  isDragover.value = false
  const file = e.dataTransfer?.files?.[0]
  if (!file || !file.type.startsWith('image/')) return
  if (animeDropObjectUrl) URL.revokeObjectURL(animeDropObjectUrl)
  animeDropObjectUrl = URL.createObjectURL(file)
  coverCropperPreviewUrl.value = animeDropObjectUrl
  coverCropperVisible.value = true
}
const tagOptions = ref([])
const tagLoading = ref(false)
const tagSearchKeyword = ref('')
let tagLoaded = false
let tagPromise = null
const tagSelectorVisible = ref(false)
const tagSelection = ref([])
const MAX_ANIME_TAGS = 4

const filteredTagOptions = computed(() => {
  const kw = tagSearchKeyword.value.trim().toLowerCase()
  if (!kw) return tagOptions.value
  return tagOptions.value.filter(tag => (tag.name || '').toLowerCase().includes(kw))
})

const tagMap = computed(() => {
  const map = new Map()
  tagOptions.value.forEach(tag => {
    if (!tag || tag.id == null) return
    map.set(tag.id, { id: tag.id, name: tag.name || '' })
  })
  return map
})

const {
  fileInputRef: coverFileInputRef,
  cropperVisible: coverCropperVisible,
  cropperImgRef: coverCropperImgRef,
  cropperPreviewUrl: coverCropperPreviewUrl,
  triggerSelectFile: triggerCoverSelect,
  onFileChange: onCoverFileChange,
  initCropper: initCoverCropper,
  destroyCropper: destroyCoverCropper,
  cancelCrop: cancelCoverCrop,
  getCroppedBlob: getCoverCroppedBlob,
} = useAvatarCropper({
  mode: 'crop-only',
  aspectRatio: 16 / 9,
  outputWidth: 1280,
  outputHeight: 720,
  toPNG: true,
})

function handleDateChange(val) {
  form.releaseDate = val ? dayjs(val).format("YYYY-MM-DD") : "";
  console.log("提交 releaseDate:", form.releaseDate);
}

const weekdayOptions = [
  { label: '周一', value: 0 },
  { label: '周二', value: 1 },
  { label: '周三', value: 2 },
  { label: '周四', value: 3 },
  { label: '周五', value: 4 },
  { label: '周六', value: 5 },
  { label: '周日', value: 6 },
]

function normalizeWeeklySchedules(items) {
  if (!Array.isArray(items)) return []
  return items.map(item => ({
    weekday: item?.weekday ?? 0,
    timeOfDay: item?.timeOfDay ?? '',
    status: item?.status ?? 1,
    remark: item?.remark ?? '',
  }))
}

function addScheduleRow() {
  form.weeklySchedules = [
    ...(Array.isArray(form.weeklySchedules) ? form.weeklySchedules : []),
    { weekday: 0, timeOfDay: '', status: 1, remark: '' },
  ]
}

function removeScheduleRow(index) {
  if (!Array.isArray(form.weeklySchedules)) return
  form.weeklySchedules = form.weeklySchedules.filter((_, idx) => idx !== index)
}

const buildDialogSnapshot = () => JSON.stringify({
  form: {
    ...form,
    tagIds: Array.isArray(form.tagIds) ? [...form.tagIds] : [],
  },
  coverUrl: form.coverUrl || '',
  coverPreview: coverPreview.value || '',
  hasCoverBlob: !!coverBlob.value,
})

const isDialogDirty = () => dialogVisible.value
    && dialogSnapshot.value
    && buildDialogSnapshot() !== dialogSnapshot.value

const markDialogSnapshot = () => {
  dialogSnapshot.value = buildDialogSnapshot()
}

const handleDialogBeforeClose = (done) => {
  if (!isDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const requestDialogClose = () => {
  if (!isDialogDirty()) {
    dialogVisible.value = false
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        dialogVisible.value = false
      })
      .catch(() => {})
}

async function ensureTagOptions() {
  if (tagLoaded) return tagOptions.value
  if (tagPromise) return tagPromise
  tagPromise = (async () => {
    tagLoading.value = true
    try {
      const res = await listTags()
      const list = Array.isArray(res) ? res : []
      tagOptions.value = list.map(item => ({
        id: item.id,
        name: item.name,
      }))
      tagLoaded = true
    } catch (error) {
      console.error('获取标签列表失败', error)
      ElMessage.error(error?.message || '获取标签列表失败')
    } finally {
      tagLoading.value = false
      tagPromise = null
    }
    return tagOptions.value
  })()
  return tagPromise
}

function mergeTagOptions(list) {
  if (!Array.isArray(list) || !list.length) return
  const existing = new Set(tagOptions.value.map(tag => tag.id))
  const additions = []
  list.forEach(tag => {
    if (!tag || tag.id == null || existing.has(tag.id)) return
    existing.add(tag.id)
    additions.push({
      id: tag.id,
      name: tag.name || '',
    })
  })
  if (additions.length) {
    tagOptions.value = [...tagOptions.value, ...additions]
  }
}

function findTagIdByName(name) {
  if (!name) return null
  const normalized = String(name).trim()
  if (!normalized) return null
  const target = tagOptions.value.find(tag => tag.name === normalized)
  return target ? target.id : null
}

function extractTagIds(...candidates) {
  const ids = []
  const seen = new Set()
  candidates.forEach(list => {
    if (!Array.isArray(list)) return
    list.forEach(item => {
      if (!item) return
      let id = null
      if (typeof item === 'object') {
        id = item.id ?? item.tagId ?? null
        if (id == null && item.name) {
          id = findTagIdByName(item.name)
        }
      } else if (typeof item === 'number') {
        id = item
      } else if (typeof item === 'string') {
        id = findTagIdByName(item)
      }
      if (id == null || seen.has(id)) return
      seen.add(id)
      if (ids.length >= MAX_ANIME_TAGS) return
      ids.push(id)
    })
  })
  return ids
}

function resolveSelectedTags() {
  const result = []
  const seen = new Set()
  const map = tagMap.value
  const values = Array.isArray(form.tagIds) ? form.tagIds : []
  values.forEach(item => {
    let payload
    if (item != null && typeof item === 'object') {
      const id = item.id ?? item.value ?? null
      const name = item.name ?? item.label ?? ''
      payload = id != null ? { id, name } : name ? { id: null, name } : null
    } else {
      const id = item
      const tag = map.get(id)
      if (tag) {
        payload = { id: tag.id, name: tag.name }
      } else if (typeof id === 'string') {
        const matchedId = findTagIdByName(id)
        if (matchedId != null) {
          const matched = map.get(matchedId)
          payload = matched ? { id: matched.id, name: matched.name } : { id: matchedId, name: id }
        } else if (id.trim()) {
          payload = { id: null, name: id }
        }
      }
    }
    if (!payload) return
    const key = `${payload.id ?? 'new'}|${payload.name}`
    if (seen.has(key)) return
    seen.add(key)
    if (result.length >= MAX_ANIME_TAGS) return
    result.push(payload)
  })
  return result
}

const selectedTags = computed(() => resolveSelectedTags())

async function fetchAnimes() {
  isLoading.value = true
  try {
    const { items, total: totalCount } = await getAnimeList({
      page: currentPage.value,
      pageSize: pageSize.value,
      kw: keyword.value || undefined,
      status: statusFilter.value ?? undefined,
      region: regionFilter.value || undefined,
    })
    tableData.value = items
    const safeTotal = Number(totalCount ?? items.length)
    total.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : items.length
  } catch (error) {
    console.error('获取番剧列表失败', error)
    ElMessage.error(error?.message || '获取番剧列表失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchAnimes()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  regionFilter.value = ''
  handleSearch()
}

function openCoverCropper() {
  if (coverPreview.value && !coverCropperPreviewUrl.value) {
    coverCropperPreviewUrl.value = coverPreview.value
  }
  coverCropperVisible.value = true
  if (!coverCropperPreviewUrl.value) {
    triggerCoverSelect()
  }
}

async function confirmCoverCrop() {
  try {
    const blob = await getCoverCroppedBlob()
    if (!blob) {
      ElMessage.error('裁剪失败，请重试')
      return
    }
    coverBlob.value = blob
    if (coverObjectUrl) URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = URL.createObjectURL(blob)
    coverPreview.value = coverObjectUrl
    coverCropperVisible.value = false
  } catch (error) {
    ElMessage.error(error?.message || '裁剪失败，请重试')
  }
}

function setCoverPreview(url) {
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = ''
  }
  coverBlob.value = null
  coverPreview.value = url ? toAbsoluteUrl(url) : ''
}

function clearCover() {
  setCoverPreview('')
  form.coverUrl = ''
}

function resetCoverState() {
  setCoverPreview('')
  coverBlob.value = null
  if (coverCropperPreviewUrl.value) {
    destroyCoverCropper()
  }
}

function onCoverDialogClosed() {
  if (animeDropObjectUrl) {
    URL.revokeObjectURL(animeDropObjectUrl)
    animeDropObjectUrl = ''
  }
  destroyCoverCropper()
}

function sanitizeFileName(name) {
  if (!name) return ''
  return name.replace(/[\\/:*?"<>|]/g, '').replace(/\s+/g, '')
}

async function openCreateDialog() {
  dialogMode.value = 'create'
  Object.assign(form, {
    id: null,
    title: '',
    coverUrl: '',
    status: 1,
    region: '',
    titleCn: '',
    titleJp: '',
    titleEn: '',
    type: 'TV',
    totalEpisodes: 0,
    releaseDate: '',
    summary: '',
    director: '',
    producer: '',
    studio: '',
    mainCharacters: '',
    mainCv: '',
    tagIds: [],
    weeklySchedules: [],
  })
  resetCoverState()
  await ensureTagOptions()
  dialogVisible.value = true
  markDialogSnapshot()
}

async function openEditDialog(row) {
  dialogMode.value = 'edit'
  try {
    await ensureTagOptions()
    const [detail, meta, schedules] = await Promise.all([
      getAnimeDetail(row.id),
      getContentMeta(row.id),
      getAnimeWeeklySchedule(row.id),
    ])
    mergeTagOptions([
      ...(detail?.tagObjects || []),
      ...(meta?.tagObjects || []),
      ...(row?.tagObjects || []),
    ])

    const rawStatus = meta?.raw?.status ?? row.status ?? row.statusCode ?? 1
    Object.assign(form, {
      id: row.id,
      title: detail?.title || meta?.title || '',
      coverUrl: meta?.raw?.coverUrl || meta?.coverUrl || '',
      status: rawStatus === 2 ? 1 : rawStatus,
      region: detail?.region || row.region || '',
      titleCn: detail?.titleCn || row.titleCn || '',
      titleJp: detail?.titleJp || '',
      titleEn: detail?.titleEn || '',
      type: detail?.type || row.type || '',
      totalEpisodes: detail?.totalEpisodes ?? row.totalEpisodes ?? 0,
      releaseDate: detail?.releaseDate || row.releaseDate || '',
      summary: detail?.summary || '',
      director: detail?.director || '',
      producer: detail?.producer || '',
      studio: detail?.studio || '',
      mainCharacters: detail?.mainCharacters || '',
      mainCv: detail?.mainCv || '',
      tagIds: extractTagIds(
          detail?.tagObjects,
          meta?.tagObjects,
          row?.tagObjects,
          Array.isArray(detail?.tags) ? detail.tags : undefined,
      ),
      weeklySchedules: normalizeWeeklySchedules(schedules),
    })
    setCoverPreview(meta?.raw?.coverUrl || meta?.coverUrl || '')
    dialogVisible.value = true
    markDialogSnapshot()
  } catch (error) {
    console.error('加载番剧详情失败', error)
    ElMessage.error(error?.message || '加载详情失败')
  }
}

function removeSelectedTag(tagId) {
  if (tagId == null) return
  const filtered = Array.isArray(form.tagIds)
      ? form.tagIds.filter(id => id !== tagId)
      : []
  form.tagIds = filtered
  if (tagSelectorVisible.value) {
    tagSelection.value = Array.isArray(tagSelection.value)
        ? tagSelection.value.filter(id => id !== tagId)
        : []
  }
}

async function openTagSelectorDialog() {
  await ensureTagOptions()
  tagSelection.value = extractTagIds(form.tagIds)
  tagSelectorVisible.value = true
}

function confirmTagSelection() {
  form.tagIds = Array.isArray(tagSelection.value)
      ? tagSelection.value.slice(0, MAX_ANIME_TAGS)
      : []
  tagSelectorVisible.value = false
}

async function saveAnime() {
  // 1) 组装 anime/detail 对象
  const anime = {
    // Anime 表字段
    titleCn: form.titleCn,
    titleJp: form.titleJp,
    titleEn: form.titleEn,
    region: form.region,
    type: form.type,
    totalEpisodes: form.totalEpisodes,
    // LocalDate 用 YYYY-MM-DD，空值传 null
    releaseDate: form.releaseDate ? dayjs(form.releaseDate).format('YYYY-MM-DD') : null,
    status: form.status,
    // 如果后端 Anime 表没有 cover 字段，这里不要传
  }

  const detail = {
    // AnimeDetail 扩展字段
    summary: form.summary,
    director: form.director,
    producer: form.producer,
    studio: form.studio,
    mainCharacters: form.mainCharacters,
    mainCv: form.mainCv,
  }

  // 2) 外层 content 用的字段
  const dto = {
    anime,
    detail,
    title: form.title || form.titleCn,      // content.title
    coverUrl: form.coverUrl,                // content.coverUrl
    status: form.status                     // content.status
  }

  const selectedTags = resolveSelectedTags()
  if (selectedTags.length) {
    detail.tags = selectedTags.map(tag => tag.name).filter(Boolean).join(',')
    detail.tagList = selectedTags
  } else {
    detail.tags = ''
    detail.tagList = []
  }
  dto.tags = selectedTags

  try {
    if (!dto.title) {
      ElMessage.warning('请填写标题信息')
      return
    }

    // 如有本地裁剪的封面，先上传拿到 URL，再回填 dto.coverUrl（你已有这段逻辑）
    if (coverBlob.value) {
      const blob = coverBlob.value
      const ext = blob.type === 'image/png' ? 'png' : 'jpg'
      const fileNameBase = sanitizeFileName(form.title || form.titleCn || `anime-${form.id || ''}`)
      const file = new File([blob], `${fileNameBase || 'anime-cover'}.${ext}`, { type: blob.type })
      const res = await uploadCover({
        file,
        type: 'anime',
        contentId: form.id || undefined,
        title: dto.title,
      })
      if (res?.code && res.code !== 200) throw new Error(res.message || '封面上传失败')
      const url = res?.data ?? ''
      if (url) {
        form.coverUrl = url
        dto.coverUrl = url
        setCoverPreview(url)
      }
      coverBlob.value = null
    }
    console.log('提交 releaseDate:', form.releaseDate)

    let targetId = form.id
    if (dialogMode.value === 'create') {
      targetId = await createAnime(dto)          // POST /api/anime  { anime, detail, title, coverUrl, status }
      ElMessage.success('添加成功')
    } else {
      // 更新时，很多后端接口仍然要求相同 DTO 结构；如果你的后端是 PUT /api/anime/{id} 也收 DTO，就传 dto
      await updateAnime(form.id, dto) // PUT /api/anime/{id}  { anime, detail, title, coverUrl, status }
      ElMessage.success('更新成功')
    }

    if (targetId) {
      await updateAnimeWeeklySchedule(targetId, form.weeklySchedules)
    }

    dialogVisible.value = false
    fetchAnimes()
  } catch (error) {
    const msg = error?.response?.data?.message || error?.message || '保存番剧失败'
    console.error('保存番剧失败：payload(dto)=', dto, '\nbackend=', error?.response?.data)
    ElMessage.error(msg)
  }
}

async function deleteAnimeRow(row) {
  try {
    await ElMessageBox.confirm(`确定删除番剧【${row.title}】吗？`, '提示', { type: 'warning' })
    await deleteAnimeAdmin(row.id)
    ElMessage.success('删除成功')
    fetchAnimes()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除番剧失败', error)
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

watch(() => form.coverUrl, (val) => {
  if (val && !coverBlob.value) {
    coverPreview.value = toAbsoluteUrl(val)
  }
})

watch([currentPage, pageSize], () => {
  fetchAnimes()
})

watch(dialogVisible, (visible) => {
  if (!visible) {
    coverBlob.value = null
    dialogSnapshot.value = ''
    if (coverObjectUrl) {
      URL.revokeObjectURL(coverObjectUrl)
      coverObjectUrl = ''
    }
  }
})

onBeforeUnmount(() => {
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = ''
  }
})

fetchAnimes()
</script>

<style scoped>
@import '@/assets/styles/admin-action-btn.css';
.anime-manage {
  padding: 10px;
}

.list-title {
  font-size: 20px;
  margin-bottom: 16px;
  font-weight: 600;
}

.toolbar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
}

.form-grid .full {
  grid-column: 1 / -1;
}

.cover-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cover-box {
  position: relative;
  width: 100%;
  padding-top: 56.25%;
  background: #f5f7fa;
  border: 1px dashed #c0c4cc;
  border-radius: 8px;
  cursor: pointer;
  overflow: hidden;
}

.cover-preview {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #c0c4cc;
}

.cover-box-dragover {
  border-color: #409eff;
  background: #ecf5ff;
}

.cover-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cover-hint {
  font-size: 12px;
  color: #909399;
}

.cover-path :deep(.el-input__inner) {
  font-family: monospace;
}

.hidden-file {
  display: none;
}

.cover-dialog-toolbar {
  margin-bottom: 12px;
}

.cover-cropper-wrap {
  width: 100%;
  min-height: 320px;
}

.cover-cropper-img {
  max-width: 100%;
  display: block;
}

.cover-cropper-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 320px;
  color: #909399;
  background: #f5f7fa;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
}

.schedule-editor {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.schedule-row {
  display: grid;
  grid-template-columns: 100px 120px 80px minmax(120px, 1fr) auto;
  gap: 10px;
  align-items: center;
}

.schedule-hint {
  font-size: 12px;
  color: #909399;
}
</style>
