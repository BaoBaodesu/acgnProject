<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-4">
      <div class="flex items-center gap-3">
        <span class="text-lg font-semibold">轮播图管理</span>
        <el-input-number v-model="configId" :min="1" controls-position="right" />
        <el-button type="primary" @click="fetchList">加载</el-button>
      </div>
      <el-button type="success" @click="openCreate">新增轮播图</el-button>
    </div>

    <el-table :data="items" v-loading="loading" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="120" />
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column prop="displayImageUrl" label="封面" width="140">
        <template #default="{ row }">
          <img :src="resolveImageUrl(row.displayImageUrl || row.customImageUrl)" class="w-20 h-12 object-cover rounded" />
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="关联内容" min-width="260">
        <template #default="{ row }">
          <div class="text-sm">{{ row.contentTitle || '-' }}</div>
          <div class="text-xs text-gray-500">{{ formatContentType(row.contentType) }}</div>
          <div class="text-xs text-gray-400" v-if="row.episodeTitle">{{ row.episodeTitle }}</div>
          <div class="text-xs text-gray-400" v-if="row.chapterTitle">{{ row.chapterTitle }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="enabled" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">
            {{ row.enabled === 1 ? '上架' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="340">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" @click="moveCarousel(row.id, 'up')" :disabled="row.sortOrder === 1">上移</el-button>
          <el-button size="small" @click="moveCarousel(row.id, 'down')" :disabled="row.sortOrder === listTotal">下移</el-button>
          <el-button size="small" type="warning" @click="toggle(row)">
            {{ row.enabled === 1 ? '设为下架' : '设为上架' }}
          </el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="carousel-pagination">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :current-page="listPage"
        :page-size="listPageSize"
        :total="listTotal"
        @current-change="onPageChange"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="620px">
      <el-form :model="form" label-width="95px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>

        <el-form-item label="关联内容">
          <div class="flex flex-col gap-3 w-full">
            <el-button type="primary" plain @click="openContentSelect">选择内容</el-button>
            <div v-if="selectedContent" class="flex items-center gap-3 bg-gray-50 p-3 rounded-lg">
              <img
                :src="resolveImageUrl(selectedContent.coverUrl || form.customImageUrl)"
                class="w-20 h-12 object-cover rounded"
              />
              <div class="flex-1">
                <div class="font-medium text-gray-900">{{ selectedContent.title }}</div>
                <div class="text-xs text-gray-500">类型：{{ formatContentType(selectedContent.contentType) }}</div>
                <div class="text-xs text-gray-400" v-if="selectedSubContent">{{ selectedSubContent.label }}</div>
              </div>
              <el-button text type="danger" @click="clearSelectedContent">清除</el-button>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="分集/章节" v-if="needSubContentSelect">
          <el-select
            :model-value="subContentModelValue"
            @change="handleSubContentChange"
            placeholder="请选择分集/章节"
            clearable
            filterable
            class="w-full"
            :loading="subContentLoading"
          >
            <el-option
              v-for="item in subContentOptions"
              :key="String(item.value)"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="跳转方式">
          <el-radio-group v-model="form.linkType">
            <el-radio :label="LINK_INTERNAL">站内内容</el-radio>
            <el-radio :label="LINK_EXTERNAL">外部链接</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="跳转链接">
          <div v-if="form.linkType === LINK_INTERNAL" class="text-sm text-gray-600">
            {{ form.linkTarget || '选择站内内容后自动生成链接' }}
          </div>
          <el-input
            v-else
            v-model="form.linkTarget"
            placeholder="请输入站外链接，如 https://"
          />
        </el-form-item>

        <el-form-item label="图片来源">
          <el-radio-group v-model="imageSource">
            <el-radio label="content">使用内容封面</el-radio>
            <el-radio label="upload">上传图片</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="图片管理">
          <div class="flex flex-col gap-3 w-full">
            <div v-if="imageSource === 'content'" class="text-sm text-gray-600">
              {{ selectedContent?.coverUrl ? '已使用内容封面' : '请选择内容后自动填充封面' }}
            </div>
            <div v-else class="flex flex-col gap-2">
              <el-upload
                class="carousel-uploader"
                drag
                :auto-upload="false"
                :show-file-list="false"
                :on-change="handleUploadChange"
                accept="image/*"
              >
                <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
                <div class="el-upload__text">拖拽图片到此处，或<em>点击上传</em></div>
                <template #tip>
                  <div class="el-upload__tip">裁剪比例固定为 16:9</div>
                </template>
              </el-upload>
              <div v-if="form.customImageUrl" class="flex items-center gap-3">
                <img :src="resolveImageUrl(form.customImageUrl)" class="w-32 h-20 object-cover rounded" />
                <el-button text type="danger" @click="form.customImageUrl = ''">移除图片</el-button>
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="启用">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            placeholder="不填则立即生效"
            format="yyyy-MM-dd HH:mm"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="form.endTime"
            type="datetime"
            placeholder="不填则长期有效"
            format="yyyy-MM-dd HH:mm"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <content-selector-dialog
      v-model="contentSelectVisible"
      :selected-id="form.contentId"
      @confirm="handleContentConfirm"
    />

    <el-dialog v-model="cropperVisible" title="裁剪轮播图图片（16:9）" width="760px" destroy-on-close>
      <div v-if="cropperPreviewUrl" class="cropper-wrap">
        <img ref="cropperImgRef" :src="cropperPreviewUrl" class="cropper-img" @load="initCropper" />
      </div>
      <template #footer>
        <el-button @click="cancelCropper">取消</el-button>
        <el-button type="primary" @click="confirmCropUpload" :loading="uploading">裁剪并上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import Cropper from 'cropperjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import {
  getCarouselList,
  addCarouselItem,
  updateCarouselItem,
  deleteCarouselItem,
  toggleCarouselItem,
  uploadCarouselImage,
  moveCarouselItem
} from '@/api/homeCarouselApi'
import { toAbsoluteUrl, getAnimeEpisodes } from '@/api/animeApi'
import { getComicChapters } from '@/api/comicApi'
import { getNovelChapters } from '@/api/novelApi'
import ContentSelectorDialog from '@/components/home/ContentSelectorDialog.vue'

const LINK_INTERNAL = 1
const LINK_EXTERNAL = 2
const IMAGE_TYPE_CONTENT = 1
const IMAGE_TYPE_UPLOAD = 2

const configId = ref(1)
const items = ref([])
const loading = ref(false)
const listPage = ref(1)
const listPageSize = ref(10)
const listTotal = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('新增轮播图')
const contentSelectVisible = ref(false)
const selectedContent = ref(null)
const selectedSubContent = ref(null)
const subContentOptions = ref([])
const subContentLoading = ref(false)
const imageSource = ref('content')
const cropperVisible = ref(false)
const cropperImgRef = ref(null)
const cropperPreviewUrl = ref('')
const uploading = ref(false)
let cropperInstance = null
let cropperObjectUrl = ''

const form = ref({
  id: null,
  title: '',
  customImageUrl: '',
  linkTarget: '',
  enabled: 1,
  contentId: null,
  contentType: null,
  episodeId: null,
  chapterId: null,
  linkType: LINK_INTERNAL,
  startTime: null,
  endTime: null
})

const needSubContentSelect = computed(() => [1, 2, 3, 4].includes(Number(form.value.contentType)) && !!form.value.contentId)
const subContentModelValue = computed(() => (isEpisodeType(form.value.contentType) ? form.value.episodeId : form.value.chapterId))

const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('blob:') || url.startsWith('data:')) return url
  return toAbsoluteUrl(url)
}

