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
        将图片拖到此处，或点击上传
      </div>
    </el-upload>

    <div class="cover-actions">
      <el-button v-if="modelValue" size="small" text @click.prevent="emitClear">清除</el-button>
    </div>
    <div class="cover-tip">{{ tipText }}</div>

    <el-dialog v-model="cropVisible" :title="dialogTitle" width="860px" destroy-on-close>
      <div class="crop-wrap">
        <img ref="imgRef" :src="tempUrl" class="crop-img" />
      </div>

      <template #footer>
        <div class="crop-footer">
          <div class="crop-toolbar">
            <el-radio-group
              v-if="normalizedAspectRatios.length > 1"
              v-model="selectedAspectValue"
              size="small"
              class="ratio-switcher"
            >
              <el-radio-button
                v-for="item in normalizedAspectRatios"
                :key="item.value"
                :label="item.value"
              >
                {{ item.label }}
              </el-radio-button>
            </el-radio-group>
            <el-button @click="rotate(-90)" :disabled="!cropper">左旋</el-button>
            <el-button @click="rotate(90)" :disabled="!cropper">右旋</el-button>
            <el-button @click="reset" :disabled="!cropper">重置</el-button>
          </div>

          <div class="crop-toolbar">
            <el-button @click="closeCrop">取消</el-button>
            <el-button type="primary" :loading="uploading" @click="confirmCrop">{{ confirmLabel }}</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'
import { uploadMusicCover } from '@/api/adminMusicApi.js'
import '@/assets/styles/admin-card.css'

const props = defineProps({
  modelValue: { type: String, default: '' },
  pendingFile: { type: [File, Object, null], default: null },
  uploader: { type: Function, default: null },
  maxSizeMB: { type: Number, default: 5 },
  deferUpload: { type: Boolean, default: false },
  aspectRatios: {
    type: Array,
    default: () => [{ label: '1:1', value: '1:1', ratio: 1, width: 800, height: 800 }],
  },
})

const emit = defineEmits(['update:modelValue', 'update:pendingFile'])

const normalizedAspectRatios = computed(() => {
  const list = Array.isArray(props.aspectRatios) ? props.aspectRatios : []
  const normalized = list
    .map((item) => {
      const ratio = Number(item?.ratio)
      if (!Number.isFinite(ratio) || ratio <= 0) return null
      const width = Number(item?.width)
      const height = Number(item?.height)
      return {
        label: item?.label || item?.value || '1:1',
        value: item?.value || item?.label || '1:1',
        ratio,
        width: width > 0 ? width : Math.round(800 * ratio),
        height: height > 0 ? height : 800,
      }
    })
    .filter(Boolean)
  return normalized.length ? normalized : [{ label: '1:1', value: '1:1', ratio: 1, width: 800, height: 800 }]
})

const selectedAspectValue = ref(normalizedAspectRatios.value[0]?.value || '1:1')
const selectedAspect = computed(
  () => normalizedAspectRatios.value.find(item => item.value === selectedAspectValue.value) || normalizedAspectRatios.value[0]
)
const confirmLabel = computed(() => (props.deferUpload ? '确定' : '确定并上传'))
const dialogTitle = computed(() => `裁剪封面（${selectedAspect.value?.label || '1:1'}）`)
const tipText = computed(() => `支持裁剪为 ${normalizedAspectRatios.value.map(item => item.label).join(' / ')}，点击确定后才会生效`)

const cropVisible = ref(false)
const tempUrl = ref('')
const imgRef = ref(null)
const uploading = ref(false)
let cropper = null

const revokeTempUrl = () => {
  if (tempUrl.value?.startsWith('blob:')) {
    URL.revokeObjectURL(tempUrl.value)
  }
}

const destroyCropper = () => {
  if (cropper) {
    cropper.destroy()
    cropper = null
  }
}

const initCropper = () => {
  destroyCropper()
  if (!imgRef.value) return
  cropper = new Cropper(imgRef.value, {
    aspectRatio: selectedAspect.value?.ratio || 1,
    viewMode: 1,
    autoCropArea: 1,
    responsive: true,
    background: false,
    movable: true,
    zoomable: true,
    rotatable: true,
  })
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

  selectedAspectValue.value = normalizedAspectRatios.value[0]?.value || '1:1'
  revokeTempUrl()
  tempUrl.value = URL.createObjectURL(raw)
  cropVisible.value = true

  await nextTick()
  initCropper()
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
      width: selectedAspect.value?.width || 800,
      height: selectedAspect.value?.height || 800,
      imageSmoothingEnabled: true,
      imageSmoothingQuality: 'high',
    })

    const blob = await new Promise((resolve) => {
      canvas?.toBlob((fileBlob) => resolve(fileBlob), 'image/jpeg', 0.9)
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
      ElMessage.info('封面已暂存，点击保存后才会正式上传')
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
  } catch (error) {
    console.error(error)
    ElMessage.error(error?.message || '封面上传失败')
  } finally {
    uploading.value = false
  }
}

watch(selectedAspectValue, async () => {
  if (!cropVisible.value) return
  await nextTick()
  if (!cropper) {
    initCropper()
    return
  }
  cropper.setAspectRatio(selectedAspect.value?.ratio || 1)
})

watch(cropVisible, (visible) => {
  if (!visible) {
    destroyCropper()
    revokeTempUrl()
    tempUrl.value = ''
  }
})

onBeforeUnmount(() => {
  destroyCropper()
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

.crop-footer {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.crop-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.ratio-switcher {
  margin-right: 8px;
}
</style>
