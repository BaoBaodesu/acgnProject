<!-- src/components/VideoUploadPanel.vue -->
<template>
  <div class="yt-uploader">
    <div class="left">
      <!-- 拖拽上传区域 -->
      <el-upload
          class="dropzone"
          drag
          :auto-upload="false"
          :limit="1"
          :on-change="onFileChange"
          :before-upload="beforeUpload"
          :on-exceed="onExceed"
          accept=".mp4,.webm,.mov,.mkv,.m4v,.ts"
      >
        <el-icon class="drop-icon"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将视频文件拖拽到此处，或 <em>点击选择</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 MP4 / WebM / MOV / MKV 等常见格式，单文件最大 2GB（受后端配置限制）
          </div>
        </template>
      </el-upload>

      <!-- 预览与元信息 -->
      <div v-if="file" class="preview">
        <div class="file-meta">
          <div class="name" :title="file.name">{{ file.name }}</div>
          <div class="sub">
            <span>{{ prettySize(file.size) }}</span>
            <span v-if="durationSec !== null"> · 时长 {{ prettyDuration(durationSec) }}</span>
            <span v-if="videoResolution"> · 分辨率 {{ videoResolution }}</span>
          </div>
        </div>

        <video
            v-if="fileUrl"
            class="video"
            :src="fileUrl"
            controls
            @loadedmetadata="onMetaLoaded($event)"
        ></video>
      </div>
    </div>

    <div class="right">
      <div class="panel-title">视频详情</div>

      <!-- 关联内容与分集 -->
      <el-form :model="form" label-width="88px" class="meta-form">
        <el-form-item v-if="props.animeId == null" label="内容ID">
          <el-input v-model="form.animeId" placeholder="contentId / animeId" />
        </el-form-item>

        <el-form-item label="集数">
          <el-input-number v-model="form.episodeNo" :min="1" :step="1" controls-position="right" />
        </el-form-item>

        <el-form-item label="清晰度">
          <el-select v-model="form.quality" placeholder="选择清晰度" style="width: 180px">
            <el-option label="1080P" value="1080P" />
            <el-option label="720P" value="720P" />
            <el-option label="480P" value="480P" />
          </el-select>
        </el-form-item>

        <el-form-item label="备注">
          <el-input
              v-model="form.remark"
              placeholder="可填写来源信息或备注（可选）"
              type="textarea"
              :rows="2"
          />
        </el-form-item>

        <!-- 上传按钮与进度 -->
        <div class="actions">
          <el-button
              type="primary"
              :disabled="!file || uploading || !effectiveAnimeId"
              @click="handleUpload"
          >
            上传
          </el-button>
          <el-button :disabled="uploading && progress>0 && progress<100" @click="resetAll">
            重置
          </el-button>
        </div>

        <el-progress
            v-if="uploading || progress>0"
            :percentage="progress"
            :status="progress===100 ? 'success' : undefined"
            :stroke-width="14"
            class="pg"
        />

        <!-- 结果展示 -->
        <el-alert
            v-if="resultUrl"
            title="上传成功"
            type="success"
            show-icon
            :closable="false"
            class="mt8"
        >
          <template #default>
            <div class="result-line">
              访问路径：
              <code class="mono">{{ resultUrl }}</code>
              <el-button link type="primary" @click="copyUrl">复制</el-button>
            </div>
          </template>
        </el-alert>

        <el-alert
            v-if="errorMsg"
            :title="errorMsg"
            type="error"
            show-icon
            :closable="false"
            class="mt8"
        />
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onBeforeUnmount, computed } from "vue";
import { ElMessage } from "element-plus";
import { UploadFilled } from "@element-plus/icons-vue";
import request, { BASE_URL } from "@/api/request.js";


const effectiveAnimeId = computed(() => (props.animeId ?? form.animeId));

const props = defineProps({
  /** 预设的内容ID（可选），不传则手动填写 */
  animeId: { type: [Number, String], default: null },
  /** 预设的集数（可选），默认 1 */
  defaultEpisodeNo: { type: Number, default: 1 },
  /** 预设清晰度（可选） */
  defaultQuality: { type: String, default: "1080P" },
});

const file = ref(null);
const fileUrl = ref("");
const durationSec = ref(null);
const videoResolution = ref("");
const uploading = ref(false);
const progress = ref(0);
const resultUrl = ref("");
const errorMsg = ref("");

// 右侧表单
const form = reactive({
  animeId: props.animeId ?? "",
  episodeNo: props.defaultEpisodeNo || 1,
  quality: props.defaultQuality || "1080P",
  remark: "",
});

watch(
    () => props.animeId,
    (v) => {
      if (v) form.animeId = v;
    }
);

function onExceed() {
  ElMessage.warning("仅允许选择一个视频文件");
}

function beforeUpload(file) {
  const max = 2 * 1024 * 1024 * 1024; // 2GB，对齐后端配置
  if (file.size > max) {
    ElMessage.error("文件过大，超过 2GB");
    return false;
  }
  const okTypes = [
    "video/mp4",
    "video/webm",
    "video/quicktime",
    "video/x-matroska",
    "video/x-m4v",
    "video/mp2t",
  ];
  if (!okTypes.includes(file.type)) {
    ElMessage.error("不支持的文件类型");
    return false;
  }
  return true;
}

