<template>
  <div class="novel-manage">
    <h3 class="novel-title">轻小说管理</h3>

    <div class="novel-toolbar">
      <el-input v-model="keyword" placeholder="书名/作者关键字" clearable class="novel-input" @keyup.enter="handleSearch" />
      <el-select v-model="statusFilter" placeholder="状态" clearable class="novel-input" @change="handleSearch">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="categoryFilter" placeholder="分类" clearable class="novel-input" @change="handleSearch">
        <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openEditDialog()">添加小说</el-button>
    </div>

    <div class="novel-info-panel" v-loading="isLoading">
      <div class="novel-info-header">小说信息</div>
      <div v-if="tableData.length" class="novel-info-list">
        <div v-for="row in tableData" :key="row.id" class="novel-item">
          <div class="novel-item-cover">
            <el-image :src="row.cover" fit="cover" :preview-src-list="row.cover ? [row.cover] : []" class="novel-item-cover-img">
              <template #error>
                <div class="novel-cover-placeholder">无封面</div>
              </template>
            </el-image>
          </div>

          <div class="novel-item-main">
            <div class="novel-item-title">{{ row.title || '-' }}</div>
            <div class="novel-item-meta">
              <span>小说 ID：{{ row.id ?? '-' }}</span>
              <span class="dot">·</span>
              <span>作者：{{ row.author || '-' }}</span>
            </div>
            <div class="novel-item-meta">
              <span>状态：{{ resolveStatusLabel(row.status) }}</span>
              <span class="dot">·</span>
              <span>总章节：{{ row.totalChapters ?? 0 }}</span>
              <span class="dot">·</span>
              <span>总字数：{{ row.totalWords ?? 0 }}</span>
            </div>
            <div class="novel-item-meta">
              <span>最近更新：{{ row.latestChapter || '-' }}</span>
              <span class="dot">·</span>
              <span>更新时间：{{ formatDate(row.latestUpdateTime) }}</span>
            </div>

            <div class="novel-item-actions admin-action-buttons">
              <el-button class="admin-action-btn" type="primary" @click="openEditDialog(row)">编辑信息</el-button>
              <el-button class="admin-action-btn" type="primary" @click="openChapterDrawer(row)">卷管理</el-button>
              <el-button class="admin-action-btn" @click="openRelationDialog(row)">关联内容</el-button>
              <el-button class="admin-stats-btn" type="primary" @click="openStats(row)">查看统计</el-button>
              <el-button
                class="admin-action-btn"
                type="primary"
                :loading="statusUpdatingId === row.id"
                :disabled="statusUpdatingId === row.id"
                @click="toggleShelfStatus(row)"
              >
                {{ normalizeStatusValue(row.status) === 2 ? '上架' : '下架' }}
              </el-button>
              <el-button class="admin-delete-btn" type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </div>

          <div class="novel-item-right">
            <el-tag :type="statusTagType(row.status)" effect="light">{{ resolveStatusLabel(row.status) }}</el-tag>
          </div>
        </div>
      </div>
      <div v-else class="novel-empty">
        <el-empty description="暂无数据" />
      </div>
    </div>

    <div class="novel-pagination">
      <span class="pagination-label">Jump to</span>
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        layout="prev, pager, next, jumper"
        :total="total"
        @current-change="fetchNovelList"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '添加小说' : '编辑小说'" width="720px" destroy-on-close>
      <el-form :model="novelForm" label-width="100px" class="novel-form">
        <el-form-item label="书名"><el-input v-model="novelForm.title" /></el-form-item>
        <el-form-item label="作者"><el-input v-model="novelForm.author" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="novelForm.categories" multiple filterable allow-create default-first-option>
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <div class="tag-selector">
            <div class="selected-tags" v-if="selectedTagNames.length">
              <el-tag
                  v-for="name in selectedTagNames"
                  :key="name"
                  closable
                  @close="removeNovelTag(name)"
              >
                {{ name }}
              </el-tag>
            </div>
            <div class="selected-tags empty" v-else>
              <span class="placeholder">未选择标签</span>
            </div>
            <el-button size="small" @click="openTagSelectorDialog">选择标签</el-button>
          </div>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="novelForm.status">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面" class="novel-form-full">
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
              <el-button size="small" text v-if="coverPreview || novelForm.coverUrl" @click.prevent="clearCover">清除</el-button>
            </div>
            <div class="cover-hint">建议上传 3:4 竖图，点击预览可重新裁剪</div>
            <input
              ref="coverFileInputRef"
              type="file"
              accept="image/*"
              class="hidden-file"
              @change="onCoverFileChange"
            />
          </div>
        </el-form-item>
        <el-form-item label="更新计划" class="novel-form-full">
          <div class="schedule-editor">
            <div
                v-for="(item, index) in novelForm.weeklySchedules"
                :key="`novel-schedule-${index}`"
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
            <div class="schedule-hint">配置每周更新日与预计更新时间。</div>
          </div>
        </el-form-item>
        <el-form-item label="简介" class="novel-form-full">
          <el-input v-model="novelForm.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveNovelInfo">保存</el-button>
      </template>
    </el-dialog>

    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="4"
      :content-title="statsTargetTitle"
    />

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="4"
    />

    <el-drawer v-model="chapterDrawerVisible" title="卷管理" direction="rtl" size="800px" :destroy-on-close="true">
      <NovelVolumePanel
        v-if="currentNovel?.id"
        :novel-id="toIdString(currentNovel.id)"
        @change="fetchNovelList"
      />
    </el-drawer>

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
                v-model="tempSelectedTagNames"
                :max="3"
                class="tag-checkbox-group"
            >
              <el-checkbox
                  v-for="name in filteredTagOptions"
                  :key="name"
                  :label="name"
              >
                {{ name }}
              </el-checkbox>
            </el-checkbox-group>
          </template>
        </el-skeleton>
      </div>
      <template #footer>
        <div class="tag-dialog-footer">
          <span class="hint">最多选择 3 个标签</span>
          <div class="actions">
            <el-button @click="tagSelectorVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmNovelTagSelection">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteNovel,
  getNovelPageAdmin,
  getNovelWeeklySchedule,
  saveNovel,
  saveNovelWeeklySchedule,
  toAbsoluteUrl,
  updateNovel,
  uploadNovelCover,
} from '@/api/novelApi.js'
import { toIdString } from '@/js/id'
import { listTags } from '@/api/tag.js'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import NovelVolumePanel from '@/components/novel/NovelVolumePanel.vue'

