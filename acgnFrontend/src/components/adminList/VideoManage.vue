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

    <el-table :data="tableData" border stripe v-loading="isLoading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column label="封面" width="120">
        <template #default="scope">
          <el-image :src="scope.row.cover" fit="cover" style="width: 160px; height: 90px;" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="180" />
      <!-- 已删除【来源】列 -->
      <el-table-column prop="seriesType" label="系列类型" width="120">
        <template #default="scope">
          {{ seriesTypeMap[scope.row.seriesType] || scope.row.seriesType || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="durationSeconds" label="时长(s)" width="100" />
      <el-table-column prop="status" label="状态" width="120" />
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="openEpisodeDrawer(scope.row)">分集管理</el-button>
          <el-button type="primary" size="small" @click="openEditDialog(scope.row)">编辑</el-button>
          <el-button type="danger" size="small" @click="deleteVideoRow(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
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
          <el-form-item label="关联番剧" class="full">
            <el-select
                v-model="form.animeId"
                placeholder="选择番剧"
                filterable
                remote
                reserve-keyword
                :remote-method="loadAnimeOptions"
                :loading="animeOptionLoading"
            >
              <el-option v-for="item in animeOptions" :key="item.id" :label="item.title" :value="item.id" />
            </el-select>
          </el-form-item>

          <el-form-item label="标题">
            <el-input v-model="form.title" />
          </el-form-item>

          <el-form-item label="状态">
            <el-select v-model="form.status">
              <el-option v-for="item in statusOptions" :key="item.value" :value="item.value" :label="item.label" />
            </el-select>
          </el-form-item>

<!--          &lt;!&ndash; 封面裁剪（保留） &ndash;&gt;-->
<!--          <el-form-item label="封面" class="full">-->
<!--            <div class="cover-upload">-->
<!--              <div class="cover-box" @click="openVideoCoverCropper">-->
<!--                <img v-if="videoCoverPreview" :src="videoCoverPreview" alt="video-cover" class="cover-preview" />-->
<!--                <div v-else class="cover-placeholder">+</div>-->
<!--              </div>-->
<!--              <div class="cover-actions">-->
<!--                <el-button size="small" @click.prevent="triggerVideoCoverSelect">选择图片</el-button>-->
<!--                <el-button size="small" text v-if="videoCoverPreview || form.coverUrl" @click.prevent="clearVideoCover">清除</el-button>-->
<!--              </div>-->
<!--              <div class="cover-hint">建议使用16:9图片，点击预览可重新裁剪</div>-->
<!--              &lt;!&ndash; 删除了封面地址输入框 &ndash;&gt;-->
<!--              <input ref="videoCoverFileInputRef" type="file" accept="image/*" class="hidden-file" @change="onVideoCoverFileChange" />-->
<!--            </div>-->
<!--          </el-form-item>-->

          <!-- 移除【来源类型】 -->

          <el-form-item label="系列类型">
            <el-select v-model="form.seriesType">
              <el-option v-for="item in seriesTypeOptions" :key="item.value" :value="item.value" :label="item.label" />
            </el-select>
          </el-form-item>

          <!-- 移除了手动输入【视频时长(s)】 -->

          <el-form-item label="分辨率">
            <el-input v-model="form.resolution" placeholder="1080P" />
          </el-form-item>

          <!-- 新增：上传视频（自动读取时长） -->
          <el-form-item label="上传视频" class="full">
            <VideoUploadPanel
                :anime-id="form.animeId"
                v-model:defaultEpisodeNo="form.episodeNo"
                default-quality="1080P"
            />
          </el-form-item>


          <!-- 默认播放地址保留为只读（由上面上传回填）；若不需要可删除此项 -->
          <el-form-item label="默认播放地址" class="full">
            <el-input v-model="form.videoUrl" placeholder="/videos/..." readonly />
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
      <el-table :data="episodeTable" border stripe v-loading="episodeLoading">
        <el-table-column prop="epNo" label="集数" width="80" />
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="duration" label="时长(s)" width="100" />
        <el-table-column prop="publishTime" label="发布时间" width="180" />
        <el-table-column label="清晰度" width="160">
          <template #default="scope">
            <el-tag v-for="src in scope.row.sources" :key="src.id" class="quality-tag">{{ src.quality }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openEpisodeDialog('edit', scope.row)">编辑</el-button>
            <el-button type="primary" size="small" @click="openMediaDialog(scope.row)">媒资</el-button>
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
        <el-form-item label="时长(s)">
          <el-input-number v-model="episodeForm.durationSeconds" :min="0" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker v-model="episodeForm.publishTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="episodeForm.status" :active-value="1" :inactive-value="0" />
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
        <el-table-column prop="bitrateKbps" label="码率(kbps)" width="140" />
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
            <el-input v-model="mediaForm.quality" placeholder="1080P" />
          </el-form-item>
          <el-form-item label="播放地址">
            <el-input v-model="mediaForm.url" placeholder="/videos/...">
              <template #append>
                <el-button text type="primary" :loading="videoUploadLoading" @click.prevent="triggerVideoUpload">上传视频</el-button>
              </template>
            </el-input>
            <input ref="videoFileInputRef" type="file" accept="video/*" class="hidden-file" @change="onVideoFileChange" />
          </el-form-item>
          <el-form-item label="编码">
            <el-input v-model="mediaForm.codec" />
          </el-form-item>
          <el-form-item label="码率">
            <el-input-number v-model="mediaForm.bitrateKbps" :min="0" />
          </el-form-item>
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
  </div>
</template>


<script setup>
import { ref, reactive, watch, onBeforeUnmount } from 'vue'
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
  deleteVideoEpisode,
  getVideoMediaList,
  addVideoMedia,
  updateVideoMedia,
  deleteVideoMedia,
  getContentMeta,
  uploadCover,
  uploadVideoFile,
  toAbsoluteUrl,
  getAnimeList,
} from '@/js/animeApi.js'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import VideoUploadPanel from "@/components/video/VideoUploadPanel.vue";


/* ───────────────── 筛选与列表 ───────────────── */
const keyword = ref('')
const statusFilter = ref()
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const isLoading = ref(false)

/* ───────────────── 选项 ───────────────── */
const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '上线', value: 1 },
  { label: '下架', value: 3 },
]
const seriesTypeOptions = [
  { label: '单集', value: 0 },
  { label: '系列', value: 1 },
]
const seriesTypeMap = { 0: '单集', 1: '系列' }

