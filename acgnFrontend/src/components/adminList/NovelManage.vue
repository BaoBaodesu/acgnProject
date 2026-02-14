<template>
  <div class="novel-manage">
    <div class="novel-container">
      <h3 class="novel-title">轻小说管理</h3>
      <div class="novel-card">
        <div class="novel-toolbar">
          <el-input
              v-model="keyword"
              placeholder="书名/作者关键字"
              clearable
              class="novel-input"
              @keyup.enter="handleSearch"
          />
          <el-select
              v-model="statusFilter"
              placeholder="状态"
              clearable
              class="novel-input"
              @change="handleSearch"
          >
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-select
              v-model="categoryFilter"
              placeholder="分类"
              clearable
              class="novel-input"
              @change="handleSearch"
          >
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
          <el-button type="success" @click="openEditDialog()">添加小说</el-button>
        </div>

        <!-- 信息区：与漫画管理一致的信息卡片列表 -->
        <div class="novel-info-panel" v-loading="isLoading">
          <div class="novel-info-header">小说信息</div>

          <div v-if="tableData.length" class="novel-info-list">
            <div v-for="row in tableData" :key="row.id" class="novel-item">
              <div class="novel-item-cover">
                <el-image
                    :src="row.cover"
                    fit="cover"
                    :preview-src-list="row.cover ? [row.cover] : []"
                    class="novel-item-cover-img"
                >
                  <template #error>
                    <div class="novel-cover-placeholder">无封面</div>
                  </template>
                </el-image>
              </div>

              <div class="novel-item-main">
                <div class="novel-item-title">{{ row.title || '-' }}</div>

                <div class="novel-item-meta">
                  <span>小说 ID：{{ row.id ?? '-' }}</span>
                  <span class="dot">路</span>
                  <span>作者：{{ row.author || '-' }}</span>
                </div>

                <div class="novel-item-meta">
                  <span>状态：{{ resolveStatusLabel(row.status) }}</span>
                  <span class="dot">路</span>
                  <span>总章节：{{ row.totalChapters ?? 0 }}</span>
                  <span class="dot">路</span>
                  <span>总字数：{{ row.totalWords ?? 0 }}</span>
                </div>

                <div class="novel-item-meta">
                  <span>最近更新：{{ row.latestChapter || '-' }}</span>
                  <span class="dot">路</span>
                  <span>更新时间：{{ formatDate(row.latestUpdateTime) }}</span>
                </div>

                <div class="novel-item-actions">
                  <el-button type="primary" @click="openChapterDrawer(row)">章节管理</el-button>
                  <el-button type="primary" plain @click="openEditDialog(row)">编辑信息</el-button>
                  <el-dropdown
                      :disabled="statusUpdatingId === row.id"
                      @command="command => handleStatusCommand(row, command)"
                  >
                    <el-button type="warning" plain :loading="statusUpdatingId === row.id">更改状态</el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item
                            v-for="item in statusOptions"
                            :key="item.value"
                            :command="item.value"
                            :disabled="normalizeStatusValue(row.status) === item.value"
                        >
                          {{ item.label }}
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                  <el-button type="danger" @click="handleDelete(row)">删除</el-button>
                </div>
              </div>

              <div class="novel-item-right">
                <el-tag :type="statusTagType(row.status)" effect="light">
                  {{ resolveStatusLabel(row.status) }}
                </el-tag>
              </div>
            </div>
          </div>

          <div v-else class="novel-empty">
            <el-empty description="暂无数据" />
          </div>
        </div>

        <div class="novel-pagination">
          <el-pagination
              v-model:current-page="currentPage"
              v-model:page-size="pageSize"
              layout="prev, pager, next, jumper"
              :total="total"
              @current-change="fetchNovelList"
          />
        </div>

        <div class="novel-pagination">
          <el-pagination
              v-model:current-page="currentPage"
              v-model:page-size="pageSize"
              layout="prev, pager, next, jumper"
              :total="total"
              @current-change="fetchNovelList"
          />
        </div>
      </div>
    </div>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogMode === 'create' ? '添加小说' : '编辑小说'"
        width="760px"
        destroy-on-close
        :before-close="handleNovelDialogBeforeClose"
    >
      <el-form :model="novelForm" label-width="110px" class="novel-form">
        <el-form-item label="书名">
          <el-input v-model="novelForm.title" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="novelForm.author" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="novelForm.categories" multiple filterable allow-create default-first-option>
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select
              v-model="novelForm.tags"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="输入或选择标签"
          >
            <el-option v-for="tag in tagOptions" :key="tag" :label="tag" :value="tag" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="novelForm.status">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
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
          <el-input v-model="novelForm.description" type="textarea" rows="4" />
        </el-form-item>
        <el-form-item label="封面" class="novel-form-full">
          <div class="novel-cover-upload">
            <div
                class="cover-box"
                :class="{ 'is-dragging': isCoverDragging }"
                @click="openCoverCropper"
                @dragover.prevent="handleCoverDragOver"
                @dragleave.prevent="handleCoverDragLeave"
                @drop.prevent="handleCoverDrop"
            >
              <img v-if="coverPreview" :src="coverPreview" alt="cover" class="cover-preview" />
              <div v-else class="cover-placeholder">点击或拖拽图片上传</div>
            </div>
            <div class="cover-actions">
              <el-button size="small" @click.prevent="triggerCoverSelect">选择图片</el-button>
              <el-button size="small" text v-if="coverPreview" @click.prevent="clearCover">清除</el-button>
            </div>
            <div class="cover-hint">推荐 A5 纵向比例，点击图片可重新裁剪</div>
            <input
                ref="coverFileInputRef"
                type="file"
                accept="image/*"
                class="hidden-file"
                @change="onCoverFileChange"
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestNovelDialogClose">取消</el-button>
        <el-button type="primary" @click="saveNovelInfo">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="coverCropperVisible"
        title="裁剪封面"
        width="760px"
        :close-on-click-modal="false"
        @closed="destroyCoverCropper"
    >
      <div class="cover-dialog-toolbar">
        <el-button @click="triggerCoverSelect">重新选择</el-button>
      </div>
      <div v-if="coverCropperPreviewUrl" class="cover-cropper-wrap">
        <img
            ref="coverCropperImgRef"
            :src="coverCropperPreviewUrl"
            alt="to-crop"
            class="cropper-img"
            @load="initCoverCropper"
        />
      </div>
      <template #footer>
        <el-button @click="cancelCoverCrop">取消</el-button>
        <el-button type="primary" @click="confirmCoverCrop">完成</el-button>
      </template>
    </el-dialog>

    <el-drawer
        v-model="chapterDrawerVisible"
        title="章节管理"
        direction="rtl"
        size="640px"
        :destroy-on-close="true"
    >
      <div class="drawer-header">
        <div class="drawer-title-text">共 {{ chapterList.length }} 章</div>
        <div class="drawer-actions">
          <el-button text type="primary" @click="toggleChapterOrder">
            {{ sortOrder === 'asc' ? '升序' : '降序' }}
          </el-button>
          <el-button type="primary" @click="openChapterDialog()">添加章节</el-button>
          <el-button type="success" @click="openImportDialog">上传小说文件导入章节</el-button>
        </div>
      </div>
      <el-table
          ref="chapterTableRef"
          :data="chapterList"
          height="100%"
          size="small"
          v-loading="chapterLoading"
          class="chapter-table"
      >
        <el-table-column label="序号" width="70">
          <template #default="{ $index }">
            <div class="episode-drag-handle">≡</div>
            {{ $index + 1 }}
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="会员" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.isVip ? 'danger' : 'info'">{{ row.isVip ? 'VIP' : '免费' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="100" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.publishTime ? 'success' : 'info'" size="small">
              {{ row.publishTime ? '已上架' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="150">
          <template #default="{ row }">{{ formatDate(row.publishTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <el-button size="small" @click="openChapterDialog(row)">编辑</el-button>
            <el-button size="small" type="primary" text @click="openContentEditor(row)">内容</el-button>
            <el-button
                size="small"
                :type="row.publishTime ? 'warning' : 'success'"
                @click="toggleChapterPublish(row)"
            >
              {{ row.publishTime ? '下架' : '上架' }}
            </el-button>
            <el-button size="small" type="danger" @click="handleDeleteChapter(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog
        v-model="chapterDialogVisible"
        :title="chapterDialogMode === 'create' ? '添加章节' : '编辑章节'"
        width="520px"
    >
      <el-form :model="chapterForm" label-width="100px">
        <el-form-item label="标题">
          <el-input v-model="chapterForm.title" />
        </el-form-item>
        <el-form-item label="字数">
          <el-input-number v-model="chapterForm.wordCount" :min="0" :step="500" />
        </el-form-item>
        <el-form-item label="VIP 章节">
          <el-switch v-model="chapterForm.isVip" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker
              v-model="chapterForm.publishTime"
              type="datetime"
              placeholder="选择时间"
              value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveChapter">淇濆瓨</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="importDialogVisible"
        title="上传小说文件导入章节"
        width="640px"
    >
      <el-form :model="importForm" label-width="140px">
        <el-form-item label="上传文件">
          <el-upload
              drag
              :auto-upload="false"
              :limit="1"
              accept=".txt,.epub,.zip"
              :file-list="importFileList"
              :on-change="handleImportFileChange"
              :on-remove="handleImportFileRemove"
              :disabled="importSubmitting"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
            <div class="el-upload__tip">支持 .txt / .epub / .zip</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="文件编码">
          <el-select v-model="importForm.encoding" placeholder="UTF-8" :disabled="importSubmitting">
            <el-option label="UTF-8" value="UTF-8" />
            <el-option label="GBK" value="GBK" />
          </el-select>
        </el-form-item>
        <el-form-item label="分章策略">
          <el-select v-model="importForm.strategy" :disabled="importSubmitting">
            <el-option label="自动识别" value="auto" />
            <el-option label="正则分章" value="regex" />
          </el-select>
        </el-form-item>
        <el-form-item label="分章正则" v-if="importForm.strategy === 'regex'">
          <el-input v-model="importForm.regex" placeholder="例如：第(\\d+)章" :disabled="importSubmitting" />
        </el-form-item>
        <el-form-item label="导入模式">
          <el-select v-model="importForm.mode" :disabled="importSubmitting">
            <el-option label="仅追加" value="append" />
            <el-option label="覆盖同编号" value="overwrite" />
            <el-option label="清空后导入" value="reset" />
          </el-select>
        </el-form-item>
        <el-form-item label="起始章节序号">
          <el-input-number v-model="importForm.startIndex" :min="1" :disabled="importSubmitting" />
        </el-form-item>
        <el-form-item label="是否 VIP">
          <el-switch v-model="importForm.isVip" :disabled="importSubmitting" />
        </el-form-item>
        <el-form-item label="上传进度" v-if="importUploadProgress > 0 || importPolling">
          <el-progress
              :percentage="importUploadProgress"
              :status="importProgressStatusType"
              :stroke-width="14"
              class="pg"
          />
          <div class="upload-status-text">{{ importStatusText || '正在上传' }}</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importDialogVisible = false" :disabled="importSubmitting">取消</el-button>
        <el-button type="primary" :loading="importSubmitting" :disabled="importSubmitting" @click="submitImport">
          {{ importPolling ? '后台处理中' : '开始导入' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Sortable from 'sortablejs'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import {
  deleteNovel,
  deleteChapter,
  publishChapter,
  unpublishChapter,
  getNovelChaptersAdmin,
  getNovelPageAdmin,
  getNovelImportTaskStatus,
  reorderChapters,
  saveNovel,
  startNovelImportTask,
  toAbsoluteUrl,
  updateChapter,
  updateNovel,
  uploadNovelCover,
  getNovelWeeklySchedule,
  saveNovelWeeklySchedule,
} from '@/api/novelApi.js'
import { UploadFilled } from '@element-plus/icons-vue'
import { listTags } from '@/api/tag.js'

const keyword = ref('')
const statusFilter = ref()
const categoryFilter = ref()
const tableData = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const isLoading = ref(false)
const tableRef = ref(null)
const statusUpdatingId = ref(null)

const statusOptions = [
  { label: '连载', value: 0 },
  { label: '瀹岀粨', value: 1 },
  { label: '下架', value: 2 },
]
const statusMap = {
  0: '连载',
  1: '瀹岀粨',
  2: '下架',
}
const statusAliasMap = {
  ONGOING: 0,
  FINISHED: 1,
  COMPLETED: 1,
  OFFLINE: 2,
  OFF_SHELF: 2,
}
const categoryOptions = [
  { label: '濂囧够', value: '濂囧够' },
  { label: '校园', value: '校园' },
  { label: '鎭嬬埍', value: '鎭嬬埍' },
  { label: '鎮枒', value: '鎮枒' },
  { label: '鍏朵粬', value: '鍏朵粬' },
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

const dialogVisible = ref(false)
const dialogMode = ref('create')
const dialogSnapshot = ref('')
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

const coverPreview = ref('')
const coverBlob = ref(null)
const isCoverDragging = ref(false)
let coverObjectUrl = ''
const {
  fileInputRef: coverFileInputRef,
  cropperVisible: coverCropperVisible,
  cropperImgRef: coverCropperImgRef,
  cropperPreviewUrl: coverCropperPreviewUrl,
  triggerSelectFile: triggerCoverSelect,
  onFileChange: onCoverFileChange,
  openWithFile: openCoverWithFile,
  initCropper: initCoverCropper,
  destroyCropper: destroyCoverCropper,
  cancelCrop: cancelCoverCrop,
  getCroppedBlob: getCoverCroppedBlob,
} = useAvatarCropper({
  mode: 'crop-only',
  aspectRatio: 148 / 210,
  outputWidth: 1480,
  outputHeight: 2100,
  toPNG: true,
})

function normalizeStatusValue(status) {
  if (status === null || status === undefined || status === '') return 0
  if (typeof status === 'number') return status
  if (typeof status === 'string') {
    const trimmed = status.trim()
    if (!trimmed) return 0
    if (/^-?\d+$/.test(trimmed)) {
      const numeric = Number(trimmed)
      return Number.isNaN(numeric) ? 0 : numeric
    }
    return statusAliasMap[trimmed.toUpperCase()] ?? 0
  }
  return 0
}

function resolveStatusLabel(status) {
  const normalized = normalizeStatusValue(status)
  return statusMap[normalized] || '未知'
}

function statusTagType(status) {
  const normalized = normalizeStatusValue(status)
  if (normalized === 0) return 'success'
  if (normalized === 1) return 'info'
  if (normalized === 2) return 'warning'
  return 'info'
}

function formatDate(val) {
  if (!val) return '-'
  try {
    const date = new Date(val)
    if (Number.isNaN(date.getTime())) return val
    return date.toLocaleString()
  } catch (e) {
    return String(val)
  }
}

const buildDialogSnapshot = () => JSON.stringify({
  form: { ...novelForm },
  coverPreview: coverPreview.value || '',
  hasCoverBlob: !!coverBlob.value,
})

const isDialogDirty = () => dialogVisible.value
    && dialogSnapshot.value
    && buildDialogSnapshot() !== dialogSnapshot.value

const markDialogSnapshot = () => {
  dialogSnapshot.value = buildDialogSnapshot()
}

const handleNovelDialogBeforeClose = (done) => {
  if (!isDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const requestNovelDialogClose = () => {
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

async function fetchNovelList() {
  isLoading.value = true
  try {
    const { items, total: totalCount } = await getNovelPageAdmin({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
      category: categoryFilter.value || undefined,
    })
    tableData.value = items.map(item => ({
      ...item,
      cover: item.cover || toAbsoluteUrl(item.coverUrl),
    }))
    total.value = totalCount ?? items.length
  } catch (error) {
    console.error('获取小说列表失败', error)
    ElMessage.error(error?.message || '获取小说列表失败')
  } finally {
    isLoading.value = false
  }
}

async function fetchTagOptions() {
  if (tagLoading.value) return
  tagLoading.value = true
  try {
    const list = await listTags()
    tagOptions.value = Array.isArray(list)
        ? list.map(item => item.name).filter(Boolean)
        : []
  } catch (error) {
    console.error('获取标签失败', error)
  } finally {
    tagLoading.value = false
  }
}

function mergeTagOptions(tags = []) {
  if (!Array.isArray(tags) || !tags.length) return
  const existing = new Set(tagOptions.value)
  const merged = tagOptions.value.slice()
  tags.forEach(tag => {
    const name = typeof tag === 'string' ? tag : tag?.name
    if (name && !existing.has(name)) {
      existing.add(name)
      merged.push(name)
    }
  })
  tagOptions.value = merged
}

function handleSearch() {
  currentPage.value = 1
  fetchNovelList()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  categoryFilter.value = undefined
  currentPage.value = 1
  fetchNovelList()
}

async function openEditDialog(row) {
  if (row) {
    dialogMode.value = 'edit'
    const schedules = await getNovelWeeklySchedule(row.id)
    Object.assign(novelForm, {
      id: row.id,
      title: row.title,
      author: row.author,
      categories: Array.isArray(row.categories) ? row.categories.slice() : [],
      tags: Array.isArray(row.tags) ? row.tags.slice() : [],
      status: normalizeStatusValue(row.status),
      description: row.raw?.description || row.description || '',
      coverUrl: row.coverUrl || '',
      weeklySchedules: normalizeWeeklySchedules(schedules),
    })
    setCoverPreview(row.cover || row.coverUrl)
    mergeTagOptions(novelForm.tags)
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
  markDialogSnapshot()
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
  novelForm.coverUrl = ''
}

function handleCoverDragOver() {
  isCoverDragging.value = true
}

function handleCoverDragLeave() {
  isCoverDragging.value = false
}

function handleCoverDrop(event) {
  isCoverDragging.value = false
  const file = event?.dataTransfer?.files?.[0]
  if (!file) return
  if (!file.type || !file.type.startsWith('image/')) {
    ElMessage.warning('请拖拽图片文件')
    return
  }
  openCoverWithFile(file)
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

function resetCoverState() {
  setCoverPreview('')
  coverBlob.value = null
  if (coverCropperPreviewUrl.value) {
    destroyCoverCropper()
  }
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

function sanitizeFileName(name) {
  if (!name) return ''
  return name.replace(/[\\/:*?"<>|]/g, '').replace(/\s+/g, '')
}

async function uploadCoverForNovel(targetId) {
  if (!coverBlob.value) return ''
  const blob = coverBlob.value
  const ext = blob.type === 'image/png' ? 'png' : 'jpg'
  const fileNameBase = sanitizeFileName(novelForm.title || `novel-${targetId || ''}`)
  const file = new File([blob], `${fileNameBase || 'novel-cover'}.${ext}`, { type: blob.type })
  const res = await uploadNovelCover(targetId, file)
  if (!res || res.code !== 200 || !res.data) {
    throw new Error(res?.message || '封面上传失败')
  }
  const url = res.data
  novelForm.coverUrl = url
  setCoverPreview(url)
  coverBlob.value = null
  return url
}

async function saveNovelInfo() {
  if (!novelForm.title) {
    ElMessage.warning('请填写书名')
    return
  }
  try {
    let targetId = novelForm.id
    if (dialogMode.value === 'create') {
      const payload = {
        title: novelForm.title,
        author: novelForm.author,
        categories: novelForm.categories,
        tags: novelForm.tags,
        status: normalizeStatusValue(novelForm.status),
        description: novelForm.description,
        coverUrl: novelForm.coverUrl,
      }
      const res = await saveNovel(payload)
      targetId = res?.data?.id ?? res?.data?.data?.id ?? res?.data ?? res
      ElMessage.success('添加成功')
      if (coverBlob.value && targetId) {
        await uploadCoverForNovel(targetId)
      }
    } else {
      if (coverBlob.value) {
        await uploadCoverForNovel(novelForm.id)
      }
      const payload = {
        title: novelForm.title,
        author: novelForm.author,
        categories: novelForm.categories,
        tags: novelForm.tags,
        status: normalizeStatusValue(novelForm.status),
        description: novelForm.description,
        coverUrl: novelForm.coverUrl,
      }
      await updateNovel(novelForm.id, payload)
      ElMessage.success('更新成功')
    }
    if (!targetId) {
      throw new Error('保存小说成功但未返回 id，无法保存周计划')
    }
    await saveNovelWeeklySchedule(targetId, {
      items: Array.isArray(novelForm.weeklySchedules) ? novelForm.weeklySchedules : [],
    })
    dialogVisible.value = false
    dialogSnapshot.value = ''
    fetchNovelList()
  } catch (error) {
    console.error('保存小说失败', error)
    ElMessage.error(error?.message || '保存失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？此操作会同步删除文件与记录。`, '提示', { type: 'warning' })
    const res = await deleteNovel(row.id)
    if (res && res.code === 200) {
      ElMessage.success('删除成功')
    } else {
      ElMessage.error(res?.message || '删除失败')
    }
    fetchNovelList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败')
      fetchNovelList()
    }
  }
}

async function handleStatusCommand(row, status) {
  const nextStatus = normalizeStatusValue(status)
  const currentStatus = normalizeStatusValue(row?.status)
  if (nextStatus === currentStatus) {
    ElMessage.info('状态未变化')
    return
  }
  try {
    await ElMessageBox.confirm(
        `确定将《${row.title}》状态调整为“${resolveStatusLabel(nextStatus)}”吗？`,
        '提示',
        { type: 'warning' }
    )
    statusUpdatingId.value = row.id
    await updateNovel(row.id, { status: nextStatus })
    row.status = nextStatus
    ElMessage.success('状态已更新')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '状态更新失败')
    }
  } finally {
    statusUpdatingId.value = null
  }
}

const chapterDrawerVisible = ref(false)
const chapterTableRef = ref(null)
const chapterList = ref([])
const chapterLoading = ref(false)
const chapterDialogVisible = ref(false)
const chapterDialogMode = ref('create')
const chapterForm = reactive({
  id: null,
  title: '',
  isVip: false,
  wordCount: 0,
  publishTime: '',
})
const currentNovel = ref(null)
const sortOrder = ref('asc')
let chapterSortable = null

function openChapterDrawer(row) {
  currentNovel.value = row
  chapterDrawerVisible.value = true
  fetchChapters()
}

async function fetchChapters() {
  if (!currentNovel.value?.id) return
  chapterLoading.value = true
  try {
    const { items } = await getNovelChaptersAdmin(currentNovel.value.id)
    const sorted = items.slice().sort((a, b) => (a.orderNo || 0) - (b.orderNo || 0))
    chapterList.value = sortOrder.value === 'asc' ? sorted : sorted.reverse()
    await nextTick()
    initChapterSortable()
  } catch (error) {
    console.error('获取章节失败', error)
    ElMessage.error(error?.message || '获取章节失败')
  } finally {
    chapterLoading.value = false
  }
}

function toggleChapterOrder() {
  sortOrder.value = sortOrder.value === 'asc' ? 'desc' : 'asc'
  chapterList.value = chapterList.value.slice().reverse()
  nextTick(() => initChapterSortable())
}

function openChapterDialog(row) {
  if (row) {
    chapterDialogMode.value = 'edit'
    Object.assign(chapterForm, {
      id: row.id,
      title: row.title,
      isVip: !!row.isVip,
      wordCount: row.wordCount || 0,
      publishTime: row.publishTime || '',
    })
  } else {
    chapterDialogMode.value = 'create'
    Object.assign(chapterForm, {
      id: null,
      title: '',
      isVip: false,
      wordCount: 0,
      publishTime: '',
    })
  }
  chapterDialogVisible.value = true
}

function openContentEditor(row) {
  const title = row?.title || ''
  ElMessage.info(`打开章节编辑器：${title}`)
}

async function saveChapter() {
  if (!chapterForm.title) {
    ElMessage.warning('请填写章节标题')
    return
  }
  if (!currentNovel.value?.id) return
  try {
    const payload = {
      title: chapterForm.title,
      isVip: chapterForm.isVip,
      wordCount: chapterForm.wordCount,
      publishTime: chapterForm.publishTime,
    }
    await updateChapter(currentNovel.value.id, chapterForm.id, payload)
    ElMessage.success('章节已保存')
    chapterDialogVisible.value = false
    fetchChapters()
  } catch (error) {
    console.error('保存章节失败', error)
    ElMessage.error(error?.message || '保存章节失败')
  }
}

async function handleDeleteChapter(row) {
  try {
    await ElMessageBox.confirm(`确定删除章节「${row.title}」吗？此操作不可恢复。`, '提示', { type: 'warning' })
    await deleteChapter(row.id)
    ElMessage.success('删除成功')
    fetchChapters()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

async function toggleChapterPublish(row) {
  try {
    const action = row.publishTime ? '下架' : '上架'
    await ElMessageBox.confirm(`确定${action}章节「${row.title}」吗？`, '提示', { type: 'warning' })
    if (row.publishTime) {
      await unpublishChapter(row.id)
      row.publishTime = null
    } else {
      await publishChapter(row.id)
      row.publishTime = new Date().toISOString()
    }
    ElMessage.success(`${action}成功`)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || `${action}失败`)
    }
  }
}

function destroyChapterSortable() {
  if (chapterSortable) {
    chapterSortable.destroy()
    chapterSortable = null
  }
}

async function initChapterSortable() {
  await nextTick()
  if (!chapterDrawerVisible.value) {
    destroyChapterSortable()
    return
  }
  const table = chapterTableRef.value?.$el
  const tbody = table?.querySelector('.el-table__body tbody')
  if (!tbody) {
    destroyChapterSortable()
    return
  }
  destroyChapterSortable()
  chapterSortable = Sortable.create(tbody, {
    handle: '.episode-drag-handle',
    animation: 150,
    onEnd: (evt) => {
      handleChapterDragEnd(evt).catch(err => console.error('章节排序失败', err))
    },
  })
}

async function handleChapterDragEnd(evt) {
  if (!currentNovel.value?.id) return
  const { oldIndex, newIndex } = evt
  if (oldIndex === newIndex || oldIndex == null || newIndex == null) return
  const updated = chapterList.value.slice()
  const [moved] = updated.splice(oldIndex, 1)
  if (!moved) return
  updated.splice(newIndex, 0, moved)
  chapterList.value = updated.map((item, idx) => ({ ...item, orderNo: idx + 1 }))
  const orderedIds = chapterList.value.map(item => item.id)
  try {
    chapterSortable?.option('disabled', true)
    await reorderChapters(currentNovel.value.id, orderedIds)
    ElMessage.success('章节顺序已更新')
  } catch (error) {
    console.error('章节重排失败', error)
    ElMessage.error(error?.message || '章节排序失败')
    fetchChapters()
  } finally {
    chapterSortable?.option('disabled', false)
  }
}

watch(() => chapterDrawerVisible.value, (visible) => {
  if (!visible) {
    destroyChapterSortable()
  } else {
    nextTick(() => initChapterSortable())
  }
})

watch(() => chapterList.value.length, () => {
  if (chapterDrawerVisible.value) {
    nextTick(() => initChapterSortable())
  }
})

const importDialogVisible = ref(false)
const importForm = reactive({
  encoding: 'UTF-8',
  strategy: 'auto',
  regex: '',
  mode: 'append',
  startIndex: 1,
  isVip: false,
})
const importFileList = ref([])
const importFile = ref(null)
const importSubmitting = ref(false)
const importPolling = ref(false)
const importUploadProgress = ref(0)
const importStatusText = ref('')
let importCancelled = false

const importProgressStatusType = computed(() => {
  if (importStatusText.value && /失败|错误/i.test(importStatusText.value)) return 'exception'
  if (importUploadProgress.value >= 100 && !importPolling.value) return 'success'
  return undefined
})

function openImportDialog() {
  importCancelled = false
  importSubmitting.value = false
  importPolling.value = false
  importUploadProgress.value = 0
  importStatusText.value = ''
  importDialogVisible.value = true
}

function handleImportFileChange(file) {
  importFile.value = file.raw
  importFileList.value = [file]
}

function handleImportFileRemove() {
  importFile.value = null
  importFileList.value = []
}

async function pollNovelImportTask(taskId) {
  if (!taskId) return
  importPolling.value = true
  try {
    for (let i = 0; i < 80; i += 1) {
      if (importCancelled) return
      const status = await getNovelImportTaskStatus(taskId)
      if (status?.progress != null) {
        importUploadProgress.value = Math.max(importUploadProgress.value, status.progress)
      }
      if (status?.status === 'COMPLETED') {
        importUploadProgress.value = 100
        importStatusText.value = '处理完成'
        return
      }
      if (status?.status === 'FAILED') {
        throw new Error(status?.error || '导入失败')
      }
      importStatusText.value = '后台处理中，请稍候...'
      await new Promise(resolve => setTimeout(resolve, 1200))
    }
    importStatusText.value = '后台处理中，请稍后刷新查看结果'
  } finally {
    importPolling.value = false
  }
}

async function submitImport() {
  if (!currentNovel.value?.id) return
  if (!importFile.value) {
    ElMessage.warning('请上传文件')
    return
  }
  importSubmitting.value = true
  importUploadProgress.value = 0
  importStatusText.value = ''
  importCancelled = false
  try {
    const resp = await startNovelImportTask(currentNovel.value.id, {
      file: importFile.value,
      encoding: importForm.encoding,
      strategy: importForm.strategy,
      regex: importForm.regex,
      mode: importForm.mode,
      startIndex: importForm.startIndex,
      isVip: importForm.isVip,
      onProgress: (progress) => {
        importUploadProgress.value = progress
      },
    })
    importStatusText.value = '上传完成，后台处理中...'
    const taskId = resp?.data?.taskId
    if (taskId) {
      await pollNovelImportTask(taskId)
    } else {
      importUploadProgress.value = 100
      importStatusText.value = '处理完成'
    }
    ElMessage.success('导入任务完成')
    importDialogVisible.value = false
    handleImportFileRemove()
    fetchChapters()
  } catch (error) {
    console.error('导入章节失败', error)
    importStatusText.value = error?.message || '导入失败'
    ElMessage.error(error?.message || '导入失败')
  } finally {
    importSubmitting.value = false
    importPolling.value = false
  }
}

onMounted(() => {
  fetchNovelList()
  fetchTagOptions()
})

watch(() => dialogVisible.value, (visible) => {
  if (!visible) {
    dialogSnapshot.value = ''
  }
})

onBeforeUnmount(() => {
  importCancelled = true
  destroyChapterSortable()
  destroyCoverCropper()
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = ''
  }
})
</script>

<style scoped>
.novel-manage {
  min-height: 100vh;
  padding: 16px 24px;
  background: #fff;
}

.novel-container {
  width: 100%;
  margin: 0;
}

.novel-title {
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 14px;
  color: #1f2d3d;
}

/* 顶部查询工具条：更贴近漫画管理 */
.novel-card {
  background: transparent;
  padding: 0;
  border-radius: 0;
  box-shadow: none;
}

.novel-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
}

.novel-input {
  width: 220px;
}

/* 信息区：与漫画管理一致的信息面板 + 卡片项 */
.novel-info-panel {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.novel-info-header {
  padding: 10px 14px;
  font-size: 14px;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
  background: #fff;
}

.novel-info-list {
  padding: 14px;
}

.novel-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 14px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background: #fff;
}

.novel-item + .novel-item {
  margin-top: 14px;
}

.novel-item-cover {
  width: 120px;
  flex: 0 0 120px;
}

.novel-item-cover-img {
  width: 120px;
  height: 160px;
  border-radius: 6px;
  overflow: hidden;
  background: #f2f2f2;
}

.novel-item-cover-img :deep(img),
.novel-item-cover-img :deep(.el-image__inner) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.novel-cover-placeholder {
  width: 120px;
  height: 160px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
  background: #f2f2f2;
  border-radius: 6px;
}

.novel-item-main {
  flex: 1;
  min-width: 0;
}

.novel-item-title {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 6px;
}

.novel-item-meta {
  font-size: 13px;
  color: #606266;
  line-height: 22px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-width: 0;
}

.dot {
  color: #c0c4cc;
}

.novel-item-actions {
  margin-top: 10px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.novel-item-right {
  flex: 0 0 auto;
  padding-top: 2px;
}

/* 空状态 */
.novel-empty {
  padding: 28px 0;
}

/* 分页：右对齐，和漫画页一致 */
.novel-pagination {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

/* 下面这些保持你原来的（弹窗表单、封面裁剪/抽屉等） */
.novel-form {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 16px;
}

.novel-form .el-form-item {
  margin-bottom: 12px;
}

.novel-form-full {
  grid-column: span 2;
}

.novel-cover-upload {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.cover-box {
  width: 200px;
  height: 280px;
  border: 1px dashed #dcdfe6;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #f8fafc;
  cursor: pointer;
}

.cover-box.is-dragging {
  border-color: #409eff;
  background: #ecf5ff;
}

.cover-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  color: #a0aec0;
  font-size: 14px;
}

.cover-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.cover-hint {
  font-size: 12px;
  color: #8a8a8a;
}

.hidden-file {
  display: none;
}

.cover-dialog-toolbar {
  margin-bottom: 12px;
}

.cover-cropper-wrap {
  width: 100%;
  max-height: 520px;
  overflow: auto;
}

.cropper-img {
  display: block;
  max-width: 100%;
  margin: 0 auto;
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.drawer-actions {
  display: flex;
  gap: 8px;
}

.chapter-table :deep(.episode-drag-handle) {
  cursor: grab;
  color: #9aa4b5;
  margin-right: 6px;
}

.upload-icon {
  font-size: 32px;
  color: #409eff;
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

.pg {
  margin-top: 8px;
}

.upload-status-text {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}
</style>