const keyword = ref('')
const statusFilter = ref()
const categoryFilter = ref()
const tableData = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const isLoading = ref(false)
const statusUpdatingId = ref(null)
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)

const statusOptions = [
  { label: '连载', value: 0 },
  { label: '完结', value: 1 },
  { label: '下架', value: 2 },
]
const statusMap = { 0: '连载', 1: '完结', 2: '下架' }
const categoryOptions = [
  { label: '奇幻', value: '奇幻' },
  { label: '校园', value: '校园' },
  { label: '恋爱', value: '恋爱' },
  { label: '悬疑', value: '悬疑' },
  { label: '其他', value: '其他' },
]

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
  novelForm.weeklySchedules = [
    ...(Array.isArray(novelForm.weeklySchedules) ? novelForm.weeklySchedules : []),
    { weekday: 0, timeOfDay: '', status: 1, remark: '' },
  ]
}

function removeScheduleRow(index) {
  if (!Array.isArray(novelForm.weeklySchedules)) return
  novelForm.weeklySchedules = novelForm.weeklySchedules.filter((_, idx) => idx !== index)
}

const tagOptions = ref([])
const tagLoading = ref(false)
const selectedTagNames = ref([])
const tempSelectedTagNames = ref([])
const tagSelectorVisible = ref(false)
const tagSearchKeyword = ref('')

const dialogVisible = ref(false)
const dialogMode = ref('create')
const coverBlob = ref(null)
let coverObjectUrl = ''
const isDragover = ref(false)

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
  aspectRatio: 3 / 4,
  outputWidth: 600,
  outputHeight: 800,
  toPNG: true,
})

const coverPreview = ref('')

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
  novelForm.coverUrl = ''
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