const isEpisodeType = (contentType) => [1, 2].includes(Number(contentType))
const isChapterType = (contentType) => [3, 4].includes(Number(contentType))

const formatContentType = (type) => {
  const map = { 1: '番剧', 2: '视频', 3: '漫画', 4: '轻小说', 5: '游戏', 6: '音乐' }
  return map[type] || '未知'
}

const buildQuery = (params = {}) => {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== '') {
      query.append(key, String(value))
    }
  })
  const queryString = query.toString()
  return queryString ? `?${queryString}` : ''
}

const buildInternalLink = (content) => {
  const baseMap = {
    1: '/player',
    2: '/player',
    3: '/comic',
    4: '/novel',
    5: '/game',
    6: '/music'
  }
  const base = baseMap[content.contentType] || '/player'
  if (content.contentType === 6) {
    const albumId = content.albumId || content.album_id
    return albumId ? `${base}/album/${albumId}` : base
  }
  if (isEpisodeType(content.contentType)) {
    const episodeId = form.value.episodeId
    if (episodeId) {
      return `${base}/${content.id}${buildQuery({ episodeId })}`
    }
    return `${base}/${content.id}`
  }
  if (Number(content.contentType) === 3) {
    const chapterId = form.value.chapterId
    if (chapterId) {
      return `${base}/${content.id}/read${buildQuery({ chapterId })}`
    }
    return `${base}/${content.id}`
  }
  if (Number(content.contentType) === 4) {
    const chapterId = form.value.chapterId
    if (chapterId) {
      return `${base}/${content.id}/read${buildQuery({ chapterId })}`
    }
    return `${base}/${content.id}`
  }
  return `${base}/${content.id}`
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getCarouselList(configId.value, listPage.value, listPageSize.value)
    if (res.code === 200) {
      const data = res.data || {}
      const list = data.items ?? []
      items.value = list
      listTotal.value = Number(data.total) ?? 0
      if (list.length === 0 && listPage.value > 1) {
        listPage.value = 1
        return fetchList()
      }
    } else {
      ElMessage.error(res.message || '加载失败')
    }
  } finally {
    loading.value = false
  }
}