async function onFileChange(uploadFile) {
  // el-upload drag 模式：第一个参数是最新文件
  const f = uploadFile.raw || uploadFile;
  if (!beforeUpload(f)) return;

  file.value = f;
  // 生成本地预览地址
  const url = URL.createObjectURL(f);
  fileUrl.value = url;

  // 尝试读取视频元信息（时长、分辨率）
  try {
    const meta = await readVideoMeta(f);
    durationSec.value = meta.duration ?? null;
    videoResolution.value = meta.resolution || "";
  } catch (e) {
    // 忽略元信息失败
    durationSec.value = null;
    videoResolution.value = "";
  }
}

function readVideoMeta(f) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(f);
    const v = document.createElement("video");
    v.preload = "metadata";
    v.src = url;
    const cleanup = () => {
      URL.revokeObjectURL(url);
      v.removeAttribute("src");
      v.load();
    };
    v.onloadedmetadata = () => {
      const duration = isFinite(v.duration) ? Math.round(v.duration) : null;
      let resolution = "";
      if (v.videoWidth && v.videoHeight) {
        resolution = `${v.videoWidth}x${v.videoHeight}`;
      }
      cleanup();
      resolve({ duration, resolution });
    };
    v.onerror = () => {
      cleanup();
      reject(new Error("元信息读取失败"));
    };
  });
}

function prettyDuration(sec) {
  if (sec == null) return "--:--";
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  const two = (n) => String(n).padStart(2, "0");
  return h > 0 ? `${h}:${two(m)}:${two(s)}` : `${two(m)}:${two(s)}`;
}

function prettySize(bytes) {
  if (bytes == null) return "";
  const units = ["B", "KB", "MB", "GB"];
  let i = 0;
  let v = bytes;
  while (v >= 1024 && i < units.length - 1) {
    v /= 1024;
    i++;
  }
  return `${v.toFixed(i === 0 ? 0 : 2)} ${units[i]}`;
}

async function handleUpload() {
  errorMsg.value = "";
  resultUrl.value = "";

  if (!file.value) {
    ElMessage.warning("请先选择视频文件");
    return;
  }
  if (!form.animeId) {
    ElMessage.warning("请填写内容ID");
    return;
  }
  if (!form.episodeNo || form.episodeNo < 1) {
    form.episodeNo = 1;
  }

  const fd = new FormData();
  fd.append("file", file.value);
  fd.append("animeId", String(effectiveAnimeId.value));
  fd.append("episodeNo", String(form.episodeNo));
  if (form.quality) fd.append("quality", form.quality);

  uploading.value = true;
  progress.value = 0;

  try {
    // 注意：你的 request.js 是 axios 封装，支持 onUploadProgress
    const res = await request.post("/video/upload/file", fd, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (evt) => {
        if (evt.total) {
          progress.value = Math.min(99, Math.round((evt.loaded / evt.total) * 100));
        }
      },
    });
    // 兼容你后端的 CustomResponse<T> 返回结构
    if (res && (res.code === 200 || res.code === 0)) {
      progress.value = 100;
      resultUrl.value = res.data; // 形如 /videos/{contentId}/ep{n}/xxx.mp4
      ElMessage.success(res.message || "上传成功");
    } else {
      throw new Error(res?.message || "上传失败");
    }
  } catch (e) {
    errorMsg.value = e.message || "上传出错";
    ElMessage.error(errorMsg.value);
  } finally {
    uploading.value = false;
  }
}

function copyUrl() {
  if (!resultUrl.value) return;
  navigator.clipboard?.writeText(resultUrl.value).then(
      () => ElMessage.success("已复制"),
      () => ElMessage.warning("复制失败")
  );
}

function resetAll() {
  file.value = null;
  if (fileUrl.value) {
    URL.revokeObjectURL(fileUrl.value);
    fileUrl.value = "";
  }
  durationSec.value = null;
  videoResolution.value = "";
  progress.value = 0;
  uploading.value = false;
  resultUrl.value = "";
  errorMsg.value = "";
}

function onMetaLoaded(e) {
  const v = e.target;
  if (Number.isFinite(v.duration)) {
    durationSec.value = Math.round(v.duration);
    }
  if (v.videoWidth && v.videoHeight) {
      videoResolution.value = `${v.videoWidth}x${v.videoHeight}`;
   }
}

onBeforeUnmount(() => {
  if (fileUrl.value) URL.revokeObjectURL(fileUrl.value);
});
</script>

<style scoped>
.yt-uploader {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 16px;
}
.left, .right {
  background: var(--el-fill-color-blank);
  border: 1px solid var(--el-border-color);
  border-radius: 12px;
  padding: 16px;
}
.panel-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}
.dropzone {
  width: 100%;
}
.drop-icon {
  font-size: 48px;
  margin-bottom: 8px;
}
.preview {
  margin-top: 12px;
}
.preview .file-meta {
  margin-bottom: 8px;
}
.preview .file-meta .name {
  font-weight: 600;
  line-height: 1.2;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
}
.preview .file-meta .sub {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
.preview .video {
  width: 100%;
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}
.meta-form {
  margin-top: 6px;
}
.actions {
  display: flex;
  gap: 12px;
  margin: 8px 0;
}
.pg {
  margin-top: 8px;
}
.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
}
.mt8 { margin-top: 8px; }
@media (max-width: 1200px) {
  .yt-uploader {
    grid-template-columns: 1fr;
  }
}
</style>
