<template>
  <div class="video-manage">
    <h3 class="list-title">视频管理</h3>

    <!-- 工具条：移除【来源类型】筛选 -->
    <div class="toolbar">
      <el-input
          v-model="keyword"
          placeholder="搜索标题"
          clearable
          style="width: 220px;"
          @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">查询</el-button>

      <el-select
          v-model="statusFilter"
          placeholder="状态"
          clearable
          style="width: 140px;"
          @change="handleSearch"
      >
        <el-option v-for="item in statusOptions" :key="item.value" :value="item.value" :label="item.label" />
      </el-select>

      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openCreateDialog">添加视频</el-button>
    </div>
    <el-table
        :data="tableData"
        border
        stripe
        v-loading="isLoading"
        style="width: 100%; table-layout: fixed;"
        row-key="id"
    >
      <el-table-column label="视频信息" min-width="640">
        <template #default="{ row }">
          <div
              class="video-row"
              :class="{ 'is-hover': hoverRowId === row.id }"
              @mouseenter="hoverRowId = row.id"
              @mouseleave="hoverRowId = null"
          >
            <div class="thumb-wrap">
              <el-image
                  :src="row.cover"
                  fit="cover"
                  class="video-thumb"
                  :preview-src-list="[row.cover]"
                  :preview-teleported="true"
              />
            </div>
            <div class="video-info">
              <div class="video-title-row">
                <div class="video-title" :title="row.title">
                  {{ row.title || '未命名视频' }}
                </div>
                <el-tag
                    size="small"
                    :type="statusTagType(row)"
                >
                  {{ statusText(row) }}
                </el-tag>
              </div>
              <div class="video-sub">
                <span class="video-meta-item">视频 ID：{{ row.id }}</span>
              </div>
              <div class="video-meta">
                <span class="video-meta-item">
                  系列：{{ seriesTypeMap[row.seriesType] || row.seriesType || '-' }}
                </span>
                <span class="video-meta-item">
                 时长：{{ formatVideoDuration(row) }}
                </span>
                <span v-if="row.resolution" class="video-meta-item">
                  分辨率：{{ row.resolution }}
                </span>
              </div>
              <div
                  class="admin-action-bar"
                  :class="{ 'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id }"
              >
                <div class="admin-action-buttons">
                  <el-button
                      class="admin-action-btn"
                      type="primary"
                      size="small"
                      @click="openEpisodeDrawer(row)"
                  >
                    分集管理
                  </el-button>
                  <el-button
                      class="admin-action-btn"
                      type="primary"
                      size="small"
                      @click="openEditDialog(row)"
                  >
                    编辑信息
                  </el-button>
                  <el-button
                      class="admin-stats-btn"
                      type="primary"
                      size="small"
                      @click="viewStatistics(row)"
                  >
                    查看统计
                  </el-button>
                  <el-button
                      class="admin-delete-btn"
                      size="small"
                      type="danger"
                      @click="deleteVideoRow(row)"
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
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          layout="prev, pager, next, jumper"
          :total="total"
      />
    </div>

    <!-- 添加/编辑 视频 -->
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '添加视频' : '编辑视频'" width="700px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <div class="form-grid">
          <!-- 关联番剧 -->
          <el-form-item label="关联番剧" class="full">
            <AnimeSelectDialog
              :button-text="form.animeTitle || '选择关联番剧'"
              :display-selected-title="false"
              @selected="onAnimeSelected"
            />
          </el-form-item>

          <!-- 标题 -->
          <el-form-item label="标题">
            <el-input v-model="form.title" />
          </el-form-item>

          <!-- 状态 -->
          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>

          <!-- 系列类型 -->
          <el-form-item label="系列类型">
            <el-select v-model="form.seriesType">
              <el-option v-for="item in seriesTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>

          <!-- 分辨率 -->
          <el-form-item label="分辨率">
            <el-input v-model="form.resolution" placeholder="1080P" />
          </el-form-item>

          <el-form-item label="上传视频" class="full">
            <el-alert
                type="info"
                :closable="false"
                title="添加视频信息时无需上传视频文件，媒资请在分集管理中统一上传"
            />
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveVideo">保存</el-button>
      </template>
    </el-dialog>

    <!-- 封面裁剪弹窗（保留） -->
    <el-dialog
        v-model="videoCoverCropperVisible"
        title="裁剪封面"
        width="720px"
        :close-on-click-modal="false"
        @closed="onVideoCoverDialogClosed"
    >
      <div class="cover-dialog-toolbar">
        <el-button @click="triggerVideoCoverSelect">选择图片</el-button>
      </div>
      <div v-if="videoCoverCropperPreviewUrl" class="cover-cropper-wrap">
        <img
            ref="videoCoverCropperImgRef"
            :src="videoCoverCropperPreviewUrl"
            alt="video-cover-crop"
            class="cover-cropper-img"
            @load="initVideoCoverCropper"
        />
      </div>
      <div v-else class="cover-cropper-placeholder">请选择一张图片进行裁剪</div>
      <template #footer>
        <el-button @click="cancelVideoCoverCrop">取消</el-button>
        <el-button type="primary" @click="confirmVideoCoverCrop">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分集/媒资 管理（原样保留） -->
    <el-drawer v-model="episodeDrawerVisible" size="60%" :title="`分集管理 - ${episodeContext?.title || ''}`">
      <div class="episode-toolbar">
        <el-button type="primary" @click="openEpisodeDialog('create')">添加分集</el-button>
      </div>
      <el-table
          ref="episodeTableRef"
          :data="episodeTable"
          border
          stripe
          v-loading="episodeLoading"
          row-key="id"
      >
        <el-table-column label="集数" width="140">
          <template #default="scope">
            <div class="episode-drag-cell">
              <span class="episode-drag-handle" title="拖动调整顺序">
                <el-icon><MenuIcon /></el-icon>
              </span>
              <span class="episode-no">{{ scope.row.epNo }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="120">
          <template #default="{ row }">
            <span>{{ row.title }}</span>
            <el-tag v-if="row.scheduledPublishTime" type="info" size="small" class="episode-schedule-tag">定时 {{ row.scheduledPublishTime }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时长" width="120">
          <template #default="{ row }">
            {{ formatVideoDuration(row) }}
          </template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" width="180" />
        <el-table-column label="清晰度" width="260">
          <template #default="scope">
            <el-tag v-for="src in scope.row.sources" :key="src.id" class="quality-tag">{{ src.quality }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="340">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openEpisodeDialog('edit', scope.row)">编辑</el-button>
            <el-button type="primary" size="small" @click="openMediaDialog(scope.row)">媒资</el-button>
            <el-button type="warning" size="small" @click="resendEpisodeNotify(scope.row)">重发通知</el-button>
            <el-button type="danger" size="small" @click="deleteEpisode(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <!-- 分集编辑 -->
    <el-dialog v-model="episodeDialogVisible" :title="episodeDialogMode === 'create' ? '添加分集' : '编辑分集'" width="520px" destroy-on-close>
      <el-form :model="episodeForm" label-width="110px">
        <el-form-item label="集数">
          <el-input-number v-model="episodeForm.epNo" :min="1" />
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="episodeForm.title" />
        </el-form-item>
        <el-form-item label="定时发布">
          <el-switch v-model="episodeForm.schedulePublish" :active-value="true" :inactive-value="false" />
        </el-form-item>
        <el-form-item v-if="episodeForm.schedulePublish" label="定时上架时间">
          <el-date-picker
              v-model="episodeForm.publishTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="选择时间（可取自更新计划）"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
              v-model="episodeForm.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="episodeForm.schedulePublish"
          />
          <span v-if="episodeForm.schedulePublish" class="episode-form-hint">定时发布时分集为下架，到点自动上架</span>
        </el-form-item>
        <el-form-item label="发布通知">
          <el-switch v-model="episodeForm.sendNotify" :active-value="true" :inactive-value="false" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="episodeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEpisode">保存</el-button>
      </template>
    </el-dialog>

    <!-- 媒资管理 -->
    <el-dialog v-model="mediaDialogVisible" :title="`媒资管理 - 第${mediaContext?.epNo || ''}话`" width="640px" destroy-on-close>
      <div class="episode-toolbar">
        <el-button type="primary" @click="openMediaForm('create')">添加媒资</el-button>
      </div>
      <el-table :data="mediaTable" border stripe v-loading="mediaLoading">
        <el-table-column prop="quality" label="清晰度" width="120" />
        <el-table-column prop="codec" label="编码" width="120" />
        <el-table-column prop="url" label="播放地址" min-width="220">
          <template #default="scope">
            <span class="media-url">{{ scope.row.displayUrl || scope.row.url }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openMediaForm('edit', scope.row)">编辑</el-button>
            <el-button type="danger" size="small" @click="deleteMediaRow(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-dialog v-model="mediaFormVisible" title="媒资信息" width="520px" append-to-body>
        <el-form :model="mediaForm" label-width="110px">
          <el-form-item label="清晰度">
            <el-input v-model="mediaForm.quality" placeholder="上传后自动获取，亦可手动填写" />
          </el-form-item>
          <el-form-item label="上传视频">
            <div class="media-upload-wrap">
              <el-upload
                  class="media-upload"
                  drag
                  :auto-upload="false"
                  :show-file-list="false"
                  accept="video/*"
                  :before-upload="beforeMediaFileSelect"
                  :on-change="onMediaUploadSelected"
              >
                <el-icon class="upload-icon"><UploadFilled /></el-icon>
                <div class="el-upload__text">点击或拖拽视频到此处</div>
                <template #tip>
                  <div class="el-upload__tip">上传后将自动填充播放地址、清晰度与编码信息</div>
                </template>
              </el-upload>
              <div v-if="pendingMediaFileName" class="media-upload-file">
                <el-tag type="info">{{ pendingMediaFileName }}</el-tag>
              </div>
              <el-button
                  class="upload-action-btn"
                  type="primary"
                  :loading="videoUploadLoading"
                  :disabled="!pendingMediaFile"
                  @click.prevent="uploadSelectedMedia"
              >
                开始上传
              </el-button>
            </div>
            <div
                class="media-drop-zone"
                :class="{ 'is-active': mediaDropActive }"
                @dragover.prevent="mediaDropActive = true"
                @dragleave.prevent="mediaDropActive = false"
                @drop="handleMediaDrop"
            >
              或将视频文件拖拽到此处/弹窗任意位置即可选择
            </div>
            <div v-if="videoUploadLoading || uploadPercentMedia > 0" class="media-progress">
              <div class="progress-row">
                <span class="progress-label">上传进度</span>
                <el-progress
                    style="width: 320px"
                    :percentage="uploadPercentMedia"
                    :status="uploadPercentMedia === 100 ? 'success' : undefined"
                />
              </div>
            </div>
            <div v-if="transcodeProgress.length" class="media-progress">
              <div class="progress-row" v-for="item in transcodeProgress" :key="item.quality">
                <div class="progress-label">{{ item.quality }}<span class="progress-status">{{ progressStatusText(item) }}</span></div>
                <el-progress
                    style="width: 320px"
                    :percentage="normalizeProgress(item.progress)"
                    :status="progressStatusType(item)"
                    striped
                    :stroke-width="12"
                />
              </div>
            </div>
          </el-form-item>
          <el-form-item label="播放地址">
            <el-input v-model="mediaForm.url" placeholder="上传成功后自动填充，亦可手动粘贴播放地址" />
          </el-form-item>
          <el-form-item label="编码">
            <el-input v-model="mediaForm.codec" placeholder="上传后自动获取，亦可手动填写" />
          </el-form-item>
          <!--          <el-form-item label="码率">-->
          <!--            <el-input-number v-model="mediaForm.bitrateKbps" :min="0" />-->
          <!--          </el-form-item>-->
          <el-form-item label="状态">
            <el-switch v-model="mediaForm.status" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="mediaFormVisible = false">取消</el-button>
          <el-button type="primary" @click="saveMedia">保存</el-button>
        </template>
      </el-dialog>
    </el-dialog>

    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="2"
      :content-title="statsTargetTitle"
    />
  </div>
</template>


<script setup>
import { ref, reactive, watch, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getVideoList,
  getVideoDetail,
  createVideo,
  updateVideo,
  deleteVideo,
  getAnimeEpisodes,
  addVideoEpisode,
  updateVideoEpisode,
  reorderVideoEpisodes,
  deleteVideoEpisode,
  resendAnimeEpisodeNotify,
  getVideoMediaList,
  addVideoMedia,
  updateVideoMedia,
  deleteVideoMedia,
  getContentMeta,
  uploadCover,
  uploadVideoFile,
  getTranscodeProgress,
  toAbsoluteUrl,
  getAnimeList,
  getAnimeWeeklySchedule,
} from '@/api/animeApi.js'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import AnimeSelectDialog from "@/components/video/AnimeSelect.vue"
import { useAdminSettings } from '@/js/adminSettings.js'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'
import Sortable from 'sortablejs'
import { Menu as MenuIcon, UploadFilled } from '@element-plus/icons-vue'

const { getSettings } = useAdminSettings()
const adminSettings = getSettings()


function onAnimeSelected(anime) {
  form.animeId = anime.id
  form.animeTitle = anime.title || ''
  if (!form.title) {
    form.title = anime.title || ''
  }
  ElMessage.success(`已选择番剧：${form.animeTitle || anime.title}`)
}

/* ───────────────── 筛选与列表 ───────────────── */
const keyword = ref('')
const statusFilter = ref()
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const isLoading = ref(false)
const hoverRowId = ref(null)
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')

/* ───────────────── 选项 ───────────────── */
const statusOptions = [
  { label: '上线', value: 1 },
  { label: '下架', value: 3 },
]
const seriesTypeOptions = [
  { label: '单集', value: 0 },
  { label: '系列', value: 1 },
]
const seriesTypeMap = { 0: '单集', 1: '系列' }
const statusMap = { 1: '上线', 3: '下架' }
function statusText(row) {
  return statusMap[row?.status] || row?.statusLabel || row?.status || '-'
}


function statusTagType(row) {
  const text = statusText(row)
  if (text === '连载中') return 'success' // 绿色
  if (text === '已完结') return 'info' // 灰色
// 其它状态你按需映射
  if (text === '已下架' || text === '下架') return 'warning'
  if (text === '草稿') return 'info'
  return 'info'
}
function normalizeDurationValue(value) {
  if (value == null) return null
  if (typeof value === 'string') {
    const trimmed = value.trim()
    if (!trimmed) return null
    const hhmmssMatch = trimmed.match(/^\d+(?::\d{1,2}){1,2}$/)
    if (hhmmssMatch) {
      const segments = trimmed.split(':').map(seg => Number(seg))
      if (segments.every(num => Number.isFinite(num))) {
        const [h, m, s] = segments.length === 3
            ? segments
            : segments.length === 2
                ? [0, segments[0], segments[1]]
                : [0, 0, segments[0]]
        const total = h * 3600 + m * 60 + s
        if (total > 0) return total
      }
    }
    const parsed = Number(trimmed)
    if (Number.isFinite(parsed) && parsed > 0) return Math.round(parsed)
    return null
  }
  const num = Number(value)
  if (!Number.isFinite(num) || num <= 0) return null
  return Math.round(num)
}

function resolveDurationSeconds(row) {
  if (!row) return null
  const candidates = [
    row.durationSeconds,
    row.duration,
    row.totalDurationSeconds,
    row.totalDuration,
    row.seriesDuration,
    row.seriesDurationSeconds,
    row.raw?.durationSeconds,
    row.raw?.duration,
    row.raw?.totalDurationSeconds,
    row.raw?.totalDuration,
  ]
  for (const candidate of candidates) {
    const normalized = normalizeDurationValue(candidate)
    if (normalized != null) return normalized
  }
  return null
}

const seriesDurationCache = new Map()

function sumEpisodeDurations(list) {
  if (!Array.isArray(list) || !list.length) return null
  let total = 0
  for (const episode of list) {
    const sec = resolveDurationSeconds(episode)
    if (sec != null) total += sec
  }
  return total > 0 ? total : null
}

async function hydrateSeriesDurations(rows) {
  if (!Array.isArray(rows) || !rows.length) return
  const tasks = []
  for (const row of rows) {
    if (!row || row.seriesType !== 1) {
      continue
    }
    const existing = resolveDurationSeconds(row)
    if (existing != null) {
      seriesDurationCache.set(row.id, existing)
      continue
    }
    if (seriesDurationCache.has(row.id)) {
      const cached = seriesDurationCache.get(row.id)
      if (cached != null) row.durationSeconds = cached
      continue
    }
    tasks.push(
        (async () => {
          try {
            const episodes = await getAnimeEpisodes(row.id)
            const total = sumEpisodeDurations(episodes)
            seriesDurationCache.set(row.id, total)
            if (total != null) row.durationSeconds = total
          } catch (err) {
            console.error('获取系列总时长失败', err)
            seriesDurationCache.set(row.id, null)
          }
        })(),
    )
  }
  if (tasks.length) await Promise.allSettled(tasks)
}

function formatVideoDuration(row) {
  const sec = resolveDurationSeconds(row)
  if (sec == null) return '-'
  const minutes = Math.floor(sec / 60)
  const seconds = sec % 60
  if (minutes <= 0) return `${sec}s`
  if (seconds === 0) return `${minutes}分`
  return `${minutes}分${seconds.toString().padStart(2, '0')}秒`
}


/* ───────────────── 弹窗表单（添加/编辑视频） ───────────────── */
const dialogVisible = ref(false)
const dialogMode = ref('create')
const form = reactive({
  id: null,
  animeId: null,
  animeTitle: '',
  title: '',
  coverUrl: '',
  status: 1,
  seriesType: 0,
  durationSeconds: 0,
  resolution: '',
  videoUrl: '',
})

/* ───────────────── 番剧下拉 ───────────────── */
const animeOptions = ref([])
const animeOptionLoading = ref(false)

async function loadAnimeOptions(query = '') {
  animeOptionLoading.value = true
  try {
    const { items } = await getAnimeList({ page: 1, pageSize: 50, keyword: query || undefined })
    animeOptions.value = (items || []).map(item => ({ id: item.id, title: item.title }))
    if (form.animeId) {
      const cur = animeOptions.value.find(o => o.id === form.animeId)
      if (!cur) ensureAnimeOption(form.animeId, form.title)
    }
  } catch (e) {
    console.error('加载番剧选项失败', e)
    ElMessage.error(e?.message || '加载番剧选项失败')
  } finally {
    animeOptionLoading.value = false
  }
}
function ensureAnimeOption(id, title) {
  if (!id) return
  if (!animeOptions.value.some(o => o.id === id)) {
    animeOptions.value = [{ id, title: title || `番剧#${id}` }, ...animeOptions.value]
  }
}

/* ───────────────── 封面裁剪 ───────────────── */
const videoCoverPreview = ref('')
const videoCoverBlob = ref(null)
let videoCoverObjectUrl = ''

const {
  fileInputRef: videoCoverFileInputRef,
  cropperVisible: videoCoverCropperVisible,
  cropperImgRef: videoCoverCropperImgRef,
  cropperPreviewUrl: videoCoverCropperPreviewUrl,
  triggerSelectFile: triggerVideoCoverSelect,
  onFileChange: onVideoCoverFileChange,
  initCropper: initVideoCoverCropper,
  destroyCropper: destroyVideoCoverCropper,
  cancelCrop: cancelVideoCoverCrop,
  getCroppedBlob: getVideoCoverCroppedBlob,
} = useAvatarCropper({
  mode: 'crop-only',
  aspectRatio: 16 / 9,
  outputWidth: 1280,
  outputHeight: 720,
  toPNG: true,
})

function openVideoCoverCropper() {
  if (videoCoverPreview.value && !videoCoverCropperPreviewUrl.value) {
    videoCoverCropperPreviewUrl.value = videoCoverPreview.value
  }
  videoCoverCropperVisible.value = true
  if (!videoCoverCropperPreviewUrl.value) triggerVideoCoverSelect()
}
async function confirmVideoCoverCrop() {
  try {
    const blob = await getVideoCoverCroppedBlob()
    if (!blob) return ElMessage.error('裁剪失败，请重试')
    videoCoverBlob.value = blob
    if (videoCoverObjectUrl) URL.revokeObjectURL(videoCoverObjectUrl)
    videoCoverObjectUrl = URL.createObjectURL(blob)
    videoCoverPreview.value = videoCoverObjectUrl
    videoCoverCropperVisible.value = false
  } catch (e) {
    ElMessage.error(e?.message || '裁剪失败，请重试')
  }
}
function setVideoCoverPreview(url) {
  if (videoCoverObjectUrl) {
    URL.revokeObjectURL(videoCoverObjectUrl)
    videoCoverObjectUrl = ''
  }
  videoCoverBlob.value = null
  videoCoverPreview.value = url ? toAbsoluteUrl(url) : ''
}
function clearVideoCover() {
  setVideoCoverPreview('')
  form.coverUrl = ''
}
function resetVideoCoverState() {
  setVideoCoverPreview('')
  videoCoverBlob.value = null
  if (videoCoverCropperPreviewUrl.value) destroyVideoCoverCropper()
}
function onVideoCoverDialogClosed() {
  destroyVideoCoverCropper()
}
function sanitizeFileName(name) {
  if (!name) return ''
  return name.replace(/[\\/:*?"<>|]/g, '').replace(/\s+/g, '')
}

/* ───────────────── 列表获取 ───────────────── */
async function fetchVideos() {
  isLoading.value = true
  try {
    const { items, total: totalCount } = await getVideoList({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: statusFilter.value ?? undefined,
    })
    const rows = items.map(item => ({
      ...item,
      durationSeconds: resolveDurationSeconds(item),
    }))
    tableData.value = rows
    await hydrateSeriesDurations(rows)
    const safeTotal = Number(totalCount ?? rows.length)
    total.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : rows.length
  } catch (e) {
    console.error('获取视频列表失败', e)
    ElMessage.error(e?.message || '获取视频列表失败')
  } finally {
    isLoading.value = false
  }
}
function handleSearch() {
  currentPage.value = 1
  fetchVideos()
}
function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  handleSearch()
}

/* ───────────────── 打开弹窗：创建/编辑 ───────────────── */
function openCreateDialog() {
  dialogMode.value = 'create'
  Object.assign(form, {
    id: null,
    animeId: null,
    title: '',
    coverUrl: '',
    status: 1,
    seriesType: 0,
    durationSeconds: 0,
    resolution: '',
    videoUrl: '',
  })
  resetVideoCoverState()
  loadAnimeOptions()
  dialogVisible.value = true
}

async function openEditDialog(row) {
  dialogMode.value = 'edit'
  try {
    const [detail, meta] = await Promise.all([getVideoDetail(row.id), getContentMeta(row.id)])
    Object.assign(form, {
      id: row.id,
      animeId: row.id,
      animeTitle: detail?.title || meta?.title || row.title || '',
      title: detail?.title || meta?.title || '',
      coverUrl: meta?.raw?.coverUrl || meta?.coverUrl || '',
      status: meta?.raw?.status ?? row.statusCode ?? 1,
      seriesType: detail?.seriesType ?? row.seriesType ?? 0,
      durationSeconds: detail?.durationSeconds ?? resolveDurationSeconds(row) ?? 0,
      resolution: detail?.resolution || row.resolution || '',
      videoUrl: meta?.raw?.videoUrl || detail?.videoUrl || row.videoUrl || '',
    })
    setVideoCoverPreview(meta?.raw?.coverUrl || meta?.coverUrl || '')
    ensureAnimeOption(row.id, detail?.title || meta?.title || row.title)
    loadAnimeOptions()
    dialogVisible.value = true
  } catch (e) {
    console.error('加载视频详情失败', e)
    ElMessage.error(e?.message || '加载详情失败')
  }
}

/* ───────────────── 本地读取视频时长 ───────────────── */
function extractVideoDuration(file) {
  return new Promise((resolve) => {
    try {
      const url = URL.createObjectURL(file)
      const v = document.createElement('video')
      v.preload = 'metadata'
      v.src = url
      v.onloadedmetadata = () => {
        const dur = Number.isFinite(v.duration) ? v.duration : 0
        URL.revokeObjectURL(url)
        resolve(Math.round(dur || 0))
      }
      v.onerror = () => {
        URL.revokeObjectURL(url)
        resolve(0)
      }
    } catch {
      resolve(0)
    }
  })
}

function guessQualityFromHeight(height) {
  if (!height) return ''
  if (height >= 2160) return '4K'
  if (height >= 1440) return '1440P'
  if (height >= 1080) return '1080P'
  if (height >= 720) return '720P'
  if (height >= 540) return '540P'
  if (height >= 480) return '480P'
  if (height >= 360) return '360P'
  return ''
}

function guessCodecFromFile(file) {
  const type = (file?.type || '').toLowerCase()
  if (type.includes('mp4') || type.includes('quicktime')) return 'H.264'
  if (type.includes('webm')) return 'VP9/AV1'
  if (type.includes('matroska') || (file?.name || '').toLowerCase().endsWith('.mkv')) return 'H.265/HEVC'
  if ((file?.name || '').toLowerCase().endsWith('.ts')) return 'MPEG-TS'
  return ''
}

function extractVideoMeta(file) {
  return new Promise((resolve) => {
    try {
      const url = URL.createObjectURL(file)
      const video = document.createElement('video')
      video.preload = 'metadata'
      video.src = url
      video.onloadedmetadata = () => {
        const duration = Number.isFinite(video.duration) ? Math.round(video.duration || 0) : 0
        const qualityLabel = guessQualityFromHeight(video.videoHeight)
        const codec = guessCodecFromFile(file)
        URL.revokeObjectURL(url)
        resolve({ duration, width: video.videoWidth, height: video.videoHeight, qualityLabel, codec })
      }
      video.onerror = () => {
        URL.revokeObjectURL(url)
        resolve({ duration: 0, width: 0, height: 0, qualityLabel: '', codec: guessCodecFromFile(file) })
      }
    } catch {
      resolve({ duration: 0, width: 0, height: 0, qualityLabel: '', codec: guessCodecFromFile(file) })
    }
  })
}

/* ───────────────── 保存视频 ───────────────── */

async function saveVideo() {
  if (!form.title) return ElMessage.warning('请填写标题')
  if (!form.animeId) return ElMessage.warning('请选择关联番剧')

  try {
    const payload = {
      title: form.title,
      coverUrl: form.coverUrl,
      status: form.status,
      seriesType: form.seriesType,
      durationSeconds: form.durationSeconds,
      resolution: form.resolution,
      videoUrl: form.videoUrl,
      contentId: form.animeId,
      sourceType: 0,
    }

    if (dialogMode.value === 'create') {
      await createVideo(payload)
      ElMessage.success('添加成功')
    } else {
      await updateVideo(form.id, payload)
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    fetchVideos()
  } catch (e) {
    console.error('保存视频失败', e)
    ElMessage.error(e?.message || '保存失败')
  }
}

function viewStatistics(row) {
  statsTargetId.value = row.id
  statsTargetTitle.value = row.title ?? ''
  statsDrawerVisible.value = true
}


/* ───────────────── 删除视频 ───────────────── */
async function deleteVideoRow(row) {
  try {
    await ElMessageBox.confirm(`确定删除视频【${row.title}】吗？`, '提示', { type: 'warning' })
    await deleteVideo(row.id)
    ElMessage.success('删除成功')
    seriesDurationCache.delete(row.id)
    fetchVideos()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除视频失败', e)
      ElMessage.error(e?.message || '删除失败')
    }
  }
}

/* ───────────────── 分集与媒资（保持原有逻辑） ───────────────── */
const episodeDrawerVisible = ref(false)
const episodeContext = ref(null)
const episodeTable = ref([])
const episodeLoading = ref(false)
const episodeTableRef = ref(null)
const episodeOrdering = ref(false)
let episodeSortable = null

async function openEpisodeDrawer(row) {
  episodeContext.value = row
  episodeDrawerVisible.value = true
  await fetchEpisodeList(row.id)
}
async function fetchEpisodeList(videoId) {
  episodeLoading.value = true
  try {
    const episodes = await getAnimeEpisodes(videoId)
    const list = Array.isArray(episodes) ? episodes : []
    const normalized = await normalizeEpisodeOrder(list)
    episodeTable.value = normalized
    const total = sumEpisodeDurations(normalized)
    if (episodeContext.value) {
      if (total != null) {
        episodeContext.value.durationSeconds = total
        seriesDurationCache.set(episodeContext.value.id, total)
      }
    }
  } catch (e) {
    console.error('获取分集失败', e)
    ElMessage.error(e?.message || '获取分集失败')
  } finally {
    episodeLoading.value = false
  }
}

async function normalizeEpisodeOrder(list) {
  const sorted = [...list].sort((a, b) => {
    const aNo = Number.isFinite(a?.epNo) ? a.epNo : Number.MAX_SAFE_INTEGER
    const bNo = Number.isFinite(b?.epNo) ? b.epNo : Number.MAX_SAFE_INTEGER
    if (aNo !== bNo) return aNo - bNo
    return (a?.id ?? 0) - (b?.id ?? 0)
  })

  let changed = false
  const normalized = sorted.map((item, index) => {
    const epNo = index + 1
    if (item.epNo !== epNo) changed = true
    return { ...item, epNo }
  })

  if (changed && episodeContext.value?.id) {
    try {
      await reorderVideoEpisodes(
          episodeContext.value.id,
          normalized.map(item => ({ id: item.id, epNo: item.epNo })),
      )
      ElMessage.success('已自动整理分集顺序')
    } catch (err) {
      console.error('自动整理分集顺序失败', err)
      ElMessage.warning('分集已重新排序，但同步后台失败')
    }
  }

  return normalized
}

function destroyEpisodeSortable() {
  if (episodeSortable) {
    episodeSortable.destroy()
    episodeSortable = null
  }
}

async function initEpisodeSortable() {
  await nextTick()
  if (!episodeDrawerVisible.value) return
  const tableRef = episodeTableRef.value
  const tableEl = tableRef?.$el
  const tbody = tableEl?.querySelector('.el-table__body tbody')
  if (!tbody) {
    destroyEpisodeSortable()
    return
  }
  destroyEpisodeSortable()
  episodeSortable = Sortable.create(tbody, {
    handle: '.episode-drag-handle',
    animation: 150,
    ghostClass: 'episode-drag-ghost',
    onEnd: (evt) => {
      handleEpisodeDragEnd(evt).catch((err) => {
        console.error('处理分集拖拽失败', err)
      })
    },
  })
}

async function handleEpisodeDragEnd(evt) {
  if (!episodeContext.value) return
  if (episodeOrdering.value) return
  const { oldIndex, newIndex } = evt
  if (oldIndex === newIndex || oldIndex == null || newIndex == null) return

  const original = episodeTable.value.slice()
  const updated = episodeTable.value.slice()
  const [moved] = updated.splice(oldIndex, 1)
  if (!moved) return
  updated.splice(newIndex, 0, moved)
  const normalized = updated.map((item, index) => ({
    ...item,
    epNo: index + 1,
  }))
  episodeTable.value = normalized

  try {
    episodeOrdering.value = true
    episodeLoading.value = true
    episodeSortable?.option('disabled', true)
    const result = await reorderVideoEpisodes(
        episodeContext.value.id,
        normalized.map(item => ({ id: item.id, epNo: item.epNo })),
    )
    const success = result === true
        || result === undefined
        || result === null
        || (typeof result === 'object' && (result.code === 200 || result.success === true))
    if (!success) {
      throw new Error(result?.message || '更新顺序失败')
    }
    await fetchEpisodeList(episodeContext.value.id)
    ElMessage.success('分集顺序已更新')
  } catch (e) {
    console.error('更新分集顺序失败', e)
    ElMessage.error(e?.message || '更新顺序失败')
    episodeTable.value = original
    await nextTick()
    await initEpisodeSortable()
  } finally {
    episodeOrdering.value = false
    episodeLoading.value = false
    episodeSortable?.option('disabled', false)
  }
}

const episodeDialogVisible = ref(false)
const episodeDialogMode = ref('create')
const episodeForm = reactive({
  id: null,
  epNo: 1,
  title: '',
  publishTime: '',
  schedulePublish: false,
  status: 1,
  sendNotify: true,
})

const weeklyScheduleForEpisode = ref([])

async function openEpisodeDialog(mode, row) {
  episodeDialogMode.value = mode
  if (mode === 'edit' && row) {
    Object.assign(episodeForm, {
      id: row.id,
      epNo: row.epNo,
      title: row.title,
      publishTime: row.scheduledPublishTime || row.publishTime || '',
      schedulePublish: !!(row.scheduledPublishTime || row.publishTime),
      status: row.status ?? 1,
      sendNotify: true,
    })
  } else {
    Object.assign(episodeForm, {
      id: null,
      epNo: episodeTable.value.length + 1,
      title: '',
      publishTime: '',
      schedulePublish: false,
      status: 1,
      sendNotify: true,
    })
    try {
      const cid = episodeContext.value?.contentId ?? episodeContext.value?.id
      weeklyScheduleForEpisode.value = cid ? await getAnimeWeeklySchedule(cid) : []
    } catch (_) {
      weeklyScheduleForEpisode.value = []
    }
  }
  episodeDialogVisible.value = true
}

function fillNextScheduleTime() {
  const schedules = weeklyScheduleForEpisode.value
  if (!schedules?.length || episodeForm.publishTime) return
  const now = new Date()
  const today = now.getDay()
  const currentMinutes = now.getHours() * 60 + now.getMinutes()
  let next = null
  for (const s of schedules) {
    if (s.status === 0) continue
    const w = s.weekday != null ? s.weekday : 0
    const t = (s.timeOfDay || '').toString()
    const [h, m] = t.split(':').map(Number)
    const scheduleMinutes = (h || 0) * 60 + (m || 0)
    let days = w - today
    if (days < 0) days += 7
    if (days === 0 && scheduleMinutes <= currentMinutes) days = 7
    const d = new Date(now)
    d.setDate(d.getDate() + days)
    d.setHours(h || 0, m || 0, 0, 0)
    if (!next || d.getTime() < next.getTime()) next = d
  }
  if (next) {
    episodeForm.publishTime = next.toISOString().slice(0, 19).replace('T', 'T')
  }
}

watch(() => episodeForm.schedulePublish, (on) => {
  if (on) {
    episodeForm.status = 0
    fillNextScheduleTime()
  }
})

async function saveEpisode() {
  if (!episodeContext.value) return
  if (episodeForm.schedulePublish) {
    episodeForm.status = 0
  }
  const normalizedStatus = episodeForm.status === 0 || episodeForm.status === 1
      ? episodeForm.status
      : (episodeForm.schedulePublish ? 0 : 1)
  const normalizedSendNotify = episodeForm.sendNotify === true
  episodeForm.status = normalizedStatus
  episodeForm.sendNotify = normalizedSendNotify

  const payload = {
    epNo: episodeForm.epNo,
    title: episodeForm.title,
    publishTime: episodeForm.schedulePublish && episodeForm.publishTime ? episodeForm.publishTime : null,
    status: normalizedStatus,
    sendNotify: normalizedSendNotify,
  }
  if (episodeForm.schedulePublish && episodeForm.publishTime) {
    payload.scheduledPublishTime = episodeForm.publishTime
  }
  try {
    if (episodeDialogMode.value === 'create') {
      await addVideoEpisode(episodeContext.value.id, payload)
      if (!episodeForm.schedulePublish && payload.sendNotify && payload.status === 1) {
        await resendAnimeEpisodeNotify(episodeContext.value.id, payload.epNo, false)
      }
      ElMessage.success('添加成功')
    } else {
      await updateVideoEpisode(episodeForm.id, payload)
      if (!episodeForm.schedulePublish && payload.sendNotify && payload.status === 1) {
        await resendAnimeEpisodeNotify(episodeContext.value.id, payload.epNo, false)
      }
      ElMessage.success('更新成功')
    }
    episodeDialogVisible.value = false
    fetchEpisodeList(episodeContext.value.id)
  } catch (e) {
    console.error('保存分集失败', e)
    ElMessage.error(e?.message || '保存失败')
  }
}

async function resendEpisodeNotify(row) {
  if (!episodeContext.value || !row?.epNo) return
  try {
    await resendAnimeEpisodeNotify(episodeContext.value.id, row.epNo, true)
    ElMessage.success(`第${row.epNo}话通知已重发`)
  } catch (e) {
    console.error('重发分集通知失败', e)
    ElMessage.error(e?.message || '重发通知失败')
  }
}

async function deleteEpisode(row) {
  try {
    await ElMessageBox.confirm(`确定删除第${row.epNo}话吗？`, '提示', { type: 'warning' })
    await deleteVideoEpisode(row.id)
    ElMessage.success('删除成功')
    fetchEpisodeList(episodeContext.value.id)
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除分集失败', e)
      ElMessage.error(e?.message || '删除失败')
    }
  }
}

/* 媒资管理（保持） */
const mediaDialogVisible = ref(false)
const mediaContext = ref(null)
const mediaTable = ref([])
const mediaLoading = ref(false)
const mediaFormVisible = ref(false)
const mediaFormMode = ref('create')
const mediaForm = reactive({
  id: null,
  quality: '',
  url: '',
  codec: '',
  bitrateKbps: 0,
  status: 1,
  sendNotify: true,
})

async function openMediaDialog(episodeRow) {
  mediaContext.value = episodeRow
  mediaDialogVisible.value = true
  await fetchMediaList()
  startTranscodePolling()
}
async function fetchMediaList() {
  if (!episodeContext.value || !mediaContext.value) return
  mediaLoading.value = true
  try {
    const list = await getVideoMediaList(episodeContext.value.id, mediaContext.value.id)
    const seenQuality = new Set()
    const seenFallback = new Set()
    const normalizedList = Array.isArray(list) ? list : []
    const unique = []
    normalizedList.forEach((item) => {
      const qualityKey = (item?.quality || '').toString().trim().toUpperCase()
      if (qualityKey) {
        if (seenQuality.has(qualityKey)) return
        seenQuality.add(qualityKey)
      } else {
        const fallbackKey = item?.id ?? `${item?.url || ''}-${item?.quality || ''}`
        if (seenFallback.has(fallbackKey)) return
        seenFallback.add(fallbackKey)
      }
      unique.push({ ...item, displayUrl: toAbsoluteUrl(item?.url) })
    })
    mediaTable.value = unique
  } catch (e) {
    console.error('获取媒资失败', e)
    ElMessage.error(e?.message || '获取媒资失败')
  } finally {
    mediaLoading.value = false
  }
}
const videoUploadLoading = ref(false)
const uploadPercentMedia = ref(0)
const pendingMediaFile = ref(null)
const pendingMediaFileName = ref('')
const pendingMediaMeta = ref(null)
const transcodeProgress = ref([])
const transcodePollingTimer = ref(null)
const transcodeEmptyCount = ref(0)
const mediaDropActive = ref(false)

function beforeMediaFileSelect() {
  pendingMediaMeta.value = null
  return true
}

async function acceptMediaFile(file) {
  if (!file) return false
  if (!file.type?.startsWith('video/')) {
    ElMessage.error('仅支持视频文件')
    return false
  }
  pendingMediaFile.value = file
  pendingMediaFileName.value = file.name
  pendingMediaMeta.value = await extractVideoMeta(file)

  if (pendingMediaMeta.value?.qualityLabel) {
    mediaForm.quality = pendingMediaMeta.value.qualityLabel
  }
  if (pendingMediaMeta.value?.codec) {
    mediaForm.codec = pendingMediaMeta.value.codec
  }
  return false
}

async function onMediaUploadSelected(uploadFile) {
  const file = uploadFile?.raw || uploadFile
  return acceptMediaFile(file)
}

async function handleMediaDrop(event) {
  event.preventDefault()
  mediaDropActive.value = false
  const file = event?.dataTransfer?.files?.[0]
  if (!file) return
  await acceptMediaFile(file)
}

async function uploadSelectedMedia() {
  if (!episodeContext.value || !mediaContext.value) return ElMessage.warning('请先选择分集')
  if (!pendingMediaFile.value) return ElMessage.warning('请先选择要上传的视频文件')

  videoUploadLoading.value = true
  uploadPercentMedia.value = 0
  try {
    const meta = pendingMediaMeta.value || await extractVideoMeta(pendingMediaFile.value)
    const normalizedDuration = Number.isFinite(meta?.duration)
        ? Math.max(0, Math.round(meta.duration))
        : 0
    const quality = mediaForm.quality || meta?.qualityLabel || '1080P'
    const res = await uploadVideoFile({
      file: pendingMediaFile.value,
      animeId: episodeContext.value.id,
      episodeNo: mediaContext.value.epNo,
      quality,
      durationSeconds: normalizedDuration,
      onProgress: (p) => {
        uploadPercentMedia.value = p
      },
    })
    if (res?.code && res.code !== 200) throw new Error(res.message || '上传失败')
    const url = res?.data ?? ''
    if (url) {
      mediaForm.url = url
      if (quality) mediaForm.quality = quality
      if (meta?.codec) mediaForm.codec = meta.codec

      let successMsg = '上传成功'
      if (mediaContext.value?.id) {
        try {
          await updateVideoEpisode(mediaContext.value.id, { durationSeconds: normalizedDuration })
          const list = Array.isArray(episodeTable.value) ? episodeTable.value : []
          const target = list.find(ep => ep.id === mediaContext.value.id)
          if (target) target.duration = normalizedDuration
          mediaContext.value.duration = normalizedDuration
          mediaContext.value.durationSeconds = normalizedDuration
          if (episodeContext.value?.id) {
            await fetchEpisodeList(episodeContext.value.id)
          }
          if (normalizedDuration > 0) {
            successMsg = '上传成功，已同步分集时长'
          }
        } catch (updateErr) {
          console.error('更新分集时长失败', updateErr)
          ElMessage.warning('上传成功，但更新分集时长失败')
        }
      }
      ElMessage.success(successMsg)
    }
    uploadPercentMedia.value = 100
    await fetchMediaList()
    startTranscodePolling(true)
  } catch (e) {
    console.error('上传视频失败', e)
    ElMessage.error(e?.message || '上传失败')
  } finally {
    videoUploadLoading.value = false
    pendingMediaFile.value = null
    pendingMediaFileName.value = ''
    pendingMediaMeta.value = null
    setTimeout(() => { uploadPercentMedia.value = 0 }, 800)
  }
}

function normalizeProgress(val) {
  const n = Number(val)
  if (!Number.isFinite(n)) return 0
  if (n < 0) return 0
  if (n > 100) return 100
  return n
}

function progressStatusText(item) {
  if (!item) return ''
  if (item.status === 'success') return item.message || '转码完成'
  if (item.status === 'failed') return item.message || '转码失败'
  if (item.status === 'pending') return '等待转码'
  return item.message || '转码中'
}

function progressStatusType(item) {
  if (!item) return undefined
  if (item.status === 'failed') return 'exception'
  if (item.status === 'success') return 'success'
  return undefined
}

async function fetchTranscodeProgress() {
  if (!episodeContext.value) return
  try {
    const list = await getTranscodeProgress(episodeContext.value.id, mediaContext.value?.id)
    const normalized = Array.isArray(list) ? list : []
    transcodeProgress.value = normalized
    if (!normalized.length) {
      transcodeEmptyCount.value += 1
    } else {
      transcodeEmptyCount.value = 0
    }
    const allDone = normalized.length > 0 && normalized.every(item => item.status === 'success' || item.status === 'failed')
    if (allDone || transcodeEmptyCount.value > 5) {
      stopTranscodePolling()
    }
  } catch (err) {
    console.error('获取转码进度失败', err)
  }
}

function startTranscodePolling(force = false) {
  if (!mediaDialogVisible.value) return
  if (transcodePollingTimer.value && !force) return
  stopTranscodePolling()
  transcodeEmptyCount.value = 0
  fetchTranscodeProgress()
  transcodePollingTimer.value = setInterval(fetchTranscodeProgress, 2000)
}

function stopTranscodePolling() {
  if (transcodePollingTimer.value) {
    clearInterval(transcodePollingTimer.value)
    transcodePollingTimer.value = null
  }
}
function openMediaForm(mode, row) {
  mediaFormMode.value = mode
  pendingMediaFile.value = null
  pendingMediaFileName.value = ''
  pendingMediaMeta.value = null
  if (mode === 'edit' && row) {
    Object.assign(mediaForm, {
      id: row.id,
      quality: row.quality,
      url: row.url,
      codec: row.codec,
      bitrateKbps: row.bitrateKbps,
      status: row.status ?? 1,
      sendNotify: true,
    })
  } else {
    Object.assign(mediaForm, {
      id: null,
      quality: '1080P',
      url: '',
      codec: '',
      bitrateKbps: 0,
      status: 1,
      sendNotify: true,
    })
  }
  mediaFormVisible.value = true
}
async function saveMedia() {
  if (!episodeContext.value || !mediaContext.value) return
  const payload = {
    quality: mediaForm.quality,
    url: mediaForm.url,
    codec: mediaForm.codec,
    bitrateKbps: mediaForm.bitrateKbps,
    status: mediaForm.status,
    episodeId: mediaContext.value.id,
  }
  try {
    if (mediaFormMode.value === 'create') {
      await addVideoMedia(episodeContext.value.id, payload)
      ElMessage.success('添加成功')
    } else {
      await updateVideoMedia(mediaForm.id, payload)
      ElMessage.success('更新成功')
    }
    mediaFormVisible.value = false
    fetchMediaList()
    fetchEpisodeList(episodeContext.value.id)
  } catch (e) {
    console.error('保存媒资失败', e)
    ElMessage.error(e?.message || '保存失败')
  }
}
async function deleteMediaRow(row) {
  try {
    await ElMessageBox.confirm(`确定删除清晰度 ${row.quality} 的媒资吗？`, '提示', { type: 'warning' })
    await deleteVideoMedia(row.id)
    ElMessage.success('删除成功')
    fetchMediaList()
    fetchEpisodeList(episodeContext.value.id)
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除媒资失败', e)
      ElMessage.error(e?.message || '删除失败')
    }
  }
}

/* ───────────────── 监听与清理 ───────────────── */
watch(() => form.coverUrl, (val) => {
  if (val && !videoCoverBlob.value) videoCoverPreview.value = toAbsoluteUrl(val)
})
watch(() => form.animeId, (id) => {
  if (id) ensureAnimeOption(id, form.title)
})
watch(episodeDrawerVisible, (visible) => {
  if (visible) {
    initEpisodeSortable()
  } else {
    destroyEpisodeSortable()
  }
})
watch(mediaDialogVisible, (visible) => {
  if (visible) {
    startTranscodePolling(true)
  } else {
    stopTranscodePolling()
    transcodeProgress.value = []
    transcodeEmptyCount.value = 0
    uploadPercentMedia.value = 0
  }
})
watch(episodeTable, () => {
  if (episodeDrawerVisible.value) {
    initEpisodeSortable()
  }
})
watch([currentPage, pageSize], () => { fetchVideos() })
watch(dialogVisible, (visible) => {
  if (!visible) {
    videoCoverBlob.value = null
    if (videoCoverObjectUrl) {
      URL.revokeObjectURL(videoCoverObjectUrl)
      videoCoverObjectUrl = ''
    }
  }
})
onBeforeUnmount(() => {
  if (videoCoverObjectUrl) {
    URL.revokeObjectURL(videoCoverObjectUrl)
    videoCoverObjectUrl = ''
  }
  destroyEpisodeSortable()
  stopTranscodePolling()
})

/* ───────────────── 首次加载 ───────────────── */
fetchVideos()
</script>



<style scoped>
@import '@/assets/styles/admin-action-btn.css';
.video-manage {
  padding: 10px;
}

/* 可选：让拖拽区域舒服点 */
.video-dragger :deep(.el-upload-dragger){
  width:100%;
  padding:28px 0;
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

.episode-toolbar {
  margin-bottom: 12px;
}

.quality-tag {
  margin-right: 6px;
}

.episode-drag-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.episode-drag-handle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  color: #909399;
  font-size: 18px;
  user-select: none;
}

.episode-drag-handle:hover {
  color: var(--el-color-primary);
}

.episode-drag-handle:active {
  cursor: grabbing;
}

.episode-no {
  min-width: 32px;
}

:deep(.episode-drag-ghost) {
  opacity: 0.6;
  background-color: var(--el-color-primary-light-9);
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
}

.form-grid .full {
  grid-column: 1 / -1;
}

.media-upload-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.media-drop-zone {
  margin-top: 8px;
  padding: 10px 14px;
  border: 1px dashed var(--el-color-primary);
  border-radius: 8px;
  color: #606266;
  background-color: var(--el-color-primary-light-9);
  transition: all .2s ease;
}

.media-drop-zone.is-active {
  background-color: var(--el-color-primary-light-8);
  color: var(--el-color-primary);
}

.media-upload {
  width: 260px;
}

.media-upload .upload-icon {
  font-size: 26px;
  color: var(--el-color-primary);
}

.media-upload-file {
  display: flex;
  align-items: center;
  gap: 8px;
}

.upload-action-btn {
  height: 40px;
}

.media-progress {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.progress-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.progress-label {
  font-size: 13px;
  color: #606266;
  display: flex;
  align-items: center;
  gap: 8px;
}

.progress-status {
  font-size: 12px;
  color: #909399;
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
  font-size: 32px;
  color: #c0c4cc;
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

.media-url {
  word-break: break-all;
  font-family: monospace;
}

.video-manage :deep(.el-table__cell) {
  padding: 0 16px;
}

.video-row {
  display: flex;
  gap: 18px;
  padding: 16px 10px;
  position: relative;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
  background: #fff;
}

.video-row + .video-row {
  border-top: 1px solid #f1f2f3;
}

.video-row.is-hover {
  box-shadow: 0 10px 24px rgba(15, 15, 15, 0.12);
  transform: translateY(-2px);
}

.thumb-wrap {
  position: relative;
  flex: 0 0 220px;
  max-width: 220px;
}

.video-thumb {
  width: 100%;
  height: 124px;
  border-radius: 12px;
  overflow: hidden;
  background-color: #111;
}

.video-thumb :deep(img) {
  object-fit: cover;
}

.video-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-right: 12px;
}

.video-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.video-title {
  font-size: 17px;
  font-weight: 600;
  color: #0f0f0f;
  line-height: 1.4;
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.video-sub {
  font-size: 13px;
  color: #606266;
}

.video-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  font-size: 13px;
  color: #4a4a4a;
}

.video-meta-item {
  line-height: 1.6;
}

.episode-form-hint {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}

.episode-schedule-tag {
  margin-left: 8px;
}

</style>