const onPageChange = (page) => {
  listPage.value = page
  fetchList()
}

const resetForm = () => {
  form.value = {
    id: null,
    title: '',
    customImageUrl: '',
    linkTarget: '',
    enabled: 1,
    contentId: null,
    contentType: null,
    episodeId: null,
    chapterId: null,
    linkType: LINK_INTERNAL,
    startTime: null,
    endTime: null
  }
  selectedContent.value = null
  selectedSubContent.value = null
  subContentOptions.value = []
  imageSource.value = 'content'
}

const openCreate = () => {
  dialogTitle.value = '新增轮播图'
  resetForm()
  dialogVisible.value = true
}

const openEdit = async (row) => {
  dialogTitle.value = '编辑轮播图'
  const isUploadImage = row.imageType === IMAGE_TYPE_UPLOAD
  const previewImage = isUploadImage ? row.customImageUrl || '' : row.contentCoverUrl || row.displayImageUrl || ''
  form.value = {
    id: row.id,
    title: row.title,
    customImageUrl: isUploadImage ? previewImage : '',
    linkTarget: row.linkTarget,
    enabled: row.enabled,
    contentId: row.contentId,
    contentType: row.contentType,
    episodeId: row.episodeId || null,
    chapterId: row.chapterId || null,
    linkType: row.linkType || (row.linkTarget?.startsWith('http') ? LINK_EXTERNAL : LINK_INTERNAL),
    startTime: row.startTime || null,
    endTime: row.endTime || null
  }
  if (row.contentId) {
    selectedContent.value = {
      id: row.contentId,
      title: row.contentTitle || row.title,
      contentType: row.contentType,
      coverUrl: row.contentCoverUrl || row.displayImageUrl || row.customImageUrl
    }
    await loadSubContentOptions(selectedContent.value)
    const subId = row.episodeId || row.chapterId
    if (subId) {
      const matched = subContentOptions.value.find((item) => String(item.value) === String(subId))
      selectedSubContent.value = matched || {
        value: subId,
        label: row.episodeTitle || row.chapterTitle || `ID ${subId}`
      }
    } else {
      selectedSubContent.value = null
    }
  } else {
    selectedContent.value = null
    selectedSubContent.value = null
    subContentOptions.value = []
  }
  const isContentCover = row.contentId && (!row.customImageUrl || row.customImageUrl === row.contentCoverUrl)
  imageSource.value = isContentCover ? 'content' : 'upload'
  dialogVisible.value = true
}

const findDuplicateSelection = () => {
  if (!form.value.contentId) return null
  const currentId = form.value.id ? String(form.value.id) : null
  const targetContentId = String(form.value.contentId)
  const type = Number(form.value.contentType)
  const targetEpisodeId = form.value.episodeId ? String(form.value.episodeId) : ''
  const targetChapterId = form.value.chapterId ? String(form.value.chapterId) : ''

  const duplicate = (items.value || []).find((item) => {
    if (currentId && String(item.id) === currentId) return false
    if (String(item.contentId || '') !== targetContentId) return false
    if (Number(item.contentType) !== type) return false
    if (isEpisodeType(type)) return String(item.episodeId || '') === targetEpisodeId
    if (isChapterType(type)) return String(item.chapterId || '') === targetChapterId
    return String(item.episodeId || '') === '' && String(item.chapterId || '') === ''
  })

  if (!duplicate) return null
  if (isEpisodeType(type)) return '同一内容的同一分集不能重复选择'
  if (isChapterType(type)) return '同一内容的同一章节不能重复选择'
  return '该内容已存在，不能重复选择'
}

