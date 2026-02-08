<template>
  <div class="add-user">
    <el-card>
      <h3 style="margin-bottom: 20px;">添加用户</h3>

      <el-alert
          v-if="!isSuperAdmin"
          type="warning"
          show-icon
          class="permission-alert"
          title="仅超级管理员可以新增或分配管理员角色"
      />

      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <!-- 用户账号 -->
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="请输入账号" />
        </el-form-item>

        <!-- 密码 -->
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" />
        </el-form-item>

        <!-- 昵称 -->
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="请输入昵称" />
        </el-form-item>

        <!-- 邮箱 -->
        <el-form-item label="邮箱" prop="mail">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>

        <!-- 手机号 -->
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>

        <!-- 性别 -->
        <el-form-item label="性别" prop="gender">
          <el-select v-model="form.gender" placeholder="选择性别">
            <el-option label="女" :value="0" />
            <el-option label="男" :value="1" />
            <el-option label="未知" :value="2" />
          </el-select>
        </el-form-item>

        <!-- 角色 -->
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" placeholder="选择角色" :disabled="!isSuperAdmin">
            <el-option label="普通用户" :value="0" />
            <el-option label="管理员" :value="1" />
            <el-option label="超级管理员" :value="2" />
          </el-select>
        </el-form-item>

        <!-- 会员 -->
        <el-form-item label="会员" prop="vip">
          <el-radio-group v-model="form.vip">
            <el-radio :label="0">普通</el-radio>
            <el-radio :label="1">会员</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 状态 -->
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>

        <!-- 头像：外链式 + 裁剪（先裁剪预览，提交后再上传） -->
        <el-form-item label="头像">
          <div class="avatar-box" @click="openCropper">
            <img v-if="avatarPreview" :src="avatarPreview" class="avatar-preview" alt="avatar" />
            <div v-else class="avatar-uploader-icon">+</div>
          </div>
          <!-- 隐藏的文件选择 -->
          <input ref="fileInputRef" type="file" accept="image/*" class="hidden-file" @change="onFileChange" />
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <el-button type="primary" @click="handleSubmit">提交</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 裁剪弹窗 -->
    <el-dialog
        v-model="cropperVisible"
        title="裁剪头像"
        width="600px"
        :close-on-click-modal="false"
        @closed="destroyCropper"
    >
      <div style="margin-bottom:12px;">
        <el-button @click="triggerSelectFile">选择图片</el-button>
      </div>

      <div class="cropper-wrap" v-if="cropperPreviewUrl">
        <img ref="cropperImgRef" :src="cropperPreviewUrl" alt="to-crop" class="cropper-img" @load="initCropper" />
      </div>
      <div v-else class="cropper-placeholder">请选择一张图片进行裁剪</div>

      <template #footer>
        <el-button @click="cancelCrop">取消</el-button>
        <el-button type="primary" @click="confirmCropForAdd">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from "vue"
import { ElMessage } from "element-plus"
import { adminRequest } from "@/api/adminRequest"
import { useAvatarCropper } from "@/js/useAvatarCropper.js"

const formRef = ref(null)
const emit = defineEmits(["success"])

const currentUserRole = ref(Number(localStorage.getItem("role") || 0))
const isSuperAdmin = computed(() => currentUserRole.value === 2)


// 本地裁剪后的 Blob 与预览
const avatarBlob = ref(null)
const avatarPreview = ref("")
let avatarPreviewUrlCache = ""

// 表单
const form = ref({
  uid: null,
  username: "",
  password: "",
  nickname: "",
  phone: "",
  mail: "",
  gender: 2,
  avatar: "",
  background: "",
  vip: 0,
  status: 1,
  role: 0,
})

const rules = {
  username: [{ required: true, message: "请输入账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
  mail: [{ type: "email", message: "请输入正确的邮箱", trigger: "blur" }],
  // 开发期可禁用手机校验：phone: []
  phone: [{ pattern: /^[0-9]{6,15}$/, message: "请输入正确的手机号", trigger: "blur" }]
}

/** —— 使用外链式裁剪逻辑（只做裁剪，不在这里上传） —— **/
const {
  fileInputRef,
  cropperVisible,
  cropperImgRef,
  cropperPreviewUrl,
  triggerSelectFile,
  onFileChange,
  initCropper,
  destroyCropper,
  cancelCrop,
  getCroppedBlob
} = useAvatarCropper({
  // 添加用户阶段还没有 uid，也不需要上传/删旧图，因此传入空实现即可
  mode: "crop-only",
  size: 400,
  toPNG: true
})

// 打开裁剪弹窗
const openCropper = () => {
  // 若已有上次预览，仍允许再次选择覆盖
  cropperVisible.value = true
  if (!cropperPreviewUrl.value) {
    // 初次进入引导选择
    // 可选：自动触发文件选择
    // triggerSelectFile()
  }
}

// 裁剪确定：拿到 PNG Blob，只做本地预览，等提交时再上传
const confirmCropForAdd = async () => {
  try {
    const blob = await getCroppedBlob()
    if (!blob) {
      ElMessage.error("裁切失败，请重试")
      return
    }
    avatarBlob.value = blob
    // 刷新预览 URL
    if (avatarPreviewUrlCache) URL.revokeObjectURL(avatarPreviewUrlCache)
    avatarPreview.value = URL.createObjectURL(blob)
    avatarPreviewUrlCache = avatarPreview.value
    cropperVisible.value = false
  } catch (e) {
    ElMessage.error("裁切失败，请重试")
  }
}

// 提交：先创建用户，再（如有头像）携带 Blob 上传
const handleSubmit = () => {
  if (!isSuperAdmin.value) {
    ElMessage.warning("该操作仅超级管理员可用")
    return
  }
  formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      // 1) 先创建用户
      const res = await adminRequest.post("/user/add", form.value)
      if (res.code !== 200) {
        ElMessage.error(res.message || "添加失败")
        return
      }
      const newUser = res.data
      form.value.uid = newUser.uid

      // 2) 如果选择并裁剪了头像：上传 PNG
      if (avatarBlob.value) {
        const fd = new FormData()
        fd.append("file", avatarBlob.value, `avatar_${newUser.uid}.png`)
        fd.append("uid", String(newUser.uid))

        const up = await adminRequest.post("/user/upload/avatar", fd)
        if (up.code !== 200) {
          ElMessage.error(up.message || "头像上传失败")
          return
        }
        form.value.avatar = up.data // 后端返回访问路径
      }

      // 3) 结束
      ElMessage.success("添加成功")
      emit("success")
      resetForm()
    } catch (e) {
      ElMessage.error("网络异常")
    }
  })
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.value.uid = null
  form.value.avatar = ""
  if (!isSuperAdmin.value) {
    form.value.role = 0
  }
  // 清理预览
  if (avatarPreviewUrlCache) URL.revokeObjectURL(avatarPreviewUrlCache)
  avatarPreviewUrlCache = ""
  avatarPreview.value = ""
  avatarBlob.value = null
}
</script>

<style scoped>
.add-user {
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}

.permission-alert {
  margin-bottom: 16px;
}

/* 头像选择框 */
.avatar-box {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  border: 1px dashed #d9d9d9;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
}
.avatar-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100%;
  height: 100%;
  line-height: 80px;
  text-align: center;
}

/* 裁剪弹窗样式 */
.hidden-file { display: none; }
.cropper-wrap { width: 100%; max-height: 60vh; overflow: hidden; }
.cropper-img { display: block; max-width: 100%; }
.cropper-placeholder {
  width: 100%;
  height: 240px;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  color: #909399;
}
</style>
