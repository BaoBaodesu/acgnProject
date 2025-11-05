<template>
  <div class="video-upload-panel">
    <!-- 拖拽上传区 -->
    <el-upload
        class="upload-area"
        drag
        multiple={false}
        :auto-upload="false"
        :show-file-list="true"
        :on-change="handleFileChange"
        :on-remove="handleRemove"
        accept="video/*"
    >
      <i class="el-icon-upload"></i>
      <div class="el-upload__text">
        拖拽视频文件到此处，或点击选择
      </div>
      <template #tip>
        <div class="el-upload__tip">
          文件不会立即上传，点击“保存”后才会上传。
        </div>
      </template>
    </el-upload>

    <div v-if="fileName" class="pending-info">
      <el-tag type="info">已选：{{ fileName }}</el-tag>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from "vue"
import { ElMessage } from "element-plus"
import { uploadVideoFile } from "@/api/animeApi.js"

// Props：父组件传入的 animeId、集数、质量
const props = defineProps({
  animeId: Number,
  defaultEpisodeNo: Number,
  defaultQuality: { type: String, default: "1080P" },
})

// 传回挂起文件对象
const emit = defineEmits(["file-pending", "file-cleared"])

const pendingFile = ref(null)
const fileName = ref("")

// 用户选择文件（拖拽或点击）
function handleFileChange(file) {
  if (!file.raw) return
  if (!file.raw.type.startsWith("video/")) {
    ElMessage.error("仅支持视频文件")
    return
  }
  pendingFile.value = file.raw
  fileName.value = file.raw.name
  emit("file-pending", pendingFile.value)
}

// 删除文件
function handleRemove() {
  pendingFile.value = null
  fileName.value = ""
  emit("file-cleared")
}
</script>

<style scoped>
.upload-area {
  width: 100%;
}
.pending-info {
  margin-top: 10px;
}
</style>