const pickLatestSubContentOption = () => {
  if (!subContentOptions.value.length) return null
  return [...subContentOptions.value].sort((a, b) => {
    const orderA = Number(a.order ?? 0)
    const orderB = Number(b.order ?? 0)
    if (orderA !== orderB) return orderB - orderA
    return Number(b.value) - Number(a.value)
  })[0] || null
}

const ensureLatestSubContentSelected = async () => {
  if (!needSubContentSelect.value || !selectedContent.value) return
  if (isEpisodeType(form.value.contentType) && form.value.episodeId) return
  if (isChapterType(form.value.contentType) && form.value.chapterId) return
  if (!subContentOptions.value.length) {
    await loadSubContentOptions(selectedContent.value)
  }
  const latest = pickLatestSubContentOption()
  if (!latest) return
  handleSubContentChange(latest.value)
}

const submit = async () => {
  await ensureLatestSubContentSelected()
  const conflict = findDuplicateSelection()
  if (conflict) {
    ElMessage.error(conflict)
    return
  }
  const resolvedCustomImageUrl = imageSource.value === 'upload' ? form.value.customImageUrl : ''
  const payload = {
    id: form.value.id,
    configId: configId.value,
    title: form.value.title,
    customImageUrl: resolvedCustomImageUrl,
    linkTarget: form.value.linkTarget,
    enabled: form.value.enabled,
    imageType: imageSource.value === 'upload' ? IMAGE_TYPE_UPLOAD : IMAGE_TYPE_CONTENT,
    linkType: form.value.linkType,
    contentId: form.value.contentId,
    contentType: form.value.contentType,
    episodeId: form.value.episodeId || null,
    chapterId: form.value.chapterId || null,
    startTime: form.value.startTime || null,
    endTime: form.value.endTime || null
  }
  const res = form.value.id
    ? await updateCarouselItem(form.value.id, payload)
    : await addCarouselItem(payload)
  if (res.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchList()
  } else {
    ElMessage.error(res.message || '保存失败')
  }
}

const toggle = async (row) => {
  const res = await toggleCarouselItem(row.id)
  if (res.code === 200) {
    ElMessage.success('状态已更新')
    fetchList()
  } else {
    ElMessage.error(res.message || '操作失败')
  }
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该轮播图吗？', '提示', { type: 'warning' })
    const res = await deleteCarouselItem(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchList()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    // ignore
  }
}

const moveCarousel = async (id, direction) => {
  try {
    const res = await moveCarouselItem(id, direction)
    if (res.code === 200) {
      ElMessage.success('排序已更新')
      fetchList()
    } else {
      ElMessage.error(res.message || '排序失败')
    }
  } catch (error) {
    ElMessage.error('排序失败')
  }
}

const openContentSelect = () => {
  contentSelectVisible.value = true
}

const clearSelectedContent = () => {
  selectedContent.value = null
  selectedSubContent.value = null
  subContentOptions.value = []
  form.value.contentId = null
  form.value.contentType = null
  form.value.episodeId = null
  form.value.chapterId = null
  if (imageSource.value === 'content') {
    form.value.customImageUrl = ''
  }
  if (form.value.linkType === LINK_INTERNAL) {
    form.value.linkTarget = ''
  }
}

const handleContentConfirm = async (content) => {
  selectedContent.value = content
  selectedSubContent.value = null
  form.value.contentId = content.id
  form.value.contentType = content.contentType
  form.value.episodeId = null
  form.value.chapterId = null
  await loadSubContentOptions(content)
  await ensureLatestSubContentSelected()
  if (!form.value.title) {
    form.value.title = content.title
  }
  if (form.value.linkType === LINK_INTERNAL) {
    form.value.linkTarget = buildInternalLink(content)
  }
  if (imageSource.value === 'content' && !content.coverUrl) {
    ElMessage.warning('该内容暂无封面，请上传自定义图片')
  }
}