let novelDropObjectUrl = ''
function onCoverDrop(e) {
  isDragover.value = false
  const file = e.dataTransfer?.files?.[0]
  if (!file || !file.type.startsWith('image/')) return
  if (novelDropObjectUrl) URL.revokeObjectURL(novelDropObjectUrl)
  novelDropObjectUrl = URL.createObjectURL(file)
  coverCropperPreviewUrl.value = novelDropObjectUrl
  coverCropperVisible.value = true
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

function onCoverDialogClosed() {
  if (novelDropObjectUrl) {
    URL.revokeObjectURL(novelDropObjectUrl)
    novelDropObjectUrl = ''
  }
  destroyCoverCropper()
}

function resetCoverState() {
  setCoverPreview('')
  coverBlob.value = null
  if (coverCropperPreviewUrl.value) {
    destroyCoverCropper()
  }
}

const novelForm = reactive({
  id: null,
  title: '',
  author: '',
  categories: [],
  tags: [],
  status: 0,
  description: '',
  coverUrl: '',
  weeklySchedules: [],
})

function normalizeStatusValue(status) {
  if (status === null || status === undefined || status === '') return 0
  const n = Number(status)
  return Number.isNaN(n) ? 0 : n
}

function resolveStatusLabel(status) {
  return statusMap[normalizeStatusValue(status)] || '未知'
}

function statusTagType(status) {
  const normalized = normalizeStatusValue(status)
  if (normalized === 0) return 'success'
  if (normalized === 1) return 'info'
  if (normalized === 2) return 'warning'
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
function formatDate(val) {
  if (!val) return '-'
  const date = new Date(val)
  if (Number.isNaN(date.getTime())) return String(val)
  return date.toLocaleString()
}

async function fetchTagOptions() {
  tagLoading.value = true
  try {
    const tags = await listTags('novel')
    tagOptions.value = Array.from(
        new Set(
            (Array.isArray(tags) ? tags : [])
                .map((x) => {
                  if (!x) return ''
                  if (typeof x === 'string') return x.trim()
                  if (typeof x === 'object') return String(x.name || x.tagName || '').trim()
                  return String(x || '').trim()
                })
                .filter(Boolean)
        )
    )
  } catch (error) {
    console.error('获取标签失败', error)
  } finally {
    tagLoading.value = false
  }
}

const filteredTagOptions = computed(() => {
  const kw = tagSearchKeyword.value.trim().toLowerCase()
  if (!kw) return tagOptions.value
  return tagOptions.value.filter(name => String(name).toLowerCase().includes(kw))
})

async function fetchNovelList() {
  isLoading.value = true
  try {
    const { items, total: t } = await getNovelPageAdmin({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value,
      status: statusFilter.value,
      category: categoryFilter.value,
    })
    tableData.value = (items || []).map(item => ({
      ...item,
      cover: toAbsoluteUrl(item.coverUrl || item.cover),
    }))
    const safeTotal = Number(t ?? items?.length ?? 0)
    total.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : (items?.length || 0)
    // #region agent log
    fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Debug-Session-Id': '835301',
      },
      body: JSON.stringify({
        sessionId: '835301',
        runId: 'pre-fix',
        hypothesisId: 'H1',
        location: 'NovelManage.vue:244',
        message: 'fetchNovelList success',
        data: {
          params: {
            page: currentPage.value,
            pageSize: pageSize.value,
            keyword: keyword.value,
            status: statusFilter.value,
            category: categoryFilter.value,
          },
          total: total.value,
          itemsLength: (items || []).length,
        },
        timestamp: Date.now(),
      }),
    }).catch(() => {})
    // #endregion
  } catch (error) {
    console.error('获取小说列表失败', error)
    ElMessage.error(error?.message || '获取小说列表失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchNovelList()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  categoryFilter.value = undefined
  handleSearch()
}

async function openEditDialog(row) {
  if (row) {
    dialogMode.value = 'edit'
    let schedules = []
    try {
      schedules = await getNovelWeeklySchedule(row.id)
    } catch (e) {
      console.warn('获取更新计划失败', e)
    }
    Object.assign(novelForm, {
      id: row.id,
      title: row.title || '',
      author: row.author || '',
      categories: Array.isArray(row.categories) ? row.categories : [],
      tags: Array.isArray(row.tags) ? row.tags : [],
      status: normalizeStatusValue(row.status),
      description: row.description || row.raw?.description || '',
      coverUrl: row.coverUrl || '',
      weeklySchedules: normalizeWeeklySchedules(schedules),
    })
    setCoverPreview(row.coverUrl || row.cover || '')
  } else {
    dialogMode.value = 'create'
    Object.assign(novelForm, {
      id: null,
      title: '',
      author: '',
      categories: [],
      tags: [],
      status: 0,
      description: '',
      coverUrl: '',
      weeklySchedules: [],
    })
    resetCoverState()
  }
  dialogVisible.value = true
  selectedTagNames.value = Array.isArray(novelForm.tags) ? novelForm.tags.slice(0, 3) : []
}

async function saveNovelInfo() {
  if (!novelForm.title) {
    ElMessage.warning('请填写书名')
    return
  }
  try {
    let targetId = novelForm.id
    const payload = {
      title: novelForm.title,
      author: novelForm.author,
      categories: novelForm.categories,
      tags: selectedTagNames.value.slice(0, 3),
      status: normalizeStatusValue(novelForm.status),
      description: novelForm.description,
      coverUrl: novelForm.coverUrl,
    }

    if (dialogMode.value === 'create') {
      const res = await saveNovel(payload)
      targetId = res?.data?.id ?? res?.data ?? res
      if (!targetId) throw new Error('创建小说失败：未返回小说ID')
      ElMessage.success('添加成功')
      // #region agent log
      fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Debug-Session-Id': '835301',
        },
        body: JSON.stringify({
          sessionId: '835301',
          runId: 'pre-fix',
          hypothesisId: 'H2',
          location: 'NovelManage.vue:332',
          message: 'saveNovel create success',
          data: {
            payload,
            targetId,
          },
          timestamp: Date.now(),
        }),
      }).catch(() => {})
      // #endregion
    } else {
      const res = await updateNovel(novelForm.id, payload)
      if (res?.data === false) throw new Error('更新失败：未写入数据')
      ElMessage.success('更新成功')
      // #region agent log
      fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Debug-Session-Id': '835301',
        },
        body: JSON.stringify({
          sessionId: '835301',
          runId: 'pre-fix',
          hypothesisId: 'H3',
          location: 'NovelManage.vue:338',
          message: 'saveNovel update success',
          data: {
            id: novelForm.id,
            payload,
          },
          timestamp: Date.now(),
        }),
      }).catch(() => {})
      // #endregion
    }

    if (coverBlob.value && targetId) {
      const blob = coverBlob.value
      const ext = blob.type === 'image/png' ? 'png' : 'jpg'
      const fileNameBase = (novelForm.title || '').replace(/[\\/:*?"<>|]/g, '').replace(/\s+/g, '') || `novel-${targetId}`
      const file = new File([blob], `${fileNameBase}.${ext}`, { type: blob.type })
      const coverRes = await uploadNovelCover(targetId, file)
      if (coverRes?.code !== 200 && !coverRes?.data) {
        throw new Error(coverRes?.message || '封面上传失败')
      }
      coverBlob.value = null
    }

    const scheduleItems = normalizeWeeklySchedules(novelForm.weeklySchedules).map((item) => ({
      weekday: item.weekday,
      timeOfDay: item.timeOfDay && String(item.timeOfDay).trim() !== '' ? item.timeOfDay : null,
      status: item.status,
      remark: item.remark ?? '',
    }))
    await saveNovelWeeklySchedule(targetId, { items: scheduleItems })
    dialogVisible.value = false
    fetchNovelList()
  } catch (error) {
    console.error('保存小说失败', error)
    // #region agent log
    fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Debug-Session-Id': '835301',
      },
      body: JSON.stringify({
        sessionId: '835301',
        runId: 'pre-fix',
        hypothesisId: 'H4',
        location: 'NovelManage.vue:353',
        message: 'saveNovel error',
        data: {
          dialogMode: dialogMode.value,
          formId: novelForm.id,
          errorMessage: error?.message || String(error),
        },
        timestamp: Date.now(),
      }),
    }).catch(() => {})
    // #endregion
    ElMessage.error(error?.message || '保存失败')
  }
}

