<template>
  <div class="cover-uploader">
    <el-upload
        class="admin-cover-upload"
        drag
        :auto-upload="false"
        :show-file-list="false"
        accept="image/*"
        :on-change="onPick"
    >
      <div v-if="modelValue" class="admin-cover-preview-box">
        <img :src="modelValue" class="admin-cover-preview-img" />
        <div class="admin-cover-reupload-hint">拖拽或点击重新上传</div>
      </div>
      <div v-else class="admin-cover-placeholder">
        将图片拖到此处 或 点击上传
      </div>
    </el-upload>
    <div class="cover-actions">
      <el-button size="small" text v-if="modelValue" @click.prevent="emitClear">清除</el-button>
    </div>
    <div class="cover-tip">默认裁剪为 1:1，建议上传清晰方图</div>

    <!-- 裁剪弹窗 -->
    <el-dialog v-model="cropVisible" title="裁剪封面（1:1）" width="860px" destroy-on-close>
      <div class="crop-wrap">
        <img ref="imgRef" :src="tempUrl" class="crop-img" />
      </div>

      <template #footer>
        <div class="flex items-center justify-between w-full">
          <div class="flex gap-8">
            <el-button @click="rotate(-90)" :disabled="!cropper">左旋</el-button>
            <el-button @click="rotate(90)" :disabled="!cropper">右旋</el-button>
            <el-button @click="reset" :disabled="!cropper">重置</el-button>
          </div>
          <div class="flex gap-8">
            <el-button @click="closeCrop">取消</el-button>
            <el-button type="primary" :loading="uploading" @click="confirmCrop">{{ confirmLabel }}</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, nextTick, onBeforeUnmount, watch } from 'vue'
import { ElMessage } from 'element-plus'
import Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'
import { uploadMusicCover } from '@/api/adminMusicApi.js'
import '@/assets/styles/admin-card.css'

const props = defineProps({
  modelValue: { type: String, default: '' },
  pendingFile: { type: [File, Object, null], default: null },
  // 可选：外部传入上传函数（返回 { url } 或 url 字符串）
  uploader: { type: Function, default: null },
  maxSizeMB: { type: Number, default: 5 },
  deferUpload: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue', 'update:pendingFile'])

const confirmLabel = computed(() => (props.deferUpload ? '确认' : '确认并上传'))

const cropVisible = ref(false)
const tempUrl = ref('')
const imgRef = ref(null)
let cropper = null

const uploading = ref(false)

const revokeTempUrl = () => {
  if (tempUrl.value?.startsWith('blob:')) {
    URL.revokeObjectURL(tempUrl.value)
  }
}

const closeCrop = () => {
  cropVisible.value = false
}

const emitClear = () => {
  emit('update:modelValue', '')
  emit('update:pendingFile', null)
}

const validateFile = (raw) => {
  if (!raw) return false
  if (!raw.type?.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return false
  }
  const maxBytes = props.maxSizeMB * 1024 * 1024
  if (raw.size > maxBytes) {
    ElMessage.error(`图片不能超过 ${props.maxSizeMB}MB`)
    return false
  }
  return true
}

const onPick = async (file) => {
  const raw = file?.raw
  if (!validateFile(raw)) return

  revokeTempUrl()
  tempUrl.value = URL.createObjectURL(raw)
  cropVisible.value = true

  await nextTick()
  if (cropper) {
    cropper.destroy()
    cropper = null
  }
  cropper = new Cropper(imgRef.value, {
    aspectRatio: 1,
    viewMode: 1,
    autoCropArea: 1,
    responsive: true,
    background: false,
    movable: true,
    zoomable: true,
    rotatable: true,
  })
}

const rotate = (deg) => {
  if (!cropper) return
  cropper.rotate(deg)
}

const reset = () => {
  if (!cropper) return
  cropper.reset()
}

const confirmCrop = async () => {
  if (!cropper) return
  uploading.value = true
  try {
    const canvas = cropper.getCroppedCanvas({
      width: 800,
      height: 800,
      imageSmoothingEnabled: true,
      imageSmoothingQuality: 'high',
    })

    const blob = await new Promise((resolve) => {
      // canvas.toBlob 生成图片 Blob 再上传 :contentReference[oaicite:3]{index=3}
      canvas.toBlob((b) => resolve(b), 'image/jpeg', 0.9)
    })

    if (!blob) {
      ElMessage.error('裁剪失败')
      return
    }

    const croppedFile = new File([blob], `cover_${Date.now()}.jpg`, { type: 'image/jpeg' })
    if (props.deferUpload) {
      const previewUrl = URL.createObjectURL(croppedFile)
      emit('update:pendingFile', croppedFile)
      emit('update:modelValue', previewUrl)
      ElMessage.info('封面已暂存，请点击页面“保存”后才会正式生效')
      cropVisible.value = false
      return
    }
    const fn = props.uploader || uploadMusicCover
    const resp = await fn(croppedFile)

    const url = typeof resp === 'string' ? resp : (resp?.url || resp?.data?.url || resp?.data || '')
    if (!url) {
      ElMessage.error('上传失败：未返回封面地址')
      return
    }
    emit('update:modelValue', url)
    ElMessage.success('封面已更新')
    cropVisible.value = false
  } catch (e) {
    console.error(e)
    ElMessage.error(e?.message || '封面上传失败')
  } finally {
    uploading.value = false
  }
}

watch(cropVisible, (v) => {
  if (!v) {
    if (cropper) {
      cropper.destroy()
      cropper = null
    }
    revokeTempUrl()
    tempUrl.value = ''
  }
})

onBeforeUnmount(() => {
  if (cropper) cropper.destroy()
  revokeTempUrl()
})
</script>

<style scoped>
.cover-actions {
  margin-top: 8px;
}
.cover-tip {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}
.crop-wrap {
  width: 100%;
  min-height: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.crop-img {
  max-width: 100%;
  max-height: 70vh;
  display: block;
}
</style>