const loadSubContentOptions = async (content) => {
  subContentOptions.value = []
  if (!content || !content.id) return
  const type = Number(content.contentType)
  if (!isEpisodeType(type) && !isChapterType(type)) return
  try {
    subContentLoading.value = true
    if (isEpisodeType(type)) {
      const list = await getAnimeEpisodes(content.id)
      subContentOptions.value = (Array.isArray(list) ? list : []).map((item, index) => ({
        value: item.id,
        label: `第${item.epNo ?? index + 1}集${item.title ? ` · ${item.title}` : ''}`,
        order: item.epNo ?? index + 1
      }))
      return
    }
    if (type === 3) {
      const chapterRes = await getComicChapters(content.id, { page: 1, pageSize: 300 })
      const data = Array.isArray(chapterRes?.items) ? chapterRes.items : []
      subContentOptions.value = data.map((item, index) => ({
        value: item.chapterId ?? item.id,
        label: `第${item.chapterNo ?? index + 1}话${item.title ? ` · ${item.title}` : ''}`,
        order: item.chapterNo ?? index + 1
      }))
      return
    }
    const chapterRes = await getNovelChapters(content.id)
    const data = Array.isArray(chapterRes?.items) ? chapterRes.items : []
    subContentOptions.value = data.map((item, index) => ({
      value: item.chapterId ?? item.id,
      label: `第${item.chapterIndex ?? index + 1}章${item.title ? ` · ${item.title}` : ''}`,
      order: item.chapterIndex ?? index + 1
    }))
  } catch (error) {
    ElMessage.error('加载分集/章节失败')
  } finally {
    subContentLoading.value = false
  }
}

const handleSubContentChange = (value) => {
  const selected = subContentOptions.value.find((item) => String(item.value) === String(value))
  selectedSubContent.value = selected || null
  if (isEpisodeType(form.value.contentType)) {
    form.value.episodeId = value || null
    form.value.chapterId = null
  } else if (isChapterType(form.value.contentType)) {
    form.value.chapterId = value || null
    form.value.episodeId = null
  }
  if (form.value.linkType === LINK_INTERNAL && selectedContent.value) {
    form.value.linkTarget = buildInternalLink(selectedContent.value)
  }
}

const handleUploadChange = (file) => {
  const raw = file.raw
  if (!raw) return
  if (cropperObjectUrl) {
    URL.revokeObjectURL(cropperObjectUrl)
  }
  cropperObjectUrl = URL.createObjectURL(raw)
  cropperPreviewUrl.value = cropperObjectUrl
  cropperVisible.value = true
}

const initCropper = async () => {
  await nextTick()
  if (!cropperImgRef.value) return
  if (cropperInstance) {
    cropperInstance.destroy()
    cropperInstance = null
  }
  cropperInstance = new Cropper(cropperImgRef.value, {
    aspectRatio: 16 / 9,
    viewMode: 1,
    dragMode: 'move',
    autoCropArea: 1,
    background: false,
    guides: false,
    center: true,
    highlight: false,
    movable: true,
    zoomable: true,
    scalable: false,
    rotatable: false,
    responsive: true
  })
}

const cancelCropper = () => {
  cropperVisible.value = false
  destroyCropper()
}

const destroyCropper = () => {
  if (cropperInstance) {
    cropperInstance.destroy()
    cropperInstance = null
  }
  if (cropperObjectUrl) {
    URL.revokeObjectURL(cropperObjectUrl)
    cropperObjectUrl = ''
  }
  cropperPreviewUrl.value = ''
}

const confirmCropUpload = async () => {
  if (!cropperInstance) return
  try {
    uploading.value = true
    const canvas = cropperInstance.getCroppedCanvas({ width: 1600, height: 900 })
    if (!canvas) {
      ElMessage.error('裁剪失败，请重试')
      return
    }
    const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg'))
    if (!blob) {
      ElMessage.error('裁剪失败，请重试')
      return
    }
    const formData = new FormData()
    formData.append('file', blob, `carousel_${Date.now()}.jpg`)
    const res = await uploadCarouselImage(formData)
    if (res.code === 200) {
      form.value.customImageUrl = res.data
      imageSource.value = 'upload'
      ElMessage.success('图片上传成功')
      cropperVisible.value = false
      destroyCropper()
    } else {
      ElMessage.error(res.message || '图片上传失败')
    }
  } catch (error) {
    ElMessage.error('图片上传失败')
  } finally {
    uploading.value = false
  }
}

watch(imageSource, (val) => {
  if (val === 'content') {
    form.value.customImageUrl = ''
  }
})

watch(
  () => form.value.linkType,
  (val) => {
    if (val === LINK_INTERNAL && selectedContent.value) {
      form.value.linkTarget = buildInternalLink(selectedContent.value)
    }
  }
)

watch(cropperVisible, (val) => {
  if (!val) {
    destroyCropper()
  }
})

onMounted(fetchList)
</script>

<style scoped>
.cropper-wrap {
  width: 100%;
  max-height: 60vh;
  overflow: hidden;
}

.cropper-img {
  display: block;
  max-width: 100%;
}

.carousel-pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>