function openTagSelectorDialog() {
  tempSelectedTagNames.value = [...selectedTagNames.value]
  tagSelectorVisible.value = true
}

function confirmNovelTagSelection() {
  selectedTagNames.value = tempSelectedTagNames.value.slice(0, 3)
  novelForm.tags = [...selectedTagNames.value]
  tagSelectorVisible.value = false
}

function removeNovelTag(name) {
  selectedTagNames.value = selectedTagNames.value.filter(t => t !== name)
  novelForm.tags = [...selectedTagNames.value]
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？此操作会同步删除文件与记录。`, '提示', { type: 'warning' })
    const res = await deleteNovel(row.id)
    if (res?.code === 200) {
      ElMessage.success('删除成功')
      fetchNovelList()
      // #region agent log
      fetch('http://127.0.0.1:7453/ingest/8f0bc176-cf04-4f80-a8fa-8c6115be3b69', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Debug-Session-Id': '835301',
        },
        body: JSON.stringify({
          sessionId: '835301',
          runId: 'pre-fix',
          hypothesisId: 'H5',
          location: 'NovelManage.vue:363',
          message: 'deleteNovel success',
          data: {
            id: row.id,
            code: res?.code,
          },
          timestamp: Date.now(),
        }),
      }).catch(() => {})
      // #endregion
      return
    }
    ElMessage.error(res?.message || '删除失败')
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error?.message || '删除失败')
  }
}

async function toggleShelfStatus(row) {
  const currentStatus = normalizeStatusValue(row?.status)
  const nextStatus = currentStatus === 2 ? 0 : 2
  const actionText = nextStatus === 2 ? '下架' : '上架'
  try {
    statusUpdatingId.value = row.id
    const res = await updateNovel(row.id, { status: nextStatus })
    if (res?.data === false) throw new Error(`${actionText}失败`)
    row.status = nextStatus
    ElMessage.success(`${actionText}成功`)
  } catch (error) {
    ElMessage.error(error?.message || `${actionText}失败`)
  } finally {
    statusUpdatingId.value = null
  }
}

const chapterDrawerVisible = ref(false)
const currentNovel = ref(null)

function openChapterDrawer(row) {
  currentNovel.value = row
  chapterDrawerVisible.value = true
}

watch(() => novelForm.coverUrl, (val) => {
  if (val && !coverBlob.value) {
    coverPreview.value = toAbsoluteUrl(val)
  }
})

watch(dialogVisible, (visible) => {
  if (!visible) {
    coverBlob.value = null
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

onMounted(() => {
  fetchNovelList()
  fetchTagOptions()
})
</script>

<style scoped>
@import '@/assets/styles/admin-action-btn.css';
.novel-manage { min-height: 100vh; padding: 16px 24px; background: #fff; }
.novel-title { font-size: 22px; font-weight: 700; margin: 0 0 14px; color: #1f2d3d; }
.novel-toolbar { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 12px; }
.novel-input { width: 220px; }
.novel-info-panel { background: #fff; border: 1px solid #ebeef5; border-radius: 4px; overflow: hidden; }
.novel-info-header { padding: 10px 14px; font-size: 14px; color: #303133; border-bottom: 1px solid #ebeef5; background: #fff; }
.novel-info-list { padding: 14px; }
.novel-item { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; padding: 14px; border: 1px solid #ebeef5; border-radius: 4px; background: #fff; }
.novel-item + .novel-item { margin-top: 14px; }
.novel-item-cover { width: 120px; flex: 0 0 120px; }
.novel-item-cover-img { width: 120px; height: 160px; border-radius: 6px; overflow: hidden; background: #f2f2f2; }
.novel-item-cover-img :deep(img), .novel-item-cover-img :deep(.el-image__inner) { width: 100%; height: 100%; object-fit: cover; }
.novel-cover-placeholder { width: 120px; height: 160px; display: flex; align-items: center; justify-content: center; color: #999; font-size: 12px; background: #f2f2f2; border-radius: 6px; }
.novel-item-main { flex: 1; min-width: 0; }
.novel-item-title { font-size: 18px; font-weight: 700; color: #303133; margin-bottom: 6px; }
.novel-item-meta { font-size: 13px; color: #606266; line-height: 22px; display: flex; flex-wrap: wrap; gap: 6px; min-width: 0; }
.dot { color: #c0c4cc; }
.novel-item-actions { margin-top: 10px; display: flex; gap: 10px; flex-wrap: wrap; }
.novel-item-right { flex: 0 0 auto; padding-top: 2px; }
.novel-empty { padding: 28px 0; }
.novel-pagination {
  margin-top: 12px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
}
.pagination-label {
  font-size: 13px;
  color: #909399;
}
.novel-form { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px 16px; }
.novel-form .el-form-item { margin-bottom: 12px; }
.novel-form-full { grid-column: span 2; }
.cover-upload { display: flex; flex-direction: column; gap: 8px; }
.cover-box {
  position: relative;
  width: 100%;
  max-width: 320px;
  padding-top: 133.33%;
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
.cover-box-dragover { border-color: #409eff; background: #ecf5ff; }
.cover-actions { display: flex; align-items: center; gap: 12px; }
.cover-hint { font-size: 12px; color: #909399; }
.hidden-file { display: none; }
.cover-dialog-toolbar { margin-bottom: 12px; }
.cover-cropper-wrap { width: 100%; min-height: 320px; }
.cover-cropper-img { max-width: 100%; display: block; }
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
.drawer-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.drawer-actions { display: flex; gap: 8px; }
.upload-icon { font-size: 32px; color: #409eff; }
.pg { margin-top: 8px; }
.upload-status-text { margin-top: 6px; font-size: 12px; color: #909399; }
.tag-selector { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; min-height: 32px; border: 1px solid #dcdfe6; border-radius: 4px; padding: 4px 11px; width: 100%; }
.selected-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.selected-tags.empty .placeholder { color: #909399; font-size: 13px; }
.tag-dialog-body { min-height: 120px; }
.tag-checkbox-group { display: flex; flex-wrap: wrap; gap: 8px 12px; }
.tag-dialog-footer { display: flex; justify-content: space-between; align-items: center; }
.tag-dialog-footer .hint { font-size: 12px; color: #909399; }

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
