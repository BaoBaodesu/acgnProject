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
      <el-table-column prop="enabled" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">
            {{ row.enabled === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="warning" @click="toggle(row)">
            {{ row.enabled === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form :model="form" label-width="90px">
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
              </div>
              <el-button text type="danger" @click="clearSelectedContent">清除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="跳转方式">
          <el-radio-group v-model="form.linkType">
            <el-radio :label="LINK_INTERNAL">站内内容</el-radio>
            <el-radio :label="LINK_EXTERNAL">站外链接</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="跳转链接">
          <div v-if="form.linkType === LINK_INTERNAL" class="text-sm text-gray-600">
            {{ form.linkTarget || '请选择站内内容后自动生成链接' }}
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
                <div class="el-upload__text">拖拽图片到此处，或 <em>点击上传</em></div>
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
            placeholder="不填则永久有效"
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

    <content-selector-dialog v-model="contentSelectVisible" @confirm="handleContentConfirm" />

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
import { nextTick, onMounted, ref, watch } from 'vue'
import Cropper from 'cropperjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import {
  getCarouselList,
  addCarouselItem,
  updateCarouselItem,
  deleteCarouselItem,
  toggleCarouselItem,
  uploadCarouselImage
} from '@/api/homeCarouselApi'
import { toAbsoluteUrl } from '@/api/animeApi'
import ContentSelectorDialog from '@/components/home/ContentSelectorDialog.vue'

const LINK_INTERNAL = 1
const LINK_EXTERNAL = 2
const IMAGE_TYPE_CONTENT = 1
const IMAGE_TYPE_UPLOAD = 2

const configId = ref(1)
const items = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新增轮播图')
const contentSelectVisible = ref(false)
const selectedContent = ref(null)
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
  linkType: LINK_INTERNAL,
  startTime: null,
  endTime: null
})

const resolveImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('blob:') || url.startsWith('data:')) return url
  return toAbsoluteUrl(url)
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getCarouselList(configId.value)
    if (res.code === 200) {
      items.value = res.data || []
    } else {
      ElMessage.error(res.message || '加载失败')
    }
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  dialogTitle.value = '新增轮播图'
  form.value = {
    id: null,
    title: '',
    customImageUrl: '',
    linkTarget: '',
    enabled: 1,
    contentId: null,
    contentType: null,
    linkType: LINK_INTERNAL,
    startTime: null,
    endTime: null
  }
  selectedContent.value = null
  imageSource.value = 'content'
  dialogVisible.value = true
}

const openEdit = (row) => {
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
    linkType: row.linkType || (row.linkTarget?.startsWith('http') ? LINK_EXTERNAL : LINK_INTERNAL),
    startTime: row.startTime || null,
    endTime: row.endTime || null
  }
  if (row.contentId) {
    selectedContent.value = {
      id: row.contentId,
      title: row.title,
      contentType: row.contentType,
      coverUrl: row.contentCoverUrl || row.displayImageUrl || row.customImageUrl
    }
  } else {
    selectedContent.value = null
  }
  const isContentCover = row.contentId && (!row.customImageUrl || row.customImageUrl === row.contentCoverUrl)
  imageSource.value = isContentCover ? 'content' : 'upload'
  dialogVisible.value = true
}

const submit = async () => {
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

const openContentSelect = () => {
  contentSelectVisible.value = true
}

const clearSelectedContent = () => {
  selectedContent.value = null
  form.value.contentId = null
  form.value.contentType = null
  if (imageSource.value === 'content') {
    form.value.customImageUrl = ''
  }
  if (form.value.linkType === LINK_INTERNAL) {
    form.value.linkTarget = ''
  }
}

const formatContentType = (type) => {
  const map = { 1: '番剧', 2: '视频', 3: '漫画', 4: '轻小说', 5: '游戏', 6: '音乐' }
  return map[type] || '未知'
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
  return `${base}/${content.id}`
}

const handleContentConfirm = (content) => {
  selectedContent.value = content
  form.value.contentId = content.id
  form.value.contentType = content.contentType
  if (!form.value.title) {
    form.value.title = content.title
  }
  if (form.value.linkType === LINK_INTERNAL) {
    form.value.linkTarget = buildInternalLink(content)
  }
  if (imageSource.value === 'content') {
    if (!content.coverUrl) {
      ElMessage.warning('该内容暂无封面，请上传自定义图片')
    }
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
</style>