/* ───────────────── 弹窗表单（添加/编辑视频） ───────────────── */
const dialogVisible = ref(false)
const dialogMode = ref('create')
const form = reactive({
  id: null,
  animeId: null,
  title: '',
  coverUrl: '',
  status: 1,
  seriesType: 0,
  durationSeconds: 0, // 由上传视频自动回填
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
    tableData.value = items
    total.value = totalCount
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
      title: detail?.title || meta?.title || '',
      coverUrl: meta?.raw?.coverUrl || meta?.coverUrl || '',
      status: meta?.raw?.status ?? row.statusCode ?? 1,
      seriesType: detail?.seriesType ?? row.seriesType ?? 0,
      durationSeconds: detail?.durationSeconds ?? row.durationSeconds ?? 0,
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

/* ───────────── 添加/编辑弹窗内：上传视频（按钮 + 隐藏 input） ───────────── */
const createVideoQuality = ref('1080P')
const videoFileInputInCreateRef = ref(null)
const videoUploadLoadingCreate = ref(false)
const uploadPercentCreate = ref(0)

function triggerVideoUploadInCreate() {
  if (!form.animeId) return ElMessage.warning('请先选择关联番剧')
  if (!createVideoQuality.value) return ElMessage.warning('请先选择清晰度')
  videoFileInputInCreateRef.value?.click()
}

async function onVideoFileChangeInCreate(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return
  if (!file.type?.startsWith('video/')) {
    ElMessage.error('仅支持视频文件')
    return
  }

  videoUploadLoadingCreate.value = true
  uploadPercentCreate.value = 0
  try {
    const sec = await extractVideoDuration(file)
    const res = await uploadVideoFile({
      file,
      animeId: form.animeId,   // 即 contentId
      episodeNo: 1,            // 单集默认第1集（系列视频建议走分集-媒资）
      quality: createVideoQuality.value,
      onProgress: (p) => (uploadPercentCreate.value = p),
    })
    if (res?.code && res.code !== 200) throw new Error(res.message || '上传失败')
    const url = res?.data ?? ''
    if (url) {
      form.videoUrl = url          // 回填相对路径
      form.durationSeconds = Number.isFinite(sec) ? sec : 0
      ElMessage.success('上传成功，已自动获取视频时长')
    }
  } catch (err) {
    console.error('上传视频失败', err)
    ElMessage.error(err?.message || '上传失败')
  } finally {
    videoUploadLoadingCreate.value = false
    setTimeout(() => (uploadPercentCreate.value = 0), 600)
  }
}

/* ───────────────── 保存视频 ───────────────── */
async function saveVideo() {
  if (!form.title) return ElMessage.warning('请填写标题信息')
  if (!form.animeId) return ElMessage.warning('请选择关联番剧')

  const payload = {
    title: form.title,
    coverUrl: form.coverUrl,
    status: form.status,
    seriesType: form.seriesType,
    durationSeconds: form.durationSeconds, // 由上传回填
    resolution: form.resolution,
    videoUrl: form.videoUrl,
    contentId: form.animeId,
    sourceType: 0,
  }

  try {
    // 先上传封面（如果剪裁了新的）
    if (videoCoverBlob.value) {
      const blob = videoCoverBlob.value
      const ext = blob.type === 'image/png' ? 'png' : 'jpg'
      const fileNameBase = sanitizeFileName(form.title || `video-${form.id || ''}`)
      const file = new File([blob], `${fileNameBase || 'video-cover'}.${ext}`, { type: blob.type })
      const res = await uploadCover({ file, type: 'video', contentId: form.animeId, title: form.title })
      if (res?.code && res.code !== 200) throw new Error(res.message || '封面上传失败')
      const url = res?.data ?? ''
      if (url) {
        form.coverUrl = url
        payload.coverUrl = url
        setVideoCoverPreview(url)
      }
      videoCoverBlob.value = null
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

/* ───────────────── 删除视频 ───────────────── */
async function deleteVideoRow(row) {
  try {
    await ElMessageBox.confirm(`确定删除视频【${row.title}】吗？`, '提示', { type: 'warning' })
    await deleteVideo(row.id)
    ElMessage.success('删除成功')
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

async function openEpisodeDrawer(row) {
  episodeContext.value = row
  episodeDrawerVisible.value = true
  await fetchEpisodeList(row.id)
}
async function fetchEpisodeList(videoId) {
  episodeLoading.value = true
  try {
    const episodes = await getAnimeEpisodes(videoId)
    episodeTable.value = Array.isArray(episodes) ? episodes : []
  } catch (e) {
    console.error('获取分集失败', e)
    ElMessage.error(e?.message || '获取分集失败')
  } finally {
    episodeLoading.value = false
  }
}

const episodeDialogVisible = ref(false)
const episodeDialogMode = ref('create')
const episodeForm = reactive({
  id: null,
  epNo: 1,
  title: '',
  durationSeconds: 0,
  publishTime: '',
  status: 1,
})

function openEpisodeDialog(mode, row) {
  episodeDialogMode.value = mode
  if (mode === 'edit' && row) {
    Object.assign(episodeForm, {
      id: row.id,
      epNo: row.epNo,
      title: row.title,
      durationSeconds: row.duration,
      publishTime: row.publishTime || '',
      status: row.status ?? 1,
    })
  } else {
    Object.assign(episodeForm, {
      id: null,
      epNo: episodeTable.value.length + 1,
      title: '',
      durationSeconds: 0,
      publishTime: '',
      status: 1,
    })
  }
  episodeDialogVisible.value = true
}

async function saveEpisode() {
  if (!episodeContext.value) return
  const payload = {
    epNo: episodeForm.epNo,
    title: episodeForm.title,
    durationSeconds: episodeForm.durationSeconds,
    publishTime: episodeForm.publishTime || null,
    status: episodeForm.status,
  }
  try {
    if (episodeDialogMode.value === 'create') {
      await addVideoEpisode(episodeContext.value.id, payload)
      ElMessage.success('添加成功')
    } else {
      await updateVideoEpisode(episodeForm.id, payload)
      ElMessage.success('更新成功')
    }
    episodeDialogVisible.value = false
    fetchEpisodeList(episodeContext.value.id)
  } catch (e) {
    console.error('保存分集失败', e)
    ElMessage.error(e?.message || '保存失败')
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
})

async function openMediaDialog(episodeRow) {
  mediaContext.value = episodeRow
  mediaDialogVisible.value = true
  await fetchMediaList()
}
async function fetchMediaList() {
  if (!episodeContext.value || !mediaContext.value) return
  mediaLoading.value = true
  try {
    const list = await getVideoMediaList(episodeContext.value.id, mediaContext.value.id)
    mediaTable.value = (Array.isArray(list) ? list : []).map(item => ({
      ...item,
      displayUrl: toAbsoluteUrl(item.url),
    }))
  } catch (e) {
    console.error('获取媒资失败', e)
    ElMessage.error(e?.message || '获取媒资失败')
  } finally {
    mediaLoading.value = false
  }
}
const videoFileInputRef = ref(null)
const videoUploadLoading = ref(false)
function triggerVideoUpload() {
  if (!episodeContext.value || !mediaContext.value) return ElMessage.warning('请先选择分集')
  videoFileInputRef.value?.click()
}
async function onVideoFileChange(event) {
  const file = event.target.files && event.target.files[0]
  event.target.value = ''
  if (!file) return
  if (!episodeContext.value || !mediaContext.value) return ElMessage.warning('请先选择分集')

  videoUploadLoading.value = true
  try {
    const res = await uploadVideoFile({
      file,
      animeId: episodeContext.value.id,
      episodeNo: mediaContext.value.epNo,
      quality: mediaForm.quality,
    })
    if (res?.code && res.code !== 200) throw new Error(res.message || '上传失败')
    const url = res?.data ?? ''
    if (url) {
      mediaForm.url = url
      ElMessage.success('上传成功')
    }
  } catch (e) {
    console.error('上传视频失败', e)
    ElMessage.error(e?.message || '上传失败')
  } finally {
    videoUploadLoading.value = false
  }
}
function openMediaForm(mode, row) {
  mediaFormMode.value = mode
  if (mode === 'edit' && row) {
    Object.assign(mediaForm, {
      id: row.id,
      quality: row.quality,
      url: row.url,
      codec: row.codec,
      bitrateKbps: row.bitrateKbps,
      status: row.status ?? 1,
    })
  } else {
    Object.assign(mediaForm, {
      id: null,
      quality: '1080P',
      url: '',
      codec: '',
      bitrateKbps: 0,
      status: 1,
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
})

/* ───────────────── 首次加载 ───────────────── */
fetchVideos()
</script>



<style scoped>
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
  text-align: right;
}

.episode-toolbar {
  margin-bottom: 12px;
}

.quality-tag {
  margin-right: 6px;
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
</style>
